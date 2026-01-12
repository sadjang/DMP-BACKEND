package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "app_menu", uniqueConstraints = {
        @UniqueConstraint(name = "uk_menu_code", columnNames = {"code"})
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AppMenu {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String libelle;

    @Column(length = 255)
    private String description;
}
