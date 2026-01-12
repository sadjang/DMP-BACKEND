package com.campost.dmp.facturation.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "ligne_bon")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LigneBon {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bon_id", nullable = false)
    private BonPriseEnCharge bon;

    @Column(length = 200)
    private String description;

    @Column(name = "poids_reel", precision = 10, scale = 3)
    private BigDecimal poidsReel = BigDecimal.ZERO;

    @Column(name = "poids_volum", precision = 10, scale = 3)
    private BigDecimal poidsVolum = BigDecimal.ZERO;

    @Column
    private Boolean ar = Boolean.FALSE;

    @Column(name = "service_special", length = 120)
    private String serviceSpecial;
}
