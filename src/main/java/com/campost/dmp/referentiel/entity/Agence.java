package com.campost.dmp.referentiel.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "agence", uniqueConstraints = { @UniqueConstraint(name = "uk_agence_code", columnNames = { "code" }) })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Agence {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 10)
	private String code;

	@Column(length = 150)
	private String designation;

	@Column(name = "telephone_fixe", length = 40)
	private String telephoneFixe;

	@Column(name = "fax", length = 40)
	private String fax;

	@Column(name = "boite_postale", length = 40)
	private String boitePostale;

	@Column(length = 255)
	private String adresse;

	/*
	 * ======================= Relation Arrondissement =======================
	 */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
	@JoinColumn(name = "arrondissement_id", nullable = false, foreignKey = @ForeignKey(name = "fk_agence_arrondissement"))
	private Arrondissement arrondissement;

	/*
	 * ======================= Relation Pays =======================
	 */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
	@JoinColumn(name = "pays_id", nullable = false, foreignKey = @ForeignKey(name = "fk_agence_pays"))
	private Pays pays;

	/*
	 * ======================= Relation Région =======================
	 */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
	@JoinColumn(name = "region_id", nullable = false, foreignKey = @ForeignKey(name = "fk_agence_region"))
	private Region region;

	@Column(name = "active", nullable = false)
	private Boolean active = Boolean.TRUE;
}
