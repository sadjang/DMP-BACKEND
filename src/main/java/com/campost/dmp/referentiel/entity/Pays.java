package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
@Entity
@Table(name = "pays", uniqueConstraints = {@UniqueConstraint(name = "uk_pays_code", columnNames = {"code"})})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Pays {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 3)
    private String code; // ISO 3166-1 alpha-2 or alpha-3 (nous utiliserons alpha-2)

    @Column(nullable = false, length = 150)
    private String nom;
     
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt; 

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
