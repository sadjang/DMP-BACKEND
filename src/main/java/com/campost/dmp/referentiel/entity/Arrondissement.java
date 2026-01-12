package com.campost.dmp.referentiel.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "arrondissements",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_arrondissement_name_region", columnNames = {"name", "region_id"})
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Arrondissement {

    /* =======================
       Identifiant
       ======================= */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /* =======================
       Champs métier
       ======================= */
    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    /* =======================
       Relation Région
       ======================= */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "region_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_arrondissement_region")
    )
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Region region;

    /* =======================
       toString sécurisé
       ======================= */
    @Override
    public String toString() {
        return "Arrondissement{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", regionId=" + (region != null ? region.getId() : null) +
                '}';
    }
}
