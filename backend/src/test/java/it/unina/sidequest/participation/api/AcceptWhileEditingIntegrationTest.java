package it.unina.sidequest.participation.api;

import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** D10 con richieste simultanee: chi accetta riceve sempre le regole definitive della missione. */
class AcceptWhileEditingIntegrationTest extends ApiTestSupport {

    @Autowired private PlatformTransactionManager transactions;

    private static String mission(String objectiveTitle) {
        return """
                {"title":"Missione contesa","summary":"Presentazione della missione.","category":"PUZZLE","mode":"ORDINARY",
                 "objectives":[{"title":"%s","points":10,"mandatory":true,"verificationType":"REVIEW"}]}"""
                .formatted(objectiveTitle);
    }

    @Test
    void acceptanceWaitsForAnEditInProgress() throws Exception {
        Cookie author = register().session();
        Cookie player = register().session();
        long id = idOf(mvc.perform(post("/api/missions").cookie(author).contentType(MediaType.APPLICATION_JSON)
                .content(mission("Vecchio obiettivo"))).andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/missions/{id}/publish", id).cookie(author)).andExpect(status().isOk());

        ExecutorService executor = Executors.newSingleThreadExecutor();
        // La modifica gira in questa transazione, che resta aperta mentre un altro utente accetta.
        TransactionStatus edit = transactions.getTransaction(null);
        try {
            mvc.perform(put("/api/missions/{id}", id).cookie(author).contentType(MediaType.APPLICATION_JSON)
                    .content(mission("Nuovo obiettivo"))).andExpect(status().isOk());
            Future<MvcResult> acceptance = executor.submit(() ->
                    mvc.perform(post("/api/missions/{id}/participations", id).cookie(player)).andReturn());
            assertThatThrownBy(() -> acceptance.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);

            transactions.commit(edit);

            MvcResult accepted = acceptance.get(10, TimeUnit.SECONDS);
            assertThat(accepted.getResponse().getStatus()).isEqualTo(201);
            assertThat(accepted.getResponse().getContentAsString())
                    .contains("Nuovo obiettivo").doesNotContain("Vecchio obiettivo");
        } finally {
            if (!edit.isCompleted()) {
                transactions.rollback(edit);
            }
            executor.shutdownNow();
        }
    }
}
