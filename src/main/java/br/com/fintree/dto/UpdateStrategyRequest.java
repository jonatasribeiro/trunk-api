package br.com.fintree.dto;

import br.com.fintree.domain.Allocation;
import br.com.fintree.domain.RebalancingFrequency;
import br.com.fintree.domain.RiskProfile;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UpdateStrategyRequest(
        @NotBlank String title,
        String description,
        boolean isPublic,
        @NotNull RiskProfile riskProfile,
        @NotEmpty List<Allocation> allocations,
        @NotNull RebalancingFrequency rebalancingFrequency
) {}
