package com.webappfoundation.site;

import com.jayway.jsonpath.JsonPath;
import com.webappfoundation.model.Role;
import com.webappfoundation.model.User;
import com.webappfoundation.repository.UserRepository;
import com.webappfoundation.service.EmailService;
import com.webappfoundation.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The support library inside a real site: real login tokens, users and security, plus one site rule. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SupportModuleInSiteTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private JwtUtil jwt;
    @MockitoBean private EmailService email;

    private String token(String name, Role role) {
        return "Bearer " + jwt.generateToken(users.save(User.builder().email(name + "@shop.test")
                .password("x").firstName("Asha").lastName("Rao").phone("9" + Math.abs(name.hashCode()))
                .role(role).emailVerified(true).build()));
    }

    private ResultActions send(String path, String token, String json) throws Exception {
        return mvc.perform(post(path).header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void ticketRoundTripWithTheSitesOwnRule() throws Exception {
        String customer = token("supportcustomer", Role.USER);
        String admin = token("supportadmin", Role.ADMIN);

        // This site's rule (SiteSupportPolicy), not the library's.
        send("/api/v1/support", customer, "{\"subject\":\"Hi\",\"message\":\"help\"}").andExpect(status().isBadRequest());

        String created = send("/api/v1/support", customer, "{\"subject\":\"Late order\",\"message\":\"Where is my order?\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.customerName").value("Asha Rao"))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");
        verify(email, timeout(5000)).sendHtml(anyString(), contains("New support request"), anyString());

        mvc.perform(get("/api/v1/admin/support").header("Authorization", customer)).andExpect(status().isForbidden());
        send("/api/v1/admin/support/" + id + "/reply", admin, "{\"body\":\"On its way\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.supportCase.status").value("IN_PROGRESS"));
        verify(email, timeout(5000)).sendHtml(eq("supportcustomer@shop.test"), anyString(), contains("On its way"));
    }
}
