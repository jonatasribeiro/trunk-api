package br.com.fintree.b3;

import br.com.fintree.entity.EquityEarning;
import br.com.fintree.entity.EquityPosition;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class B3EquityMapperTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final Instant syncedAt = Instant.parse("2026-11-28T12:00:00Z");

    @Test
    void acceptsAValidCpfAndRejectsARepeatedOne() {
        assertEquals("39053344705", B3Documents.cpf("390.533.447-05"));
        assertNull(B3Documents.cpf("111.111.111-11"));
        assertEquals("***.***.447-05", B3Documents.mask("39053344705"));
    }

    @Test
    void mapsTheEquitiesCloseAndSkipsAZeroBalance() throws Exception {
        String body = """
                {"data":{"equitiesPositions":[
                  {"tickerSymbol":"PETR4","productTypeName":"Ações","equitiesQuantity":100,
                   "closingPrice":38.5,"updateValue":3850,"participantName":"XP",
                   "referenceDate":"2026-11-27","isin":"BRPETRACNPR6"},
                  {"tickerSymbol":"VALE3","productTypeName":"Ações","equitiesQuantity":0,"updateValue":0},
                  {"tickerSymbol":"HGLG11","productTypeName":"FII","productCategoryName":"Fundo imobiliário",
                   "equitiesQuantity":10,"closingPrice":160,"updateValue":1600,"participantName":"Genial",
                   "referenceDate":"2026-11-27"},
                  {"tickerSymbol":"AAPL34","productTypeName":"BDR","equitiesQuantity":5,"updateValue":700},
                  {"tickerSymbol":"PQLL11","productTypeName":"FIP","equitiesQuantity":1,"updateValue":1000}
                ]}}
                """;

        List<EquityPosition> positions = B3EquityMapper.positions("user", mapper.readTree(body), syncedAt);

        assertEquals(4, positions.size());
        assertEquals("PETR4", positions.get(0).ticker);
        assertEquals("acoes", positions.get(0).marketId);
        assertEquals("local_equity", positions.get(0).bookId);
        assertEquals("liquid", positions.get(0).liquidity);
        assertEquals("XP", positions.get(0).broker);
        assertEquals(LocalDate.parse("2026-11-27"), positions.get(0).referenceDate);
        assertEquals(0, positions.get(0).marketValue.compareTo(new java.math.BigDecimal("3850")));
        assertEquals("fii", positions.get(1).marketId);
        assertEquals("local_real_estate", positions.get(1).bookId);
        assertEquals("global_equity", positions.get(2).bookId);
        assertEquals("illiquid", positions.get(3).liquidity);
    }

    @Test
    void keepsDividendCreditsAndLeavesPurchasesOut() throws Exception {
        String body = """
                {"data":{"equitiesPeriods":[{"equitiesMovements":[
                  {"tickerSymbol":"PETR4","movementType":"Dividendo","operationType":"Credito",
                   "referenceDate":"2026-03-15","equitiesQuantity":100,"unitPrice":1.5,
                   "operationValue":150,"participantName":"XP"},
                  {"tickerSymbol":"PETR4","movementType":"Juros sobre capital próprio","operationType":"Credito",
                   "referenceDate":"2026-08-01","operationValue":40},
                  {"tickerSymbol":"PETR4","movementType":"Compra","operationType":"Debito",
                   "referenceDate":"2026-01-10","operationValue":3800}
                ]}]}}
                """;

        List<EquityEarning> earnings = B3EquityMapper.earnings("user", mapper.readTree(body), syncedAt);

        assertEquals(List.of("dividend", "jcp"), earnings.stream().map(earning -> earning.type).toList());
        assertEquals(LocalDate.parse("2026-03-15"), earnings.get(0).payday);
        assertTrue(earnings.stream().noneMatch(earning -> "Compra".equals(earning.movementType)));
    }
}
