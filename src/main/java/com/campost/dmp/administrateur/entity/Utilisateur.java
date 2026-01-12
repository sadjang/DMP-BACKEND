package com.campost.dmp.administrateur.entity;

import com.campost.dmp.referentiel.entity.Agence;
import com.campost.dmp.referentiel.entity.Groupe;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "utilisateur",
       uniqueConstraints = {
           @UniqueConstraint(name = "uk_user_login", columnNames = {"login"}),
           @UniqueConstraint(name = "uk_user_matricule", columnNames = {"matricule"})
       })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 50)
    private String matricule;

    @Column(length = 100)
    private String nom;

    @Column(length = 100)
    private String prenom;   

    @Column(length = 100)
    private String email;

    @Column(name = "active", nullable = false)
    private Boolean active = Boolean.TRUE;

    @ManyToOne
    @JoinColumn(name = "agence_id") 
    private Agence agence;

    @Column(name = "client_id")
    private Long clientId;

    @Column(name = "must_change_password", nullable = false)
    private Boolean mustChangePassword = Boolean.FALSE;

    @Column(name = "login", length = 100, nullable = false)
    private String login;

    @JsonIgnore
    @Column(name = "password_hash", length = 100, nullable = true)
    private String passwordHash;

    @Column(nullable = false)
    private boolean loginup= Boolean.FALSE; 
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @ManyToMany
    @JoinTable(name = "utilisateur_groupe",
               joinColumns = @JoinColumn(name = "utilisateur_id"),
               inverseJoinColumns = @JoinColumn(name = "groupe_id"))
    @Builder.Default
    private Set<Groupe> groupes = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
