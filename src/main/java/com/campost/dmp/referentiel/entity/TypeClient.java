package com.campost.dmp.referentiel.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "type_client", uniqueConstraints = {@UniqueConstraint(name = "uk_type_client_code", columnNames = {"code"})})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TypeClient {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20, unique = true)
    private String code;

    @Column(nullable = false, unique = true)
    private String libelle;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    /* =======================
    Champs d’audit
    ======================= */

 @Column(name = "create_at", nullable = false, updatable = false)
 private LocalDateTime createAt;

 @Column(name = "update_at", nullable = false)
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

 @Override
 public String toString() {
     return "TypeClient{" +
             "id=" + id +
             ", code='" + code + '\'' +
             ", libelle='" + libelle + '\'' +
             ", description='" + description + '\'' +
             ", createAt=" + createAt +
             ", updateAt=" + updateAt +
             '}';
 }
}
