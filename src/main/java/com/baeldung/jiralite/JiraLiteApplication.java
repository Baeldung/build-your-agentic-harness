package com.baeldung.jiralite;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class JiraLiteApplication {

    public static void main(String[] args) {
        SpringApplication.run(JiraLiteApplication.class, args);
    }
}
