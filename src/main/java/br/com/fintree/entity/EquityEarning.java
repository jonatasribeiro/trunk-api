package br.com.fintree.entity;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import io.quarkus.mongodb.panache.common.MongoEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@MongoEntity(collection = "equity_earnings")
public class EquityEarning extends PanacheMongoEntity {

    public String userId;
    public String source;
    public String ticker;
    public String type;
    public LocalDate payday;
    public BigDecimal quantity;
    public BigDecimal valuePerShare;
    public BigDecimal total;
    public String broker;
    public String movementType;
    public Instant syncedAt;

    public static List<EquityEarning> findByUserId(String userId) {
        return list("userId", userId);
    }

    public static void deleteByUserAndSource(String userId, String source) {
        delete("userId = ?1 and source = ?2", userId, source);
    }
}
