package br.com.fintree.entity;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import io.quarkus.mongodb.panache.common.MongoEntity;

import java.time.Instant;
import java.time.LocalDate;

@MongoEntity(collection = "b3_consents")
public class B3Consent extends PanacheMongoEntity {

    public String userId;
    public String documentNumber;
    public String status;
    public Instant linkedAt;
    public Instant lastSyncAt;
    public LocalDate referenceDate;
    public String lastError;
    public int positionsCount;
    public int earningsCount;

    public static B3Consent findByUserId(String userId) {
        return find("userId", userId).firstResult();
    }
}
