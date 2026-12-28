package com.webappfoundation.site;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import static org.assertj.core.api.Assertions.assertThat;

/** This site does not use the support library, so nothing of it may be present. */
@SpringBootTest
@ActiveProfiles("test")
class SupportModuleInSiteTest {

    @Autowired private RequestMappingHandlerMapping requestMappingHandlerMapping;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void noSupportEndpointsOrTables() {
        assertThat(requestMappingHandlerMapping.getHandlerMethods().keySet())
                .noneMatch(m -> m.getPatternValues().stream().anyMatch(p -> p.contains("/support")));
        assertThat(jdbc.queryForList("select table_name from information_schema.tables", String.class))
                .noneMatch(t -> t.toLowerCase().contains("support"));
    }
}
