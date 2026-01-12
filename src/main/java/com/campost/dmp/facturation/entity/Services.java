package com.campost.dmp.facturation.entity;

import com.campost.dmp.referentiel.entity.NumeroEnvoi;
import com.campost.dmp.referentiel.entity.Tarification;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "services",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_services_name", columnNames = "name")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Services {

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

    @Column(nullable = false, length = 50)
    private String code;

    @Column(columnDefinition = "TEXT")
    private String description;

    /* =======================
       Relation TypeEnvoie
       ======================= */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @JoinColumn(
        name = "type_envoi_id", 
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_services_type_envoi")
    )
    private TypeEnvoie typeEnvoi;

    /* =======================
       Relation Tarification
       ======================= */
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @JoinColumn(name = "tarification_id")
    private Tarification tarification;
    
    
    /* =======================
    Relation Tarification
    ======================= */
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @JoinColumn(name = "numero_envoi_id")
    private NumeroEnvoi numeroEnvoi; 

    /* =======================
       Champs d’audit
       ======================= */
    @Column(name = "create_at", nullable = false, updatable = false)
    private LocalDateTime createAt; 

    @Column(name = "update_at")
    private LocalDateTime updateAt;
    
    @Column(name = "status")
    private boolean status;
    /* =======================
       Callbacks JPA
       ======================= */
    @PrePersist
    protected void onCreate() {
        this.createAt = LocalDateTime.now();
        this.updateAt = LocalDateTime.now();
        this.status=true;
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
        return "Services{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", code='" + code + '\'' +
                ", description='" + description + '\'' +
                ", typeEnvoiId=" + (typeEnvoi != null ? typeEnvoi.getId() : null) +
                ", tarificationId=" + (tarification != null ? tarification.getId() : null) +
                ", createAt=" + createAt +
                ", updateAt=" + updateAt +
                '}';
    }
}
