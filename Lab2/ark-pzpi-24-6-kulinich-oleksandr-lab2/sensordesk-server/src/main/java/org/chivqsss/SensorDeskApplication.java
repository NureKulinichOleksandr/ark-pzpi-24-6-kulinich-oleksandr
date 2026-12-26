package org.chivqsss;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Точка входу серверної частини SensorDesk.
 * Застосунок надає REST API для веб-клієнта, мобільного клієнта та IoT-постів.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class SensorDeskApplication {

    public static void main(String[] args) {
        SpringApplication.run(SensorDeskApplication.class, args);
    }
}
