package com.route.lms.common.security;

import com.route.lms.user.entity.Role;

/** The logged-in user, read from the access token. */
public record AuthUser(Long id, String email, Role role) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
