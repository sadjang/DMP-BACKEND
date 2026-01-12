package com.campost.dmp.enumeration;

public enum EtatFacturation {
    NON_FACTURE,   // L'envoi n'a pas encore été facturé
    FACTURE,       // La facture a été générée
    PAYE,          // La facture a été réglée
    PARTIELLEMENT_PAYE, // Paiement partiel
    ANNULÉ         // Facturation annulée
}
