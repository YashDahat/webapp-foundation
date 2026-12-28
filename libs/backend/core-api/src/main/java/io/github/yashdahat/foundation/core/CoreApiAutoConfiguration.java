package io.github.yashdahat.foundation.core;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.jpa.autoconfigure.EntityManagerFactoryDependsOnPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.util.List;

/** Wiring shared by all modules: {@link CurrentUser} parameters and per-module database scripts. */
@AutoConfiguration
public class CoreApiAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    ModuleMigrationRunner moduleMigrationRunner(DataSource dataSource, ObjectProvider<ModuleMigration> migrations) {
        return new ModuleMigrationRunner(dataSource, migrations.orderedStream().toList());
    }

    @Bean
    static EntityManagerFactoryDependsOnPostProcessor modulesMigrateBeforeJpa() {
        return new EntityManagerFactoryDependsOnPostProcessor(ModuleMigrationRunner.class);
    }

    @Bean
    WebMvcConfigurer foundationCurrentUserConfigurer(ObjectProvider<CurrentUserProvider> users) {
        return new WebMvcConfigurer() {
            @Override
            public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
                resolvers.add(new CurrentUserResolver(users));
            }
        };
    }

    private record CurrentUserResolver(ObjectProvider<CurrentUserProvider> users) implements HandlerMethodArgumentResolver {
        @Override
        public boolean supportsParameter(MethodParameter parameter) {
            return parameter.hasParameterAnnotation(CurrentUser.class)
                    && Integer.class.isAssignableFrom(parameter.getParameterType());
        }

        @Override
        public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer container,
                                      NativeWebRequest request, WebDataBinderFactory binderFactory) {
            return users.getObject().currentUserId();
        }
    }
}
