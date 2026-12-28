package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.core.AccessRules;
import io.github.yashdahat.foundation.core.CurrentUserProvider;
import io.github.yashdahat.foundation.core.EmailSender;
import io.github.yashdahat.foundation.core.UserContact;
import io.github.yashdahat.foundation.core.UserDirectory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/** The smallest possible site: supplies the contracts and nothing else. */
@SpringBootConfiguration
@EnableAutoConfiguration
class TestSite {

    record Mail(String to, String subject, String html) {
    }

    static final List<Mail> SENT = new CopyOnWriteArrayList<>();

    @Bean
    EmailSender emailSender() {
        return (to, subject, html) -> SENT.add(new Mail(to, subject, html));
    }

    @Bean
    UserDirectory userDirectory() {
        return id -> Optional.of(new UserContact(id, "Asha <b>Rao</b>", "user" + id + "@shop.test"));
    }

    /** Test users are named by their id. */
    @Bean
    CurrentUserProvider currentUserProvider() {
        return () -> {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            return auth == null || !auth.getName().matches("\\d+") ? null : Integer.valueOf(auth.getName());
        };
    }

    /** Deliberately has no admin rule of its own, so the test proves the module brings one. */
    @Bean
    SecurityFilterChain security(HttpSecurity http, ObjectProvider<AccessRules> rules) throws Exception {
        return http.csrf(c -> c.disable()).authorizeHttpRequests(a -> {
            rules.orderedStream().forEach(r -> r.apply(a));
            a.anyRequest().permitAll();
        }).build();
    }
}
