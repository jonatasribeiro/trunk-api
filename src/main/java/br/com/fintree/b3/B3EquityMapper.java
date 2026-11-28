package br.com.fintree.b3;

import br.com.fintree.entity.EquityEarning;
import br.com.fintree.entity.EquityPosition;
import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class B3EquityMapper {

    private B3EquityMapper() {
    }

    public static List<EquityPosition> positions(String userId, JsonNode body, Instant syncedAt) {
        List<EquityPosition> positions = new ArrayList<>();
        for (JsonNode row : array(body, "data", "equitiesPositions")) {
            BigDecimal quantity = decimal(row, "equitiesQuantity");
            if (quantity == null || quantity.signum() == 0) continue;
            EquityPosition position = new EquityPosition();
            position.userId = userId;
            position.source = "B3";
            position.ticker = text(row, "tickerSymbol");
            position.marketId = marketId(text(row, "productTypeName"), text(row, "productCategoryName"));
            position.bookId = InvestmentBooks.bookId(position.marketId);
            position.liquidity = InvestmentBooks.liquidity(position.bookId);
            position.productType = text(row, "productTypeName");
            position.broker = text(row, "participantName");
            position.quantity = quantity;
            position.closingPrice = decimal(row, "closingPrice");
            position.marketValue = decimal(row, "updateValue");
            position.referenceDate = date(row, "referenceDate");
            position.isin = text(row, "isin");
            position.syncedAt = syncedAt;
            if (position.ticker != null) positions.add(position);
        }
        return positions;
    }

    public static List<EquityEarning> earnings(String userId, JsonNode body, Instant syncedAt) {
        List<EquityEarning> earnings = new ArrayList<>();
        JsonNode periods = body.path("data").path("equitiesPeriods");
        if (!periods.isArray()) return earnings;
        for (JsonNode period : periods) {
            for (JsonNode row : array(period, "equitiesMovements")) {
                String type = earningType(text(row, "movementType"), text(row, "operationType"), text(row, "movementTypeDetailCode"));
                if (type == null) continue;
                EquityEarning earning = new EquityEarning();
                earning.userId = userId;
                earning.source = "B3";
                earning.ticker = text(row, "tickerSymbol");
                earning.type = type;
                earning.payday = date(row, "referenceDate");
                earning.quantity = decimal(row, "equitiesQuantity");
                earning.valuePerShare = decimal(row, "unitPrice");
                earning.total = decimal(row, "operationValue");
                earning.broker = text(row, "participantName");
                earning.movementType = text(row, "movementType");
                earning.syncedAt = syncedAt;
                if (earning.ticker != null && earning.payday != null && earning.total != null) {
                    earnings.add(earning);
                }
            }
        }
        return earnings;
    }

    public static String marketId(String productType, String category) {
        String text = fold(productType + " " + category);
        if (text.contains("opcao")) return "opcoes";
        if (text.contains("etf") && text.contains("renda fixa")) return "etf_rf";
        if (text.contains("etf")) return "etf";
        if (text.contains("fii") || text.contains("imobili")) return "fii";
        if (text.contains("bdr")) return "bdr";
        if (text.contains("termo")) return "termo";
        if (text.contains("fiagro")) return "fiagro";
        if (text.contains("fidc")) return "fidc";
        if (text.contains("infra")) return "fi_infra";
        if (text.contains("fip")) return "fip";
        return "acoes";
    }

    public static String earningType(String movementType, String operationType, String detail) {
        String text = fold(movementType + " " + operationType + " " + detail);
        if (text.contains("jcp") || text.contains("juros sobre capital")) return "jcp";
        if (text.contains("divid")) return "dividend";
        if (text.contains("rendiment")) return "income";
        if (text.contains("bonific")) return "bonus";
        if (text.contains("amortiz")) return "amortization";
        return null;
    }

    private static List<JsonNode> array(JsonNode node, String... path) {
        JsonNode current = node;
        for (String step : path) current = current.path(step);
        List<JsonNode> rows = new ArrayList<>();
        if (current.isArray()) current.forEach(rows::add);
        return rows;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return null;
        String text = value.asText().trim();
        return text.isEmpty() ? null : text;
    }

    private static BigDecimal decimal(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || value.asText().isBlank()) return null;
        return new BigDecimal(value.asText()).setScale(8, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    private static LocalDate date(JsonNode node, String field) {
        String text = text(node, field);
        if (text == null || text.length() < 10) return null;
        return LocalDate.parse(text.substring(0, 10));
    }

    private static String fold(String value) {
        String normalized = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{M}", "").toLowerCase();
    }
}
