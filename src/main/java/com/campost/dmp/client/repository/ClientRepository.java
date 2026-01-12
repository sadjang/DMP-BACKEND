package com.campost.dmp.client.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campost.dmp.client.entity.Client;

import java.util.List;
import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Long> {
    Optional<Client> findByCode(String code);
    boolean existsByCode(String code);
/*
    @Query("select c from Client c where (:q is null or :q = '' or " +
            " lower(coalesce(c.raisonSociale,'')) like concat('%',:q,'%') or " +
            " lower(coalesce(c.code,'')) like concat('%',:q,'%') or " +
            " lower(coalesce(c.nif,'')) like concat('%',:q,'%') or " +
            " lower(coalesce(c.email,'')) like concat('%',:q,'%') or " +
            " lower(coalesce(c.tel,'')) like concat('%',:q,'%') or " +
            " lower(coalesce(c.adresse,'')) like concat('%',:q,'%') or " +
            " lower(coalesce(c.ville,'')) like concat('%',:q,'%') or " +
            " lower(coalesce(c.pays,'')) like concat('%',:q,'%') )")
    java.util.List<Client> search(@Param("q") String q);
    */
    
  
  
        @Query("""
            SELECT c
            FROM Client c
            LEFT JOIN c.ville v
            LEFT JOIN c.pays p
            WHERE
                (:q IS NULL OR :q = '')
                OR LOWER(c.raisonSociale) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(c.code)          LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(c.nif)           LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(c.email)         LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(c.tel)           LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(c.adresse)       LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(v.name)          LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(p.nom)           LIKE LOWER(CONCAT('%', :q, '%'))
            """)
        List<Client> search(@Param("q") String q);
    


}
