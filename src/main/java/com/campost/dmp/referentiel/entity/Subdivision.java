package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "subdivision",
        uniqueConstraints = { @UniqueConstraint(name = "uk_subdivision_pays_code", columnNames = {"pays_id", "code"}) })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Subdivision {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pays_id", nullable = false)
    private Pays pays;

    @Column(nullable = false, length = 64)
    private String code;

    @Column(nullable = false, length = 200)
    private String nom;

    @Column(nullable = false)
    private Integer niveau; // 1: région/état, 2: département, 3: arrondissement, etc.

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Subdivision parent;
}
