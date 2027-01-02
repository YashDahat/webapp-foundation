package io.github.yashdahat.foundation.rules;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import io.github.yashdahat.foundation.core.CurrentUser;
import io.github.yashdahat.foundation.core.CurrentUserProvider;
import io.github.yashdahat.foundation.core.ExtensionPoint;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Compares a library's {@code foundation.json}, which Claude reads, with its code. Returns every
 * difference, so the description can never promise something that is not there, or hide something that is.
 */
public final class LibraryDescription {

    private LibraryDescription() {
    }

    public static List<String> differences(Path file, String feature, JavaClasses classes) {
        JsonNode json = JsonMapper.shared().readTree(file.toFile());
        JsonNode backend = json.path("backend");
        String api = LibraryRules.ROOT + "." + feature + ".api";
        List<String> problems = new ArrayList<>();

        compare(problems, "extensionPoints", names(backend.path("extensionPoints"), "type"),
                simpleNames(classes.stream().filter(c -> c.isAnnotatedWith(ExtensionPoint.class))));
        compare(problems, "services", names(backend.path("services"), "type"),
                simpleNames(classes.stream().filter(c -> c.getPackageName().equals(api) && c.isInterface()
                        && !c.isAnnotatedWith(ExtensionPoint.class))));
        compare(problems, "events", names(backend.path("events"), "type"),
                simpleNames(classes.stream().filter(c -> c.getPackageName().equals(api + ".event"))));
        compare(problems, "endpoints", names(backend.path("endpoints"), "path"),
                classes.stream().filter(c -> c.isAnnotatedWith(RestController.class) && c.isAnnotatedWith(RequestMapping.class))
                        .flatMap(c -> Arrays.stream(c.getAnnotationOfType(RequestMapping.class).value()))
                        .collect(Collectors.toCollection(TreeSet::new)));
        compare(problems, "settings", names(backend.path("settings"), "key"), settings(classes, feature));
        compare(problems, "needs", names(backend.path("needs"), null), needs(classes));
        return problems;
    }

    private static void compare(List<String> problems, String part, Set<String> described, Set<String> actual) {
        actual.stream().filter(a -> !described.contains(a)).forEach(a -> problems.add(part + ": " + a + " is not described"));
        described.stream().filter(d -> !actual.contains(d)).forEach(d -> problems.add(part + ": " + d + " does not exist"));
    }

    private static Set<String> names(JsonNode list, String field) {
        Set<String> result = new TreeSet<>();
        list.forEach(item -> result.add(field == null ? item.asString() : item.path(field).asString()));
        return result;
    }

    private static Set<String> simpleNames(Stream<JavaClass> classes) {
        return classes.map(JavaClass::getSimpleName).collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> settings(JavaClasses classes, String feature) {
        Pattern key = Pattern.compile("foundation\\." + feature + "\\.[a-z.-]+[a-z]");
        return classes.stream().flatMap(c -> c.getCodeUnits().stream())
                .flatMap(unit -> unit.getParameters().stream())
                .filter(p -> p.isAnnotatedWith(Value.class))
                .flatMap(p -> key.matcher(p.getAnnotationOfType(Value.class).value()).results().map(m -> m.group()))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /** What the site must supply: the core extension points this library uses. */
    private static Set<String> needs(JavaClasses classes) {
        Set<String> result = new TreeSet<>();
        classes.stream().flatMap(c -> c.getDirectDependenciesFromSelf().stream()).map(Dependency::getTargetClass)
                .filter(c -> c.getPackageName().equals(LibraryRules.ROOT + ".core"))
                .forEach(c -> {
                    if (c.isAnnotatedWith(ExtensionPoint.class)) {
                        result.add(c.getSimpleName());
                    } else if (c.isEquivalentTo(CurrentUser.class)) {
                        result.add(CurrentUserProvider.class.getSimpleName());
                    }
                });
        return result;
    }
}
