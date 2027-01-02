package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.rules.LibraryDescription;
import io.github.yashdahat.foundation.rules.LibraryRules;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** Support follows the library rules, and its description for Claude matches the code. */
class SupportLibraryTest {

    @Test
    void followsTheRules() {
        LibraryRules.check("support", LibraryRules.classesOf("support"));
    }

    @Test
    void descriptionMatchesTheCode() {
        Path file = Path.of("../../frontend/support/foundation.json");
        assertThat(LibraryDescription.differences(file, "support", LibraryRules.classesOf("support"))).isEmpty();
    }
}
