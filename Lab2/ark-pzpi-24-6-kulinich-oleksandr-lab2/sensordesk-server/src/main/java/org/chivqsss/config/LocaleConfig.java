package org.chivqsss.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;

/**
 * Конфігурація локалізації: мова визначається заголовком Accept-Language,
 * типова мова — українська. Підтримуються українська та англійська.
 */
@Configuration
public class LocaleConfig {

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setDefaultLocale(Locale.of("uk"));
        resolver.setSupportedLocales(List.of(Locale.of("uk"), Locale.of("en")));
        return resolver;
    }
}
