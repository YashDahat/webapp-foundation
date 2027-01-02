package io.github.yashdahat.foundation.core;

import java.util.Optional;

/** Supplied by the site: looks users up without exposing its user table to modules. */
@ExtensionPoint
public interface UserDirectory {
    Optional<UserContact> findById(Integer userId);
}
