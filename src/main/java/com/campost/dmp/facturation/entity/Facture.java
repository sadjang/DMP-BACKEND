package com.campost.dmp.facturation.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "facture")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Facture {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String numero;

    @Column(name = "date_emission", nullable = false)
    private LocalDate dateEmission = LocalDate.now();

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "agence_id", nullable = false)
    private Long agenceId;

    @Column(precision = 12, scale = 2)
    private BigDecimal tva = BigDecimal.ZERO;

    @Column(name = "total_ht", precision = 12, scale = 2)
    private BigDecimal totalHt = BigDecimal.ZERO;

    @Column(name = "total_ttc", precision = 12, scale = 2)
    private BigDecimal totalTtc = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatutFacture statut = StatutFacture.BROUILLON;

    @OneToMany(mappedBy = "facture", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<LigneFacture> lignes = new ArrayList<>();

    public enum StatutFacture { BROUILLON, EMISE, PAYEE, ANNULEE, ARCHIVEE }
}
