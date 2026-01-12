package com.campost.dmp.facturation.dto;

public record ServicesDto(
        Long id,
        String name,
        String code,
        String description,
        String typeEnvoiCode,   // <-- ici
        Long tarificationId
) {}
