package com.campost.dmp.security.entity;


import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "audit_log")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ts", nullable = false)
    private Instant ts;

    private Long userId;

    @Column(length = 100)
    private String username;

    @Column(length = 64, nullable = false)
    private String action;

    @Column(length = 64)
    private String entity;

    @Column(name = "entity_id", length = 64)
    private String entityId;

    @Column(length = 16, nullable = false)
    private String outcome;

    @Column(length = 16, nullable = false)
    private String severity;

    @Column(length = 64)
    private String ip;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    @Column(name = "agence", length = 150)
    private String agence;

    @Lob
    private String details;
}
