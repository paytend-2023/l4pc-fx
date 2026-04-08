package com.paytend.l4pc.fx.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Stub auth controller for standalone FX operation (google-sso disabled).
 * Returns a mock session so the portal UI can load without the pricing backend.
 */
@RestController
@RequestMapping("/pc/auth")
public class AuthController {

    @GetMapping("/session")
    public Map<String, Object> session() {
        return Map.of(
                "authenticated", true,
                "user", Map.of(
                        "email", "fx-operator@paytend.com",
                        "name", "FX Operator",
                        "picture", ""
                )
        );
    }

    @PostMapping("/logout")
    public void logout() {
        // no-op in standalone mode
    }
}
