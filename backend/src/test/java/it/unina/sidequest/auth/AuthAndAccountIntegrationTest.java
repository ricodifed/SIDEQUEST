package it.unina.sidequest.auth;

import it.unina.sidequest.auth.security.SessionCookies;
import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;


import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * R01 end-to-end lato API: sessione via cookie, profilo, ruoli e controlli autorizzativi.
 * Ogni test che modifica dati usa un account appena registrato, cosi' i test sono indipendenti.
 */
class AuthAndAccountIntegrationTest extends ApiTestSupport {


    // ---- helper ----------------------------------------------------------------------------

    private Cookie admin() throws Exception {
        return demoAdmin();
    }

    // ---- sessione --------------------------------------------------------------------------

    @Test
    void registrationOpensAnHttpOnlyStrictSessionCookie() throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"New.User@Test.it","nickname":"newuser","password":"Password123",
                                 "firstName":"Ada"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("new.user@test.it"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.firstName").value("Ada"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();

        String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains("SQ_SESSION=", "HttpOnly", "SameSite=Strict", "Path=/api");

        mvc.perform(get("/api/auth/session").cookie(result.getResponse().getCookie(SessionCookies.NAME)))
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.user.nickname").value("newuser"));
    }

    @Test
    void sessionEndpointIsAlways200AndAnonymousWithoutCookie() throws Exception {
        mvc.perform(get("/api/auth/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false));
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameAnswer() throws Exception {
        Account account = register();
        for (String body : new String[]{
                "{\"email\":\"%s\",\"password\":\"Wrong1234\"}".formatted(account.email()),
                "{\"email\":\"nobody@test.it\",\"password\":\"Wrong1234\"}"}) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("application/problem+json")))
                    .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));
        }
    }

    @Test
    void logoutExpiresTheCookie() throws Exception {
        mvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
    }

    @Test
    void tamperedTokenIsTreatedAsAnonymousAndCleared() throws Exception {
        Account account = register();
        String value = account.session().getValue();
        Cookie tampered = new Cookie(SessionCookies.NAME, value.substring(0, value.length() - 2) + "xx");

        mvc.perform(get("/api/users/me").cookie(tampered))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
        // Una pagina pubblica resta raggiungibile anche con un cookie non valido.
        mvc.perform(get("/api/auth/session").cookie(tampered))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false));
    }

    // ---- validazione e conflitti -----------------------------------------------------------

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email","nickname":"a b","password":"short"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.nickname").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void duplicateEmailIgnoringCaseIsAConflict() throws Exception {
        Account account = register();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","nickname":"another1","password":"Password123"}"""
                                .formatted(account.email().toUpperCase())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    // ---- profilo ---------------------------------------------------------------------------

    @Test
    void profileUpdateKeepsTheNicknameUnique() throws Exception {
        Account account = register();
        Account other = register();

        mvc.perform(put("/api/users/me").cookie(account.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"%s\"}".formatted(other.nickname().toUpperCase())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NICKNAME_TAKEN"));

        mvc.perform(put("/api/users/me").cookie(account.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nickname":"%s","firstName":"Giulia","lastName":"Esposito","bio":"Amo le passeggiate"}"""
                                .formatted(account.nickname())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Giulia"))
                .andExpect(jsonPath("$.bio").value("Amo le passeggiate"));
    }

    @Test
    void nicknameAvailabilityIsCheckedBeforeSaving() throws Exception {
        Account account = register();
        Account other = register();

        // Anonimo (registrazione): un nickname gia' usato non e' disponibile, anche con maiuscole diverse.
        mvc.perform(get("/api/auth/nickname-availability").param("nickname", other.nickname().toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.available").value(false));
        mvc.perform(get("/api/auth/nickname-availability").param("nickname", "nickname.libero.xyz"))
                .andExpect(jsonPath("$.available").value(true));
        mvc.perform(get("/api/auth/nickname-availability").param("nickname", "a b"))
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.available").value(false));
        // Con la sessione (profilo): il proprio nickname attuale e' disponibile, quello di un altro no.
        mvc.perform(get("/api/auth/nickname-availability").cookie(account.session())
                        .param("nickname", account.nickname()))
                .andExpect(jsonPath("$.available").value(true));
        mvc.perform(get("/api/auth/nickname-availability").cookie(account.session())
                        .param("nickname", other.nickname()))
                .andExpect(jsonPath("$.available").value(false));
    }

    // ---- autorizzazione e amministrazione ---------------------------------------------------

    @Test
    void anonymousGets401AndPlainUserGets403OnAdminApi() throws Exception {
        mvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/users").cookie(register().session()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void roleChangeAppliesImmediatelyToAnExistingSession() throws Exception {
        Account account = register();
        mvc.perform(get("/api/admin/users").cookie(account.session())).andExpect(status().isForbidden());

        mvc.perform(patch("/api/admin/users/{id}/role", account.id()).cookie(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));

        mvc.perform(get("/api/admin/users").cookie(account.session()).param("q", account.nickname()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].email").value(account.email()));
    }

    @Test
    void disablingAnAccountEndsItsSessionAndBlocksLogin() throws Exception {
        Account account = register();

        mvc.perform(patch("/api/admin/users/{id}/enabled", account.id()).cookie(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mvc.perform(get("/api/users/me").cookie(account.session())).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(account.email(), PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    }

    @Test
    void adminCannotDemoteOrDisableThemselves() throws Exception {
        Cookie admin = admin();
        String adminId = com.jayway.jsonpath.JsonPath.read(
                mvc.perform(get("/api/users/me").cookie(admin)).andReturn().getResponse().getContentAsString(),
                "$.id").toString();

        mvc.perform(patch("/api/admin/users/{id}/enabled", adminId).cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SELF_MODIFICATION"));
    }
}
