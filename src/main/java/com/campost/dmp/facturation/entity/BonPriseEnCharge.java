package com.campost.dmp.facturation.entity;


import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.campost.dmp.referentiel.entity.Zone;

@Entity
@Table(name = "bon_prise_en_charge")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BonPriseEnCharge {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String reference;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation = LocalDateTime.now();

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "agence_id", nullable = false)
    private Long agenceId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_zone_id")
    private Zone destinationZone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatutBon statut = StatutBon.BROUILLON;

    @OneToMany(mappedBy = "bon", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<LigneBon> lignes = new ArrayList<>();

    public enum StatutBon { BROUILLON, VALIDE, FACTURE }
}

