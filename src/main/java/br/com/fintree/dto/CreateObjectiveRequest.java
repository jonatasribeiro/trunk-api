package br.com.fintree.dto;

import br.com.fintree.domain.ObjectiveType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateObjectiveRequest(
        @NotBlank String title,
        @NotNull ObjectiveType type,
        @NotNull @DecimalMin("0.01") BigDecimal targetAmount,
        @NotNull @Future LocalDate targetDate,
        String strategyId
) {}
