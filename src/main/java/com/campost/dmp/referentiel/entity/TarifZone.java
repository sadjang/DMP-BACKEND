package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "tarif_zone",
        uniqueConstraints = { @UniqueConstraint(name = "uk_tarif_zone", columnNames = {"zone_id", "poids_inf", "poids_sup"}) })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TarifZone {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "zone_id", nullable = false)
    private Long zoneId;

    @Column(name = "poids_inf", nullable = false, precision = 10, scale = 3)
    private BigDecimal poidsInf;

    @Column(name = "poids_sup", nullable = false, precision = 10, scale = 3)
    private BigDecimal poidsSup;

    @Column(name = "prix", nullable = false, precision = 12, scale = 2)
    private BigDecimal prix;
}
