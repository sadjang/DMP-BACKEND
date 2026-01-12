package com.campost.dmp.facturation.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "envoi_paiement")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EnvoiPaiement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "envoi_id", nullable = false)
    private Long envoiId;

    @Column(name = "mode", nullable = false, length = 20)
    private String mode;

    @Column(name = "montant", nullable = false, precision = 18, scale = 2)
    private BigDecimal montant;

    @Column(name = "reference", length = 100)
    private String reference;

    @Column(name = "date_paiement", nullable = false)
    @Builder.Default
    private Instant datePaiement = Instant.now();
}
