package com.campost.dmp.facturation.entity;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.client.entity.Client;
import com.campost.dmp.enumeration.EtatFacturation;
import com.campost.dmp.enumeration.ModePaiement;
import com.campost.dmp.referentiel.entity.*;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "envoi",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_envoi_numero", columnNames = "numero_envoi")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Envoi {

    /* ===================== IDENTITE ===================== */

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_envoi", nullable = false, length = 20)
    private String numeroEnvoi;

    /* ===================== ACTEURS ===================== */

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id")
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expediteur_id")
    private Client expediteur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deposant_id")
    private Client deposant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destinataire_id")
    private Client destinataire;
 
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agence_id", nullable = false)
    private Agence agence;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id")
    private Utilisateur utilisateur;

    /* ===================== ETAT & DATES ===================== */

    @Column(name = "date_depot", nullable = false)
    private Instant dateDepot = Instant.now();

    @Column(name = "statut", nullable = false, length = 20)
    private String statut = "BROUILLON";

    @Enumerated(EnumType.STRING)
    @Column(name = "etat_facturation", nullable = false, length = 20)
    private EtatFacturation etatFacturation = EtatFacturation.NON_FACTURE;

    /* ===================== MONTANTS ===================== */

    @Column(name = "total_ht", nullable = false)
    private BigDecimal totalHt = BigDecimal.ZERO;

    @Column(name = "total_tva", nullable = false)
    private BigDecimal totalTva = BigDecimal.ZERO;

    @Column(name = "total_ttc", nullable = false)
    private BigDecimal totalTtc = BigDecimal.ZERO;

    @Column(name = "devise", nullable = false, length = 8)
    private String devise = "XAF";

    /* ===================== PAIEMENT ===================== */

    @Enumerated(EnumType.STRING)
    @Column(name = "mode_paiement", length = 20)
    private ModePaiement modePaiement;

    /* ===================== EXPEDITION ===================== */

    @Column(name = "exped_adresse", length = 255)
    private String expedAdresse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exped_region_id")
    private Region expedRegion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exped_ville_id")
    private Arrondissement expedVille;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exped_pays_id")
    private Pays expedPays;

    @Column(name = "exped_tel", length = 64)
    private String expedTel;

    @Column(name = "exped_email", length = 150)
    private String expedEmail;

    /* ===================== INFOS DEPOSANT ===================== */

    @Column(name = "deposant_nom", length = 150)
    private String deposantNom;

    @Column(name = "deposant_cni", length = 64)
    private String deposantCni;

    @Column(name = "deposant_tel", length = 64)
    private String deposantTel;

    /* ===================== INFOS DESTINATAIRE ===================== */

    @Column(name = "dest_nom", length = 100)
    private String destNom;

    @Column(name = "dest_prenom", length = 100)
    private String destPrenom;

    @Column(name = "dest_adresse", length = 255)
    private String destAdresse;

    @Column(name = "dest_ville", length = 100)
    private String destVille;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dest_region_id")
    private Region destRegion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dest_arrondissement_id")
    private Arrondissement destArrondissement;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dest_pays_id", nullable = false)
    private Pays destPays;

    @Column(name = "dest_tel", length = 64)
    private String destTel;

    @Column(name = "precision_info", length = 255)
    private String precision;

    /* ===================== COLIS ===================== */

    @OneToMany(
        mappedBy = "envoi",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    @Builder.Default
    private List<Colis> colis = new ArrayList<>();
}
