package br.com.fintree.dto;

import java.time.Instant;
import java.time.LocalDate;

public record B3LinkResponse(
        String status,
        String maskedDocument,
        String optInUrl,
        boolean configured,
        Instant lastSyncAt,
        LocalDate referenceDate,
        String lastError,
        int positionsCount,
        int earningsCount
) {
}
