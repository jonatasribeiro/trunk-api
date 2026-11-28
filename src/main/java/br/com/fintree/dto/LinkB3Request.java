package br.com.fintree.dto;

import jakarta.validation.constraints.NotBlank;

public record LinkB3Request(@NotBlank String documentNumber) {
}
