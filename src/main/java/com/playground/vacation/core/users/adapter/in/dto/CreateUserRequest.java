package com.playground.vacation.core.users.adapter.in.dto;

import java.util.Set;

import com.playground.vacation.core.users.domain.model.UserPermission;

public record CreateUserRequest(
        String name,
        String email,
        String password,
        Set<UserPermission> permissions) {
}
