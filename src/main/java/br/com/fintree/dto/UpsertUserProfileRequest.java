package br.com.fintree.dto;

import br.com.fintree.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpsertUserProfileRequest(
        @NotBlank @Email String email,
        @NotBlank String name,
        @NotNull UserRole role
) {}
