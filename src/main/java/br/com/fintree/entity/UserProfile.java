package br.com.fintree.entity;

import br.com.fintree.domain.UserRole;
import io.quarkus.mongodb.panache.PanacheMongoEntity;
import io.quarkus.mongodb.panache.common.MongoEntity;

import java.time.Instant;

@MongoEntity(collection = "user_profiles")
public class UserProfile extends PanacheMongoEntity {

    public String firebaseUid;
    public String email;
    public String name;
    public UserRole role;
    public Instant createdAt;
    public Instant updatedAt;

    public static UserProfile findByFirebaseUid(String uid) {
        return find("firebaseUid", uid).firstResult();
    }
}
