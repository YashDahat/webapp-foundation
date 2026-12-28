package io.github.yashdahat.foundation.support;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The module with its default behaviour, in a site that adds nothing. */
@SpringBootTest
@AutoConfigureMockMvc
class SupportModuleTest {

    private static final RequestPostProcessor CUSTOMER = user("7").authorities(() -> "USER");
    private static final RequestPostProcessor OTHER = user("8").authorities(() -> "USER");
    private static final RequestPostProcessor ADMIN = user("1").authorities(() -> "ADMIN");

    @Autowired private MockMvc mvc;

    @BeforeEach
    void clearMail() {
        TestSite.SENT.clear();
    }

    private int openCase(String subject, String message) throws Exception {
        String body = mvc.perform(post("/api/v1/support").with(CUSTOMER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"" + subject + "\",\"message\":\"" + message + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private void adminReplies(int id, String json, String expectedStatus) throws Exception {
        mvc.perform(post("/api/v1/admin/support/" + id + "/reply").with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andExpect(jsonPath("$.supportCase.status").value(expectedStatus));
    }

    @Test
    void ticketRoundTrip_emailsBothSides() throws Exception {
        int id = openCase("Late order", "Where is it?");
        assertThat(TestSite.SENT).singleElement().satisfies(m -> {
            assertThat(m.to()).isEqualTo("staff@shop.test");
            assertThat(m.subject()).isEqualTo("New support request #" + id + ": Late order");
        });

        adminReplies(id, "{\"body\":\"On its way\"}", "IN_PROGRESS");
        assertThat(TestSite.SENT).last().satisfies(m -> {
            assertThat(m.to()).isEqualTo("user7@shop.test");
            assertThat(m.html()).contains("On its way");
        });

        adminReplies(id, "{\"body\":\"Delivered\",\"status\":\"RESOLVED\"}", "RESOLVED");
        mvc.perform(post("/api/v1/support/" + id + "/messages").with(CUSTOMER)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"Not yet\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("OPEN"));
        mvc.perform(get("/api/v1/support/" + id).with(CUSTOMER))
                .andExpect(jsonPath("$.messages.length()").value(4));
    }

    @Test
    void textPeopleTypeIsEscapedInEmails() throws Exception {
        int id = openCase("<a href='x'>click</a>", "<img src=x>");
        String staffMail = TestSite.SENT.get(0).html();
        assertThat(staffMail).doesNotContain("<a href", "<img", "<b>Rao").contains("&lt;img src=x&gt;");

        adminReplies(id, "{\"body\":\"<i>hi</i>\"}", "IN_PROGRESS");
        assertThat(TestSite.SENT.get(1).html()).doesNotContain("<i>hi", "<a href");
    }

    @Test
    void customersCannotSeeEachOthersCasesOrTheHelpdesk() throws Exception {
        int id = openCase("Private", "Hello");
        mvc.perform(get("/api/v1/support/" + id).with(OTHER)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/support")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/support").with(CUSTOMER)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/support/" + id).with(CUSTOMER)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/support").with(ADMIN)).andExpect(status().isOk());
    }

    @Test
    void attachmentAddressesMustBeSafe() throws Exception {
        for (String bad : new String[]{"javascript:alert(1)", "//evil.test/a.png", "http://evil.test/a.png"}) {
            mvc.perform(post("/api/v1/support").with(CUSTOMER).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"subject\":\"s\",\"message\":\"m\",\"attachments\":[\"" + bad + "\"]}"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/v1/support").with(CUSTOMER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"s\",\"message\":\"m\",\"attachments\":[\"/api/v1/media/a.png\"]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void uploadsAreOffWhenTheSiteHasNoImageStorage() throws Exception {
        mvc.perform(multipart("/api/v1/support/attachments")
                .file(new MockMultipartFile("file", "a.png", "image/png", new byte[]{1})).with(CUSTOMER))
                .andExpect(status().isNotFound());
    }
}
