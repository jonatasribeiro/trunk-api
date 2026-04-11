package br.com.fintree.entity;

import br.com.fintree.domain.Allocation;
import br.com.fintree.domain.RebalancingFrequency;
import br.com.fintree.domain.RiskProfile;
import io.quarkus.mongodb.panache.PanacheMongoEntity;
import io.quarkus.mongodb.panache.common.MongoEntity;

import java.time.Instant;
import java.util.List;

@MongoEntity(collection = "strategies")
public class Strategy extends PanacheMongoEntity {

    public String title;
    public String description;
    public String authorId;       // Firebase UID of the analyst
    public boolean isPublic;
    public RiskProfile riskProfile;
    public List<Allocation> allocations;
    public RebalancingFrequency rebalancingFrequency;
    public Instant createdAt;
    public Instant updatedAt;

    public static List<Strategy> findPublic() {
        return list("isPublic", true);
    }

    public static List<Strategy> findByAuthorId(String authorId) {
        return list("authorId", authorId);
    }
}
