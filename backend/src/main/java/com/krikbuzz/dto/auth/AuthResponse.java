
package com.krikbuzz.dto.auth;

public record AuthResponse(
        String token,
        UserResponse user
) {

    public record UserResponse(
            Long id,
            String name,
            String email,
            String role
    ) {}
}
