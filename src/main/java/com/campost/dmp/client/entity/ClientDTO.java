package com.campost.dmp.client.entity;

import java.math.BigDecimal;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClientDTO {
    private Long id;
    private String code;
    private String raisonSociale;
    private String adresse;
    private String email;
    private String tel;
    private String nif;
    private String compteBancaire;
    private Boolean status;
    private BigDecimal remisePct;

    // Infos TypeClient
    private Long typeClientId;
    private String typeClientLibelle;

    // Infos Ville
    private Long villeId;
    private String villeNom;

    // Infos Pays
    private Long paysId;
    private String paysNom;
}
