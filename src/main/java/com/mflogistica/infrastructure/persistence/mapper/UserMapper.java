package com.mflogistica.infrastructure.persistence.mapper;

import com.mflogistica.domain.model.EstadoUsuario;
import com.mflogistica.domain.model.TipoDocumento;
import com.mflogistica.domain.model.User;
import com.mflogistica.infrastructure.persistence.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public User toDomain(UserEntity entity) {
        return new User(
                entity.getId(),
                entity.getUsername(),
                entity.getPassword(),
                entity.getFullName(),
                entity.getRole(),
                entity.getFirstNames(),
                entity.getSurnames(),
                entity.getDocumentType() == null ? null : entity.getDocumentType().name(),
                entity.getDocumentNumber(),
                entity.getStatus() == null ? null : entity.getStatus().name()
        );
    }

    public UserEntity toEntity(User domain) {
        UserEntity entity = new UserEntity();
        entity.setId(domain.id());
        entity.setUsername(domain.username());
        entity.setPassword(domain.password());
        entity.setFullName(domain.fullName());
        entity.setRole(domain.role());
        entity.setFirstNames(domain.firstNames());
        entity.setSurnames(domain.surnames());
        entity.setDocumentType(domain.documentType() == null
                ? null : TipoDocumento.valueOf(domain.documentType()));
        entity.setDocumentNumber(domain.documentNumber());
        entity.setStatus(domain.status() == null
                ? EstadoUsuario.ACTIVO : EstadoUsuario.valueOf(domain.status()));
        return entity;
    }
}
