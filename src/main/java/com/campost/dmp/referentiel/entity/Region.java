package com.campost.dmp.referentiel.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "regions",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_regions_name", columnNames = "name")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Region {

    /* =======================
       Identifiant
       ======================= */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /* =======================
       Champs métier
       ======================= */
    @Column(nullable = false, length = 150, unique = true)
    private String name; 

    @Column(columnDefinition = "TEXT")
    private String description; 

    /* =======================
       Relation Pays
       ======================= */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @JoinColumn(
        name = "pays_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_region_pays")
    )
    private Pays pays;

    /* =======================
       Audit
       ======================= */
    @Column(name = "create_at", nullable = false, updatable = false)
    private LocalDateTime createAt;

    @Column(name = "update_at")
    private LocalDateTime updateAt;

    /* =======================
       Callbacks JPA
       ======================= */
    @PrePersist
    protected void onCreate() {
        this.createAt = LocalDateTime.now();
        this.updateAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updateAt = LocalDateTime.now();
    }

    /* =======================
       toString sécurisé
       ======================= */
    @Override
    public String toString() {
        return "Region{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", paysId=" + (pays != null ? pays.getId() : null) +
                ", createAt=" + createAt +
                ", updateAt=" + updateAt +
                '}';
    }
}
