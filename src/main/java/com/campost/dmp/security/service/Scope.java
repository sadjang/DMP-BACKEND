package com.campost.dmp.security.service;

public enum Scope {
    USER,      // opérations faites par l'utilisateur lui-même
    AGENCE,    // agence de l'utilisateur
    REGION,    // région de l'agence de l'utilisateur
    GLOBAL     // tout le système
}
