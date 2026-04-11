package br.com.fintree.dto;

import br.com.fintree.domain.ObjectiveStatus;
import br.com.fintree.domain.ObjectiveType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateObjectiveRequest(
        @NotBlank String title,
        @NotNull ObjectiveType type,
        @NotNull @DecimalMin("0.01") BigDecimal targetAmount,
        @NotNull LocalDate targetDate,
        @NotNull ObjectiveStatus status,
        String strategyId
) {}
