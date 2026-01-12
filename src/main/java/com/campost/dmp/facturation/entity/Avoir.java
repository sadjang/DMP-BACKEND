package com.campost.dmp.facturation.entity;


import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

import java.time.LocalDate;

@Entity
@Table(name = "avoir")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Avoir {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String numero;

    @Column(name = "facture_id", nullable = false)
    private Long factureId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;

    @Column(length = 255)
    private String motif;

    @Column(name = "date_avoir", nullable = false)
    private LocalDate dateAvoir = LocalDate.now();
}
