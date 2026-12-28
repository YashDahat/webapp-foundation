package io.github.yashdahat.foundation.core;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.InitializingBean;

import javax.sql.DataSource;
import java.util.List;

/** Runs every module's scripts before Hibernate starts. A failing script stops the site from starting. */
public class ModuleMigrationRunner implements InitializingBean {

    private final DataSource dataSource;
    private final List<ModuleMigration> migrations;

    public ModuleMigrationRunner(DataSource dataSource, List<ModuleMigration> migrations) {
        this.dataSource = dataSource;
        this.migrations = migrations;
    }

    @Override
    public void afterPropertiesSet() {
        for (ModuleMigration migration : migrations) {
            Flyway.configure()
                    .dataSource(dataSource)
                    .locations(migration.location())
                    .table(migration.historyTable())
                    // The site already has tables of its own: start at 0 so the module's V1 still runs.
                    .baselineOnMigrate(true)
                    .baselineVersion("0")
                    .load()
                    .migrate();
        }
    }
}
