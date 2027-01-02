package io.github.yashdahat.foundation.rules;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Proves that each rule really fails on a library that breaks it. The broken libraries are in this test folder. */
class LibraryRulesTest {

    @ParameterizedTest
    @CsvSource({
            "badsite,  SiteThing",
            "badlib,   Hidden",
            "badapi,   Leaks",
            "badweb,   Store",
            "badpoint, makes a site write 2 methods",
            "badbean,  cannot be replaced by a site"
    })
    void brokenLibraryFails(String feature, String reason) {
        var classes = new ClassFileImporter().importPackages(LibraryRules.ROOT + "." + feature);
        assertThatThrownBy(() -> LibraryRules.check(feature, classes))
                .isInstanceOf(AssertionError.class).hasMessageContaining(reason);
    }

    @Test
    void descriptionThatDoesNotMatchTheCodeIsReported(@TempDir Path folder) throws Exception {
        Path file = Files.writeString(folder.resolve("foundation.json"),
                "{\"backend\":{\"extensionPoints\":[{\"type\":\"Imagined\"}]}}");
        var classes = new ClassFileImporter().importPackages(LibraryRules.ROOT + ".badpoint");
        assertThat(LibraryDescription.differences(file, "badpoint", classes)).containsExactlyInAnyOrder(
                "extensionPoints: TooBig is not described", "extensionPoints: Imagined does not exist");
    }

    @Test
    void coreFollowsTheRules() {
        LibraryRules.check("core", LibraryRules.classesOf("core"));
    }
}
