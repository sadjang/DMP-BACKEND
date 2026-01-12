package com.campost.dmp.referentiel.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "groupe_permission",
       uniqueConstraints = { @UniqueConstraint(name = "uq_group_menu", columnNames = {"groupe_id","menu_id"}) })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GroupePermission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "groupe_id")
    private Groupe groupe;

    @ManyToOne(optional = false)
    @JoinColumn(name = "menu_id")
    private AppMenu menu;

    @Column(name = "can_view")
    private Boolean canView = Boolean.FALSE;
    @Column(name = "can_add")
    private Boolean canAdd = Boolean.FALSE;
    @Column(name = "can_edit")
    private Boolean canEdit = Boolean.FALSE;
    @Column(name = "can_delete")
    private Boolean canDelete = Boolean.FALSE;
    @Column(name = "can_validate")
    private Boolean canValidate = Boolean.FALSE;
    @Column(name = "can_print")
    private Boolean canPrint = Boolean.FALSE;
}
