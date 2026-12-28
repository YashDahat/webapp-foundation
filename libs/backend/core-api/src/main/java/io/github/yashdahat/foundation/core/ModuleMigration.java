package io.github.yashdahat.foundation.core;

/**
 * Declares a module's database scripts. Each module keeps its own history table, so modules can be added
 * to a site at any time and in any order.
 *
 * @param moduleId lower-case letters, digits and underscores; names the history table
 * @param location Flyway location, e.g. {@code classpath:db/foundation/support}
 */
public record ModuleMigration(String moduleId, String location) {
    public ModuleMigration {
        if (moduleId == null || !moduleId.matches("[a-z][a-z0-9_]*")) {
            throw new IllegalArgumentException("Invalid module id: " + moduleId);
        }
    }

    public String historyTable() {
        return "foundation_" + moduleId + "_history";
    }
}
