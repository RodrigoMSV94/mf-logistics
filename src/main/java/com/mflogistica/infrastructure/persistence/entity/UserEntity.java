package com.mflogistica.infrastructure.persistence.entity;

import com.mflogistica.domain.model.EstadoUsuario;
import com.mflogistica.domain.model.TipoDocumento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 50)
    private String role;

    @Column(name = "first_names", length = 120)
    private String firstNames;

    @Column(length = 120)
    private String surnames;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", length = 20)
    private TipoDocumento documentType;

    @Column(name = "document_number", length = 30, unique = true)
    private String documentNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoUsuario status = EstadoUsuario.ACTIVO;

}
