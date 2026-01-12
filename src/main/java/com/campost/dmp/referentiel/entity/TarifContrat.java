package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "tarif_contrat")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TarifContrat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal poids_inf;

    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal poids_sup;

    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal z1 = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal z2 = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal z3 = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal z4 = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal z5 = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal z6 = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal z7 = BigDecimal.ZERO;
}
