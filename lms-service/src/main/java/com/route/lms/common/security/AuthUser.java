package com.route.lms.common.security;

import com.route.lms.user.entity.Role;

public record AuthUser(Long id, String email, Role role) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
