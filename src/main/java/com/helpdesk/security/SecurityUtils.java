package com.helpdesk.security;

import org.springframework.security.core.Authentication;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static String getEmail(Authentication auth) {
        if (auth == null) return null;
        return auth.getName();
    }

    public static boolean isAgent(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> {
                    String role = a.getAuthority();
                    return "ROLE_AGENT".equals(role)
                            || "ROLE_MANAGER".equals(role)
                            || "ROLE_ADMIN".equals(role);
                });
    }
}
