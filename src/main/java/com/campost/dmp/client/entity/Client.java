package com.campost.dmp.client.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

import com.campost.dmp.referentiel.entity.Arrondissement;
import com.campost.dmp.referentiel.entity.Pays;
import com.campost.dmp.referentiel.entity.TypeClient;

@Entity
@Table(name = "client", uniqueConstraints = {@UniqueConstraint(name = "uk_client_code", columnNames = {"code"})})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String code;

    @Column(name = "raison_sociale", nullable = false, length = 150)
    private String raisonSociale;

    // Relation Many-to-One vers TypeClient
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "type_client_id", nullable = false)
    private TypeClient typeClient;

    @Column(length = 255)
    private String adresse;

    // Relation Many-to-One vers Arrondissement
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ville_id")
    private Arrondissement ville;

    // Relation Many-to-One vers Pays
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pays_id")
    private Pays pays;

    @Column(length = 120)
    private String email;

    @Column(length = 40)
    private String tel;

    @Column(length = 60)
    private String nif;

    @Column(name = "compte_bancaire", length = 60)
    private String compteBancaire;

   /* @Column(name = "applique_tva")
    private Boolean appliqueTva = Boolean.TRUE;*/

    @Column(name = "remise_pct", precision = 6, scale = 3)
    private BigDecimal remisePct = BigDecimal.ZERO;

    @Column(nullable = false) 
    private boolean status;  
   
}
