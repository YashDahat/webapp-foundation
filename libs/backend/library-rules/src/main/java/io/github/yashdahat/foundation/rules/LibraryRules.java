package io.github.yashdahat.foundation.rules;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import io.github.yashdahat.foundation.core.ExtensionPoint;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * The design rules for a library. What a site or another library may use lives in the library's
 * {@code api} package; everything else is private to it.
 */
public final class LibraryRules {

    static final String ROOT = "io.github.yashdahat.foundation";

    private LibraryRules() {
    }

    /** The library's own classes, without its tests. */
    public static JavaClasses classesOf(String feature) {
        return new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(ROOT + "." + feature);
    }

    public static void check(String feature, JavaClasses classes) {
        standsAlone(feature).check(classes);
        apiHidesInternals(feature).check(classes);
        controllersUseOnlyTheApi(feature).check(classes);
        extensionPointsAreSmall().check(classes);
        defaultsCanBeReplaced(feature).check(classes);
    }

    /** Single responsibility: no site code, and only the public part of other libraries. */
    static ArchRule standsAlone(String feature) {
        return noClasses().should().dependOnClassesThat(new DescribedPredicate<>("belong to a site or to the inside of another library") {
            @Override
            public boolean test(JavaClass used) {
                String name = used.getPackageName();
                if (isIn(name, "com.webappfoundation")) {
                    return true;
                }
                if (!isIn(name, ROOT) || isIn(name, ROOT + ".core") || isIn(name, ROOT + "." + feature)) {
                    return false;
                }
                String[] rest = name.substring(ROOT.length() + 1).split("\\.");
                return rest.length < 2 || !rest[1].equals("api");
            }
        }).allowEmptyShould(true);
    }

    static ArchRule apiHidesInternals(String feature) {
        return noClasses().that().resideInAPackage(ROOT + "." + feature + ".api..")
                .should().dependOnClassesThat(insideOf(feature)).allowEmptyShould(true);
    }

    /** Web code goes through the same small interfaces a site can use or replace. */
    static ArchRule controllersUseOnlyTheApi(String feature) {
        return classes().that().areAnnotatedWith(RestController.class)
                .should(new ArchCondition<>("use only the library's api") {
                    @Override
                    public void check(JavaClass controller, ConditionEvents events) {
                        controller.getDirectDependenciesFromSelf().stream()
                                .filter(d -> !d.getTargetClass().equals(controller) && insideOf(feature).test(d.getTargetClass()))
                                .forEach(d -> events.add(SimpleConditionEvent.violated(d, d.getDescription())));
                    }
                }).allowEmptyShould(true);
    }

    /** Interface segregation: implementing one never means writing a method you do not need. */
    static ArchRule extensionPointsAreSmall() {
        return classes().that().areAnnotatedWith(ExtensionPoint.class)
                .should(new ArchCondition<>("be interfaces with at most one method without a default") {
                    @Override
                    public void check(JavaClass type, ConditionEvents events) {
                        long required = type.getAllMethods().stream()
                                .filter(m -> !m.getOwner().isEquivalentTo(Object.class))
                                .filter(m -> m.getModifiers().contains(JavaModifier.ABSTRACT)).count();
                        if (!type.isInterface() || required > 1) {
                            events.add(SimpleConditionEvent.violated(type,
                                    type.getName() + " makes a site write " + required + " methods; split it or add defaults"));
                        }
                    }
                }).allowEmptyShould(true);
    }

    /** Open/closed: whatever the library provides for its public interfaces steps aside for the site's version. */
    static ArchRule defaultsCanBeReplaced(String feature) {
        return methods().that().areAnnotatedWith(Bean.class)
                .and().areDeclaredInClassesThat().areAnnotatedWith(AutoConfiguration.class)
                .should(new ArchCondition<>("be @ConditionalOnMissingBean when they provide a public interface") {
                    @Override
                    public void check(JavaMethod method, ConditionEvents events) {
                        if (isIn(method.getRawReturnType().getPackageName(), ROOT + "." + feature + ".api")
                                && !method.isAnnotatedWith(ConditionalOnMissingBean.class)) {
                            events.add(SimpleConditionEvent.violated(method,
                                    method.getFullName() + " cannot be replaced by a site"));
                        }
                    }
                }).allowEmptyShould(true);
    }

    private static DescribedPredicate<JavaClass> insideOf(String feature) {
        return new DescribedPredicate<>("are inside " + feature + " but not in its api") {
            @Override
            public boolean test(JavaClass used) {
                String own = ROOT + "." + feature;
                return isIn(used.getPackageName(), own) && !isIn(used.getPackageName(), own + ".api");
            }
        };
    }

    static boolean isIn(String packageName, String parent) {
        return packageName.equals(parent) || packageName.startsWith(parent + ".");
    }
}
