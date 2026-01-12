package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "groupe", uniqueConstraints = {
        @UniqueConstraint(name = "uk_groupe_code", columnNames = {"code"})
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Groupe {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String libelle;

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private Boolean active = Boolean.TRUE;
}
