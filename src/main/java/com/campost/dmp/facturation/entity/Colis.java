package com.campost.dmp.facturation.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.math.BigDecimal;

@Entity
@Table(name = "colis")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Colis {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "envoi_id", nullable = false)
    @JsonIgnore
    private Envoi envoi;

    
    @Column(name = "code_colis", nullable = false, unique = true)
    private String codeColis;


    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal poids;

    @Column(length = 255)
    private String description;
    
    @Column(name = "nature_colie", nullable = false)
    private String natureColis ;

   /* @Column(name = "prix_base_ht", nullable = false)
    private BigDecimal prixBaseHt = BigDecimal.ZERO;

    @Column(name = "prix_base_tva", nullable = false)
    private BigDecimal prixBaseTva = BigDecimal.ZERO;

    @Column(name = "prix_base_ttc", nullable = false)
    private BigDecimal prixBaseTtc = BigDecimal.ZERO;

    @Column(name = "accuse_reception", nullable = false)
    private boolean accuseReception = false;

    @Column(name = "ar_montant_ht", nullable = false)
    private BigDecimal arMontantHt = BigDecimal.ZERO;

    @Column(name = "ar_montant_tva", nullable = false)
    private BigDecimal arMontantTva = BigDecimal.ZERO;

    @Column(name = "ar_montant_ttc", nullable = false)
    private BigDecimal arMontantTtc = BigDecimal.ZERO;

    @Column(name = "tracking_interne", length = 50)
    private String trackingInterne;

    @Transient
    private Long zoneId;  */
}
