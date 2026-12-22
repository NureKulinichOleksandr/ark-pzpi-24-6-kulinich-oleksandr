package org.chivqsss.security;

import org.chivqsss.domains.Role;

import java.util.UUID;

/**
 * Автентифікований суб'єкт запиту: користувач (JWT) або пристрій (ключ поста).
 * Обидва несуть ідентифікатор замовника для ізоляції даних.
 */
public sealed interface AuthPrincipal permits AuthPrincipal.User, AuthPrincipal.Device {

    UUID tenantId();

    record User(UUID userId, UUID tenantId, Role role, String email) implements AuthPrincipal {
    }

    record Device(UUID postId, UUID tenantId) implements AuthPrincipal {
    }
}
