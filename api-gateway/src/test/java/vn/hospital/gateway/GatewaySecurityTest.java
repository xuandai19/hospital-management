package vn.hospital.gateway;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "JWT_SECRET=unit-test-secret-0123456789-abcdefghij")
@AutoConfigureMockMvc
class GatewaySecurityTest {

    @Autowired
    MockMvc mvc;

    @Test
    void anonymousIsUnauthorized() throws Exception {
        mvc.perform(get("/api/patients")).andExpect(status().isUnauthorized());
    }

    @Test
    void patientCannotListAllPatientsOrCreateExamination() throws Exception {
        var patient = jwt().authorities(new SimpleGrantedAuthority("ROLE_PATIENT"));
        mvc.perform(get("/api/patients").with(patient)).andExpect(status().isForbidden());
        mvc.perform(post("/api/examinations").with(patient)).andExpect(status().isForbidden());
    }

    @Test
    void internalApisAreNotExposed() throws Exception {
        var admin = jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
        mvc.perform(post("/internal/slots/1/hold").with(admin)).andExpect(status().isForbidden());
    }
}
