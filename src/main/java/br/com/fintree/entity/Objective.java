package br.com.fintree.entity;

import br.com.fintree.domain.ObjectiveStatus;
import br.com.fintree.domain.ObjectiveType;
import io.quarkus.mongodb.panache.PanacheMongoEntity;
import io.quarkus.mongodb.panache.common.MongoEntity;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@MongoEntity(collection = "objectives")
public class Objective extends PanacheMongoEntity {

    public String userId;         // Firebase UID
    public String title;
    public ObjectiveType type;
    public BigDecimal targetAmount;
    public LocalDate targetDate;
    public ObjectiveStatus status;
    public String strategyId;     // Optional reference to a Strategy (ObjectId hex)
    public Instant createdAt;
    public Instant updatedAt;

    public static List<Objective> findByUserId(String userId) {
        return list("userId", userId);
    }

    public static Objective findByIdAndUserId(String id, String userId) {
        return find("_id = ?1 and userId = ?2", new ObjectId(id), userId).firstResult();
    }
}
