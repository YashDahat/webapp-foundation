package io.github.yashdahat.foundation.core;

/** The little a feature module may know about a user. {@code displayName} and {@code email} may be blank or null. */
public record UserContact(Integer id, String displayName, String email) {
}
