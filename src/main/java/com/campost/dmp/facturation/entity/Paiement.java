package com.campost.dmp.facturation.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

import java.time.LocalDateTime;

@Entity
@Table(name = "paiement")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Paiement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "facture_id", nullable = false)
    private Long factureId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Mode mode = Mode.ESPECES;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Statut statut = Statut.ENREGISTRE;

    @Column(name = "ref_externe", length = 80)
    private String refExterne;

    @Column(name = "date_paiement")
    private LocalDateTime datePaiement = LocalDateTime.now();

    public enum Mode { ESPECES, CHEQUE, VIREMENT, MOBILE }
    public enum Statut { ENREGISTRE, VALIDE, REJETE }
}
