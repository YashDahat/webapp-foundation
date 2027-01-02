package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.core.AccessRules;
import io.github.yashdahat.foundation.core.EmailSender;
import io.github.yashdahat.foundation.core.ImageUploader;
import io.github.yashdahat.foundation.core.ModuleMigration;
import io.github.yashdahat.foundation.core.UserDirectory;
import io.github.yashdahat.foundation.support.api.CustomerSupport;
import io.github.yashdahat.foundation.support.api.SupportCustomerNotifier;
import io.github.yashdahat.foundation.support.api.SupportDesk;
import io.github.yashdahat.foundation.support.api.SupportPolicy;
import io.github.yashdahat.foundation.support.api.SupportStaffNotifier;
import io.github.yashdahat.foundation.support.repository.SupportCaseRepository;
import io.github.yashdahat.foundation.support.repository.SupportMessageRepository;
import io.github.yashdahat.foundation.support.web.AdminSupportController;
import io.github.yashdahat.foundation.support.web.SupportController;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;

/**
 * Adds support to any site that has this library. Every part steps aside when the site provides its own
 * bean of the same type.
 */
@AutoConfiguration(before = {HibernateJpaAutoConfiguration.class, DataJpaRepositoriesAutoConfiguration.class})
@AutoConfigurationPackage
public class SupportAutoConfiguration {

    @Bean
    ModuleMigration supportMigration() {
        return new ModuleMigration("support", "classpath:db/foundation/support");
    }

    @Bean
    AccessRules supportAccessRules() {
        // Customer endpoints check for a signed-in user themselves, so guests get a clear 401 message.
        return requests -> requests
                .requestMatchers("/api/v1/admin/support", "/api/v1/admin/support/**")
                .hasAnyAuthority("ADMIN", "SUPER_ADMIN");
    }

    @Bean
    @ConditionalOnMissingBean
    SupportPolicy supportPolicy() {
        return new SupportPolicy() {
        };
    }

    @Bean
    @ConditionalOnMissingBean
    SupportStaffNotifier supportStaffNotifier(EmailSender emailSender, UserDirectory users,
                                              @Value("${foundation.support.staff-email:${admin.email:}}") String staffEmail) {
        return new StaffEmailNotifier(emailSender, users, staffEmail);
    }

    @Bean
    @ConditionalOnMissingBean
    SupportCustomerNotifier supportCustomerNotifier(EmailSender emailSender, UserDirectory users) {
        return new CustomerEmailNotifier(emailSender, users);
    }

    @Bean
    SupportNotificationDispatcher supportNotificationDispatcher(SupportStaffNotifier staff, SupportCustomerNotifier customers) {
        return new SupportNotificationDispatcher(staff, customers);
    }

    @Bean
    SupportCaseStore supportCaseStore(SupportCaseRepository cases, SupportMessageRepository messages, UserDirectory users) {
        return new SupportCaseStore(cases, messages, users);
    }

    @Bean
    @ConditionalOnMissingBean
    CustomerSupport customerSupport(SupportCaseStore store, SupportPolicy policy, ApplicationEventPublisher events) {
        return new DefaultCustomerSupport(store, policy, events);
    }

    @Bean
    @ConditionalOnMissingBean
    SupportDesk supportDesk(SupportCaseStore store, SupportPolicy policy, ApplicationEventPublisher events) {
        return new DefaultSupportDesk(store, policy, events);
    }

    @Bean
    @ConditionalOnMissingBean
    SupportController supportController(CustomerSupport support, ObjectProvider<ImageUploader> imageUploader) {
        return new SupportController(support, imageUploader);
    }

    @Bean
    @ConditionalOnMissingBean
    AdminSupportController adminSupportController(SupportDesk desk) {
        return new AdminSupportController(desk);
    }
}
