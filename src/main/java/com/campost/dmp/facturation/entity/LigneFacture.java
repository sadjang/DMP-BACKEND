package com.campost.dmp.facturation.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "ligne_facture")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LigneFacture {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "facture_id", nullable = false)
    private Facture facture;

    @Column(name = "poids_reel", precision = 10, scale = 3)
    private BigDecimal poidsReel = BigDecimal.ZERO;

    @Column(name = "poids_volum", precision = 10, scale = 3)
    private BigDecimal poidsVolum = BigDecimal.ZERO;

    @Column(name = "zone_index")
    private Byte zoneIndex; // 1..7

    @Column(name = "pu", precision = 12, scale = 2)
    private BigDecimal pu = BigDecimal.ZERO;

    @Column
    private Integer qte = 1;

    @Column(precision = 12, scale = 2)
    private BigDecimal montant = BigDecimal.ZERO;

    @Column
    private Boolean ar = Boolean.FALSE;

    @Column(name = "service_special", length = 120)
    private String serviceSpecial;
}
