package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "zone", uniqueConstraints = {@UniqueConstraint(name = "uk_zone_code", columnNames = {"code"})})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Zone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(length = 100)
    private String nom;

    @Column(length = 100)
    private String libelle;

    /*@Enumerated(EnumType.STRING)
    @Column(length = 50)
    private ZoneType type;*/

    @Column(name = "pays_id")
    private Long paysId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    @ManyToMany 
    @JoinTable(
            name = "zone_pays",
            joinColumns = @JoinColumn(name = "zone_id"),
            inverseJoinColumns = @JoinColumn(name = "pays_id")
    )
    @Builder.Default
    private Set<Pays> pays = new HashSet<>();

    //public enum ZoneType { ORIGINE, DESTINATION, BOTH }
}
