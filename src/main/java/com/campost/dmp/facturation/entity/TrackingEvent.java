package com.campost.dmp.facturation.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "tracking_event")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrackingEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "envoi_id", nullable = false)
    private Long envoiId;

    @Column(name = "date_event", nullable = false)
    private Instant dateEvent = Instant.now();

    @Column(name = "location", length = 150)
    private String location;

    @Column(name = "status", length = 50)
    private String status;

    @Column(name = "commentaire", length = 255)
    private String commentaire;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "user_id")
    private Long userId;
}
