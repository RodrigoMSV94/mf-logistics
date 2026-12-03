package com.mflogistica.infrastructure.persistence.mapper;

import com.mflogistica.domain.model.User;
import com.mflogistica.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserMapperTest {

    @Test
    void shouldPreserveLogisticsProfileFieldsWhenMappingUser() {
        User user = new User(7L, "rodrigomsv", "encrypted-password", "Rodrigo Mauricio Serrano Vega",
                "CONDUCTOR", "Rodrigo Mauricio", "Serrano Vega", "DNI", "12345678Z", "ACTIVO");
        UserMapper mapper = new UserMapper();

        UserEntity entity = mapper.toEntity(user);
        User restored = mapper.toDomain(entity);

        assertEquals(user, restored);
    }
}
