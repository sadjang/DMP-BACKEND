package com.campost.dmp.facturation.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "parametre_systeme")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ParametreSysteme {
    @Id
    @Column(name = "k", length = 100)
    private String key;

    @Column(name = "v", nullable = false, length = 255)
    private String value;
}
