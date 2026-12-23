/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector;

import org.jspecify.annotations.NullMarked;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * The ConnectorApplication class serves as the entry point for the Spring Boot application. It is
 * configured to scan for components and configurations within the specified base packages.
 *
 * <p>This class initializes and starts the application using the SpringApplication.run method. It
 * is also the initializer of the WAR distribution, deployed in a Servlet container such as Tomcat.
 */
@EnableScheduling
@SpringBootApplication(scanBasePackages = "eu.ecodex.connector")
public class ConnectorApplication extends SpringBootServletInitializer {
    public static void main(String[] args) {
        SpringApplication.run(ConnectorApplication.class, args);
    }

    @Override
    @NullMarked
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(ConnectorApplication.class);
    }
}
