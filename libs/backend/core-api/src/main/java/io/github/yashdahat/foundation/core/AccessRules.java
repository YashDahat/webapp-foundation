package io.github.yashdahat.foundation.core;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

/**
 * Lets a module declare who may call its own endpoints. The site's security configuration applies every
 * {@code AccessRules} bean after its own specific rules and before its catch-all rules. A module must only
 * match paths it owns.
 */
@FunctionalInterface
public interface AccessRules {
    void apply(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry requests);
}
