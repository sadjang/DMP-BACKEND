package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "taux")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Taux {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String libelle;

    @Column(nullable = false, precision = 8, scale = 3)
    private BigDecimal valeur;

    @Column
    private Boolean actif = Boolean.TRUE;
}
