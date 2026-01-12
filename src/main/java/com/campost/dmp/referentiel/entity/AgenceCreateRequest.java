package com.campost.dmp.referentiel.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AgenceCreateRequest {
	private Long id;
    private String code;
    private String designation;
    private String telephoneFixe;
    private String fax;
    private String boitePostale;
    private String adresse;

    private IdOnlyDTO pays;
    private IdOnlyDTO region;
    private IdOnlyDTO ville;

    private Boolean active;
}
