package com.chitchat.ai.security;

import com.chitchat.ai.entity.Role;
import com.chitchat.ai.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {
    private static final String TEST_ONLY_KEY = "test-only-signing-key-not-a-real-secret-12345";

    @Test
    void generatedTokenContainsTheUserSubjectAndCanBeValidated() {
        JwtService service = new JwtService(TEST_ONLY_KEY, 60_000);
        User user = User.builder().id("user-1").email("person@example.com").role(Role.USER).build();

        String token = service.generateToken(user);

        assertEquals("user-1", service.parseToken(token).getSubject());
        assertEquals("person@example.com", service.parseToken(token).get("email"));
    }

    @Test
    void rejectsMissingOrWeakSigningKey() {
        assertThrows(IllegalStateException.class, () -> new JwtService("", 60_000));
    }
}
