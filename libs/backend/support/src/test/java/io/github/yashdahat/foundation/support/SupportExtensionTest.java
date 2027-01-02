package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.support.api.CustomerSupport;
import io.github.yashdahat.foundation.support.api.SupportCustomerNotifier;
import io.github.yashdahat.foundation.support.api.SupportDesk;
import io.github.yashdahat.foundation.support.api.SupportPolicy;
import io.github.yashdahat.foundation.support.api.SupportStaffNotifier;
import io.github.yashdahat.foundation.support.api.SupportStatus;
import io.github.yashdahat.foundation.support.api.dto.AdminReplyRequest;
import io.github.yashdahat.foundation.support.api.dto.CreateSupportCaseRequest;
import io.github.yashdahat.foundation.support.api.dto.PostMessageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Each site below implements exactly one interface. Everything it did not touch keeps its default. */
class SupportExtensionTest {

    static final List<String> SITE_MESSAGES = new CopyOnWriteArrayList<>();

    @BeforeEach
    void clear() {
        SITE_MESSAGES.clear();
        TestSite.SENT.clear();
    }

    static CreateSupportCaseRequest request(String message) {
        CreateSupportCaseRequest request = new CreateSupportCaseRequest();
        request.setSubject("Help");
        request.setMessage(message);
        return request;
    }

    static AdminReplyRequest staffReply() {
        AdminReplyRequest reply = new AdminReplyRequest();
        reply.setBody("On its way");
        return reply;
    }

    static class OwnRule {
        @Bean
        SupportPolicy sitePolicy() {
            return new SupportPolicy() {
                @Override
                public void checkNewCase(Integer userId, CreateSupportCaseRequest request) {
                    if (request.getMessage().length() < 10) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please tell us more.");
                    }
                }
            };
        }
    }

    @Nested
    @SpringBootTest(classes = {TestSite.class, OwnRule.class})
    class SiteWithItsOwnRule {
        @Autowired private CustomerSupport support;

        @Test
        void onlyThatRuleChanges() {
            assertThatThrownBy(() -> support.open(7, request("short"))).hasMessageContaining("Please tell us more.");
            var opened = support.open(7, request("a long enough message"));
            PostMessageRequest more = new PostMessageRequest();
            more.setBody("more");
            assertThat(support.reply(7, opened.getId(), more).getStatus()).isEqualTo(SupportStatus.OPEN);
            assertThat(TestSite.SENT).hasSize(2);
        }
    }

    static class OwnStaffMessage {
        @Bean
        SupportStaffNotifier siteStaffNotifier() {
            return event -> SITE_MESSAGES.add("staff: " + event.getSubject());
        }
    }

    @Nested
    @SpringBootTest(classes = {TestSite.class, OwnStaffMessage.class})
    class SiteWithItsOwnStaffMessage {
        @Autowired private CustomerSupport support;
        @Autowired private SupportDesk desk;

        @Test
        void customersStillGetTheDefaultEmail() {
            Long id = support.open(7, request("Where is it?")).getId();
            desk.reply(id, staffReply());
            assertThat(SITE_MESSAGES).containsExactly("staff: Help");
            assertThat(TestSite.SENT).singleElement().satisfies(m -> assertThat(m.to()).isEqualTo("user7@shop.test"));
        }
    }

    static class OwnCustomerMessage {
        @Bean
        SupportCustomerNotifier siteCustomerNotifier() {
            return event -> SITE_MESSAGES.add("customer: " + event.getReplyBody());
        }
    }

    @Nested
    @SpringBootTest(classes = {TestSite.class, OwnCustomerMessage.class})
    class SiteWithItsOwnCustomerMessage {
        @Autowired private CustomerSupport support;
        @Autowired private SupportDesk desk;

        @Test
        void staffStillGetTheDefaultEmail() {
            Long id = support.open(7, request("Where is it?")).getId();
            desk.reply(id, staffReply());
            assertThat(SITE_MESSAGES).containsExactly("customer: On its way");
            assertThat(TestSite.SENT).singleElement().satisfies(m -> assertThat(m.to()).isEqualTo("staff@shop.test"));
        }
    }
}
