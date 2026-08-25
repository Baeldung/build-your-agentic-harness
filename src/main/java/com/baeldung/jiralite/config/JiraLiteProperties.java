package com.baeldung.jiralite.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jiralite")
public record JiraLiteProperties(Jwt jwt) {

    public record Jwt(String secret, long expirationMinutes) {
    }
}
