package io.github.yashdahat.foundation.core;

/** Supplied by the site: who is making this request. */
@ExtensionPoint
public interface CurrentUserProvider {
    /** The signed-in user's id, or {@code null} for a guest. */
    Integer currentUserId();
}
