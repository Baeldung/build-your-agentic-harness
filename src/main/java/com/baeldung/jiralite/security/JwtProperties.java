package com.baeldung.jiralite.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jiralite.jwt")
public record JwtProperties(String secret, long expirationMinutes) {
}
