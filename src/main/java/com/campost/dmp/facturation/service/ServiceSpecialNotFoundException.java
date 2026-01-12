package com.campost.dmp.facturation.service;

public class ServiceSpecialNotFoundException extends RuntimeException {
    public ServiceSpecialNotFoundException(String code) {
        super("Service spécial introuvable pour le code : " + code);
    }
}