package com.campost.dmp.facturation.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "service_special", uniqueConstraints = {
        @UniqueConstraint(name = "uk_service_agence_code", columnNames = {"utilisateur_id", "code"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceSpecial {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "utilisateur_id", nullable = false)
    private Long utilisateurId;

    @Column(nullable = false, length = 50)
    private String code; // e.g., ACCUSE_RECEPTION

    @Column(nullable = false, length = 150)
    private String libelle;

    @Column(name = "montant_ht", nullable = false) 
    private BigDecimal montantHt = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean actif = true;

    // Champs de suivi
    @Column(name = "create_at", nullable = false, updatable = false)
    private LocalDateTime createAt;

    @Column(name = "update_at")
    private LocalDateTime updateAt;

    @PrePersist
    protected void onCreate() {
        this.createAt = LocalDateTime.now();
       // this.updateAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updateAt = LocalDateTime.now();
    }
}
