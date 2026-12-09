package it.unina.sidequest;

import it.unina.sidequest.demo.DemoDataSeeder;
import it.unina.sidequest.demo.DemoDataSeederAccess;
import it.unina.sidequest.support.PostgresTestcontainersConfig;
import it.unina.sidequest.user.domain.Role;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Import(PostgresTestcontainersConfig.class)
class ApplicationIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private DemoDataSeeder demoDataSeeder;

    @Test
    void demoSeedCreatesDocumentedAccountsWithBcryptHashes() {
        User admin = users.findByEmail("luca.ferrari@sidequest.test").orElseThrow();

        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(admin.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches(DemoDataSeederAccess.demoPassword(), admin.getPasswordHash())).isTrue();
        assertThat(users.findAll()).extracting(User::getEmail).contains("giulia.esposito@sidequest.test",
                "marco.russo@sidequest.test", "anna.romano@sidequest.test", "luca.ferrari@sidequest.test");
    }

    @Test
    void demoSeedIsIdempotent() throws Exception {
        long before = users.count();

        demoDataSeeder.run(new DefaultApplicationArguments());

        assertThat(users.count()).isEqualTo(before);
    }

    @Test
    void healthAndApiDocsArePublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/api/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void unknownApiRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/anything")).andExpect(status().isUnauthorized());
    }
}
