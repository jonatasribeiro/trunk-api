package br.com.fintree.entity;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import io.quarkus.mongodb.panache.common.MongoEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@MongoEntity(collection = "equity_positions")
public class EquityPosition extends PanacheMongoEntity {

    public String userId;
    public String source;
    public String ticker;
    public String marketId;
    public String bookId;
    public String liquidity;
    public String productType;
    public String broker;
    public BigDecimal quantity;
    public BigDecimal closingPrice;
    public BigDecimal marketValue;
    public LocalDate referenceDate;
    public String isin;
    public Instant syncedAt;

    public static List<EquityPosition> findByUserId(String userId) {
        return list("userId", userId);
    }

    public static void deleteByUserAndSource(String userId, String source) {
        delete("userId = ?1 and source = ?2", userId, source);
    }
}
