package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "tarification",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_tarification_name", columnNames = "name")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tarification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 150, unique = true)
    private String name;

    @Column(name = "algorithme", nullable = false, columnDefinition = "TEXT")
    private String algorithme;

    @Column(name = "parametre", columnDefinition = "TEXT")
    private String parametre;

    @Column(name = "actif", nullable = false)
    private Boolean actif;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Initialisation automatique à la création
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // Valeur par défaut
        if (this.actif == null) {
            this.actif = Boolean.TRUE;
        }
    }

    /**
     * Mise à jour automatique
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    @Override
    public String toString() {
        return "Tarification{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", algorithme='" + algorithme + '\'' +
                ", parametre='" + parametre + '\'' +
                ", actif=" + actif +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}
