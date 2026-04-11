package br.com.fintree.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.quarkus.jackson.ObjectMapperCustomizer;
import jakarta.inject.Singleton;
import org.bson.types.ObjectId;

@Singleton
public class ObjectMapperConfig implements ObjectMapperCustomizer {

    @Override
    public void customize(ObjectMapper mapper) {
        // Instant/LocalDate as ISO-8601 strings, not epoch arrays
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // MongoDB ObjectId → hex string (e.g. "507f1f77bcf86cd799439011")
        SimpleModule bsonModule = new SimpleModule("BsonModule");
        bsonModule.addSerializer(ObjectId.class, new ToStringSerializer(ObjectId.class));
        mapper.registerModule(bsonModule);
    }
}
