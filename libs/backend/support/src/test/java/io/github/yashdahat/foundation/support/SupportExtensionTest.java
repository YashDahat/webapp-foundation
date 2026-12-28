package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.support.dto.CreateSupportCaseRequest;
import io.github.yashdahat.foundation.support.dto.PostMessageRequest;
import io.github.yashdahat.foundation.support.event.SupportCustomerMessageEvent;
import io.github.yashdahat.foundation.support.event.SupportRepliedEvent;
import io.github.yashdahat.foundation.support.model.SupportStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A site changes the rules and the notifications from its own code. */
@SpringBootTest(classes = {TestSite.class, SupportExtensionTest.SiteChanges.class})
class SupportExtensionTest {

    static final List<String> NOTIFIED = new ArrayList<>();

    static class SiteChanges {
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

        @Bean
        SupportNotifications siteNotifications() {
            return new SupportNotifications() {
                @Override
                public void onSupportCustomerMessage(SupportCustomerMessageEvent event) {
                    NOTIFIED.add(event.getSubject());
                }

                @Override
                public void onSupportReplied(SupportRepliedEvent event) {
                }
            };
        }
    }

    @Autowired private SupportService support;

    @Test
    void siteRulesAndNotificationsReplaceTheDefaults() {
        TestSite.SENT.clear();
        CreateSupportCaseRequest request = new CreateSupportCaseRequest();
        request.setSubject("Help");
        request.setMessage("short");
        assertThatThrownBy(() -> support.open(7, request)).hasMessageContaining("Please tell us more.");

        request.setMessage("a long enough message");
        var opened = support.open(7, request);
        assertThat(NOTIFIED).containsExactly("Help");
        assertThat(TestSite.SENT).isEmpty();

        // Rules the site did not change still apply.
        PostMessageRequest reply = new PostMessageRequest();
        reply.setBody("more");
        assertThat(support.reply(7, opened.getId(), reply).getStatus()).isEqualTo(SupportStatus.OPEN);
    }
}
