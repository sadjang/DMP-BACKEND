package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "tarif_pays",
        uniqueConstraints = { @UniqueConstraint(name = "uk_tarif_pays_unique", columnNames = {"pays_id", "poids_inf", "poids_sup"}) })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TarifPays {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pays_id", nullable = false)
    private Pays pays;

    @Column(name = "poids_inf", nullable = false, precision = 10, scale = 3)
    private BigDecimal poidsInf;

    @Column(name = "poids_sup", nullable = false, precision = 10, scale = 3)
    private BigDecimal poidsSup;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal prix;
}
