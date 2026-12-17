package dev.m3.lab.shared.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Protects lab maintenance endpoints (reset etc.). Empty configured token = always denied. */
@Component
public class AdminTokenGuard {

    private final byte[] token;

    public AdminTokenGuard(@Value("${lab.admin-token:}") String token) {
        this.token = token.getBytes(StandardCharsets.UTF_8);
    }

    public boolean allows(String presented) {
        return token.length > 0 && presented != null
                && MessageDigest.isEqual(token, presented.getBytes(StandardCharsets.UTF_8));
    }
}
