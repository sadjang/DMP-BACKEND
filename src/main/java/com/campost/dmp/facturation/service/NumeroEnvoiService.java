package com.campost.dmp.facturation.service;
import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campost.dmp.referentiel.entity.NumeroEnvoi;
import com.campost.dmp.referentiel.repository.NumeroEnvoiRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class NumeroEnvoiService {

    private final NumeroEnvoiRepository repository;
    private final EntityManager entityManager;

    /* ===================== CRUD ===================== */

    public NumeroEnvoi create(NumeroEnvoi numeroEnvoi) {
        numeroEnvoi.setId(null);
        return repository.save(numeroEnvoi);
    }

    @Transactional(readOnly = true)
    public List<NumeroEnvoi> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<NumeroEnvoi> findById(Long id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<NumeroEnvoi> findByName(String name) {
        return repository.findByName(name);
    }

   /* @Transactional(readOnly = true)
    public List<NumeroEnvoi> findActifs() {
        return repository.findByActifTrue();
    }*/

    public NumeroEnvoi update(Long id, NumeroEnvoi updated) {
        return repository.findById(id)
                .map(existing -> {
                    existing.setName(updated.getName());
                    existing.setAlgorithme(updated.getAlgorithme());
                    existing.setParametre(updated.getParametre());
                    existing.setActif(updated.getActif());
                    return repository.save(existing);
                })
                .orElseThrow(() ->
                        new IllegalArgumentException("NumeroEnvoi introuvable : id=" + id)
                );
    }

    public NumeroEnvoi setActif(Long id, boolean actif) {
        return repository.findById(id)
                .map(ne -> {
                    ne.setActif(actif);
                    return repository.save(ne);
                })
                .orElseThrow(() ->
                        new IllegalArgumentException("NumeroEnvoi introuvable : id=" + id)
                );
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new IllegalArgumentException("NumeroEnvoi introuvable : id=" + id);
        }
        repository.deleteById(id);
    }

    /* ===================== GROOVY EXECUTION ===================== */

    /**
     * Exécute dynamiquement un algorithme Groovy stocké en base
     *
     * @param algorithme Script Groovy
     * @param params     Paramètres injectés dans le script
     * @return résultat sous forme BigDecimal
     */
    @Transactional(readOnly = true)
    public String executer(String algorithme, Map<String, Object> params) {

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
            return result.toString();

        } catch (Exception e) {
            throw new RuntimeException(
                "Erreur d'exécution de l'algorithme : " + algorithme, e
            );
        }
    }
}
