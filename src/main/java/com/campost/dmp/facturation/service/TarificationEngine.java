package com.campost.dmp.facturation.service;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;

import org.hibernate.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Service d'exécution d'un algorithme de tarification dynamique.
 * <p>
 * - script : texte Groovy qui doit retourner un nombre (BigDecimal ou Number)
 * - params : paramètres métier exposés au script via la variable "params".
 */
@Service
public class TarificationEngine {
	@PersistenceContext
    private EntityManager entityManager;
    private static final Logger log = LoggerFactory.getLogger(TarificationEngine.class);

    /**
     * Exécute un script Groovy de tarification.
     *
     * @param script texte du script (obligatoirement non nul)
     * @param params paramètres disponibles dans le script via la variable "params"
     * @return prix calculé (BigDecimal), ou ZERO en cas de résultat null
     */
   /* public BigDecimal executer(String script, Map<String, Object> params) {
        if (script == null || script.isBlank()) {
            throw new IllegalArgumentException("Le script de tarification est vide");
        }
        Binding binding = new Binding();
        binding.setVariable("params", params == null ? Map.of() : params);

        GroovyShell shell = new GroovyShell(binding);
        Object result;
        try {
            result = shell.evaluate(script);
        } catch (Exception ex) {
            log.error("Erreur lors de l'exécution du script de tarification", ex);
            throw new IllegalStateException("SCRIPT_TARIF_ERREUR: " + ex.getMessage(), ex);
        }

        if (result == null) return BigDecimal.ZERO;
        if (result instanceof BigDecimal bd) return bd;
        if (result instanceof Number n) return BigDecimal.valueOf(n.doubleValue());

        throw new IllegalStateException("Le script de tarification doit retourner un nombre (reçu: " + result.getClass().getName() + ")");
    }*/
    
    public BigDecimal executer(String algorithme, Map<String, Object> params) {

        try {
        	 Session session = entityManager.unwrap(Session.class);
            // 1. Créer le Binding
            Binding binding = new Binding();
            binding.setVariable("session", session);
            // 2. Injecter CHAQUE paramètre dans le Binding
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                binding.setVariable(entry.getKey(), entry.getValue());
            }
           
            // 3. Créer le GroovyShell AVEC le Binding
            GroovyShell shell = new GroovyShell(binding);

            // 4. Exécuter le script
            Object result = shell.evaluate(algorithme);

            // 5. Retour BigDecimal propre
            return new BigDecimal(result.toString());

        } catch (Exception e) {
            throw new RuntimeException(
                "Erreur d'exécution de l'algorithme : " + algorithme, e
            );
        }
    }
}
