package com.campost.dmp.facturation.repository;



import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campost.dmp.client.entity.Client;
import com.campost.dmp.facturation.entity.Envoi;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.campost.dmp.facturation.repository.MonthlyStats;
import com.campost.dmp.referentiel.entity.Agence;
import com.campost.dmp.referentiel.entity.TypeClient;
public interface EnvoiRepository extends JpaRepository<Envoi, Long> {
    boolean existsByNumeroEnvoi(String numeroEnvoi);
    
    // Recherche un envoi par son numéro unique
    Optional<Envoi> findByNumeroEnvoi(String numeroEnvoi);

    // Lister tous les envois d’un client
    List<Envoi> findByClient(Client client);

    // Lister tous les envois d’une agence
    List<Envoi> findByAgence(Agence agence);

    // Lister tous les envois par statut
    List<Envoi> findByStatut(String statut);

  

   /* @Query("""
    	    select e from Envoi e
    	    where (:q is null or :q = '' or
    	           lower(e.numeroEnvoi) like lower(concat('%', :q, '%')) or
    	           lower(coalesce(e.expedNom, '')) like lower(concat('%', :q, '%')) or
    	           lower(coalesce(e.destNom, '')) like lower(concat('%', :q, '%')) or
    	           lower(coalesce(e.expedTel, '')) like lower(concat('%', :q, '%')) or
    	           lower(coalesce(e.destTel, '')) like lower(concat('%', :q, '%')))

    	      and (:statut is null or e.statut = :statut)
    	      and (:agenceId is null or e.agenceId = :agenceId)
    	      and (:clientId is null or e.clientId = :clientId)

    	      and (
    	            :typeClient is null
    	            or (
    	                :typeClient = 'OCCASIONNEL' and
    	                exists (
    	                    select 1 from Client c
    	                    where c.id = e.clientId
    	                    and c.typeClient = EnumTypeClient.OCCASIONNEL
    	                )
    	            )
    	            or (
    	                :typeClient = 'CONTRAT' and
    	                exists (
    	                    select 1 from Client c
    	                    where c.id = e.clientId
    	                    and c.typeClient = EnumTypeClient.CONTRAT
    	                )
    	            )
    	        )

    	      and (:dateFrom is null or e.dateDepot >= :dateFrom)
    	      and (:dateTo is null or e.dateDepot < :dateTo)
    	      and (:montantMin is null or e.totalTtc >= :montantMin)
    	      and (:montantMax is null or e.totalTtc <= :montantMax)
    	    """)

    
    Page<Envoi> search(@Param("q") String q,
                       @Param("statut") String statut,
                       @Param("agenceId") Long agenceId,
                       @Param("clientId") Long clientId,
                       @Param("typeClient") String typeClient,
                       @Param("dateFrom") Instant dateFrom,
                       @Param("dateTo") Instant dateTo,
                       @Param("montantMin") BigDecimal montantMin,
                       @Param("montantMax") BigDecimal montantMax,
                       Pageable pageable);

    @Query(value = "SELECT DATE_FORMAT(e.date_depot, '%Y-%m') AS month, " +
            // total = tous les envois du client sur l'année courante
            "COUNT(e.id) AS total, " +
            // livres = envois imprimés (statut IMPRIME)
            "SUM(CASE WHEN e.statut = 'IMPRIME' THEN 1 ELSE 0 END) AS livres, " +
            // en_attente = EN_ATTENTE
            "SUM(CASE WHEN e.statut = 'EN_ATTENTE' THEN 1 ELSE 0 END) AS en_attente, " +
            // en_cours = tous les autres statuts (ni IMPRIME ni EN_ATTENTE)
            "SUM(CASE WHEN e.statut NOT IN ('IMPRIME','EN_ATTENTE') THEN 1 ELSE 0 END) AS en_cours " +
            "FROM envoi e " +
            "WHERE e.client_id = :clientId " +
            "AND YEAR(e.date_depot) = YEAR(CURDATE()) " +
            "GROUP BY DATE_FORMAT(e.date_depot, '%Y-%m') " +
            "ORDER BY DATE_FORMAT(e.date_depot, '%Y-%m') ASC",
            nativeQuery = true)
    List<Object[]> findMonthlyStatsByClient(@Param("clientId") Long clientId);

    @Query(value = "SELECT " +
            // total global tous statuts confondus sur l'année courante
            "COUNT(e.id) AS total, " +
            // livres = IMPRIME
            "SUM(CASE WHEN e.statut = 'IMPRIME' THEN 1 ELSE 0 END) AS livres, " +
            // en_attente = EN_ATTENTE
            "SUM(CASE WHEN e.statut = 'EN_ATTENTE' THEN 1 ELSE 0 END) AS en_attente, " +
            // en_cours = autres statuts
            "SUM(CASE WHEN e.statut NOT IN ('IMPRIME','EN_ATTENTE') THEN 1 ELSE 0 END) AS en_cours " +
            "FROM envoi e " +
            "WHERE e.client_id = :clientId " +
            "AND YEAR(e.date_depot) = YEAR(CURDATE())",
            nativeQuery = true)
    List<Object[]> findGlobalStatsByClient(@Param("clientId") Long clientId);
/*
    @Query(value = "SELECT DATE_FORMAT(e.date_depot, '%Y-%m') AS month, " +
            "COUNT(e.id) AS total, " +
            "SUM(CASE WHEN e.statut = 'IMPRIME' THEN 1 ELSE 0 END) AS imprime, " +
            "SUM(CASE WHEN e.statut = 'EN_ATTENTE' THEN 1 ELSE 0 END) AS en_attente, " +
            "SUM(CASE WHEN e.statut NOT IN ('IMPRIME','EN_ATTENTE') THEN 1 ELSE 0 END) AS en_cours, " +
            "SUM(e.total_ttc) AS montant_total " +
            "FROM envoi e " +
            "WHERE (:clientId IS NULL OR e.client_id = :clientId) " +
            "AND (:agenceId IS NULL OR e.agence_id = :agenceId) " +
            // type d'envoi dérivé : NATIONAL si numero_envoi commence par 'BA', INTERNATIONAL sinon
            "AND ( :typeEnvoi IS NULL " +
            "      OR ( :typeEnvoi = 'NATIONAL' AND e.numero_envoi LIKE 'BA%') " +
            "      OR ( :typeEnvoi = 'INTERNATIONAL' AND (e.numero_envoi IS NULL OR e.numero_envoi NOT LIKE 'BA%')) ) " +
            // Filtre optionnel sur le type de colis international via le préfixe S10 (EE, LX, RR, VA, CP, UA, ...)
            "AND ( :serviceIndicator IS NULL OR e.numero_envoi LIKE CONCAT(:serviceIndicator, '%') ) " +
            "AND (:dateFrom IS NULL OR e.date_depot >= :dateFrom) " +
            "AND (:dateTo IS NULL OR e.date_depot < :dateTo) " +
            "GROUP BY DATE_FORMAT(e.date_depot, '%Y-%m') " +
            "ORDER BY DATE_FORMAT(e.date_depot, '%Y-%m') ASC",
            nativeQuery = true)
    List<Object[]> findAdminMonthlyStats(@Param("clientId") Long clientId,
                                         @Param("agenceId") Long agenceId,
                                         @Param("typeEnvoi") String typeEnvoi,
                                         @Param("serviceIndicator") String serviceIndicator,
                                         @Param("dateFrom") java.sql.Timestamp dateFrom,
                                         @Param("dateTo") java.sql.Timestamp dateTo);
    
    
    */
    
    
    

    
    
    
    
    

 /*   @Query(value = "SELECT " +
            "COUNT(e.id) AS total, " +
            "SUM(CASE WHEN e.statut = 'IMPRIME' THEN 1 ELSE 0 END) AS imprime, " +
            "SUM(CASE WHEN e.statut = 'EN_ATTENTE' THEN 1 ELSE 0 END) AS en_attente, " +
            "SUM(CASE WHEN e.statut NOT IN ('IMPRIME','EN_ATTENTE') THEN 1 ELSE 0 END) AS en_cours, " +
            "SUM(e.total_ttc) AS montant_total " +
            "FROM envoi e " +
            "WHERE (:clientId IS NULL OR e.client_id = :clientId) " +
            "AND (:agenceId IS NULL OR e.agence_id = :agenceId) " +
            "AND ( :typeEnvoi IS NULL " +
            "      OR ( :typeEnvoi = 'NATIONAL' AND e.numero_envoi LIKE 'BA%') " +
            "      OR ( :typeEnvoi = 'INTERNATIONAL' AND (e.numero_envoi IS NULL OR e.numero_envoi NOT LIKE 'BA%')) ) " +
            // Filtre optionnel sur le type de colis international via le préfixe S10
            "AND ( :serviceIndicator IS NULL OR e.numero_envoi LIKE CONCAT(:serviceIndicator, '%') ) " +
            "AND (:dateFrom IS NULL OR e.date_depot >= :dateFrom) " +
            "AND (:dateTo IS NULL OR e.date_depot < :dateTo)",
            nativeQuery = true)
    List<Object[]> findAdminGlobalStats(@Param("clientId") Long clientId,
                                        @Param("agenceId") Long agenceId,
                                        @Param("typeEnvoi") String typeEnvoi,
                                        @Param("serviceIndicator") String serviceIndicator,
                                        @Param("dateFrom") java.sql.Timestamp dateFrom,
                                        @Param("dateTo") java.sql.Timestamp dateTo);

    @Query(value = "SELECT " +
            "a.region AS region, " +
            "a.code AS agence_code, " +
            "a.designation AS agence_nom, " +
            "c.type_client AS client_type, " +
            "c.code AS client_code, " +
            "c.raison_sociale AS client_nom, " +
            "DATE_FORMAT(e.date_depot, '%Y-%m') AS month, " +
            // nb national
            "SUM(CASE WHEN e.numero_envoi LIKE 'BA%' THEN 1 ELSE 0 END) AS nb_national, " +
            // nb international
            "SUM(CASE WHEN (e.numero_envoi IS NULL OR e.numero_envoi NOT LIKE 'BA%') THEN 1 ELSE 0 END) AS nb_international, " +
            // poids total (en kg, somme des poids des colis)
            "SUM( (SELECT COALESCE(SUM(co.poids),0) FROM colis co WHERE co.envoi_id = e.id) ) AS poids_total, " +
            // montant TTC total
            "SUM(e.total_ttc) AS total_ttc " +
            "FROM envoi e " +
            "LEFT JOIN agence a ON a.id = e.agence_id " +
            "LEFT JOIN client c ON c.id = e.client_id " +
            "WHERE e.date_depot >= :dateFrom AND e.date_depot < :dateTo " +
            "AND (:typeClient IS NULL OR c.type_client = :typeClient) " +
            "GROUP BY a.region, a.code, a.designation, c.type_client, c.code, c.raison_sociale, DATE_FORMAT(e.date_depot, '%Y-%m') " +
            "ORDER BY a.region, a.code, c.type_client, c.code",
            nativeQuery = true)
    List<Object[]> findFacturationStatsAgence(@Param("dateFrom") java.sql.Timestamp dateFrom,
                                              @Param("dateTo") java.sql.Timestamp dateTo,
                                              @Param("typeClient") String typeClient);*/
    
    
    
    /*--------------------------------------------------------------------------------*/
    
  /*  @Query("""
    		select e from Envoi e
    		where (:q is null or :q = '' or
    		       lower(e.numeroEnvoi) like lower(concat('%', :q, '%')) or
    		       lower(coalesce(e.expedNom, '')) like lower(concat('%', :q, '%')) or
    		       lower(coalesce(e.destNom, '')) like lower(concat('%', :q, '%')) or
    		       lower(coalesce(e.expedTel, '')) like lower(concat('%', :q, '%')) or
    		       lower(coalesce(e.destTel, '')) like lower(concat('%', :q, '%')))
    		  and (:statut is null or e.statut = :statut)
    		  and (:agenceId is null or e.agence.id = :agenceId)
    		  and (:clientId is null or e.client.id = :clientId)
    		  and (:typeClientEnum is null or e.client.typeClient = :typeClientEnum)
    		  and (:dateFrom is null or e.dateDepot >= :dateFrom)
    		  and (:dateTo is null or e.dateDepot < :dateTo)
    		  and (:montantMin is null or e.totalTtc >= :montantMin)
    		  and (:montantMax is null or e.totalTtc <= :montantMax)
    		""")
    		Page<Envoi> search(
    		    @Param("q") String q,
    		    @Param("statut") String statut,
    		    @Param("agenceId") Long agenceId,
    		    @Param("clientId") Long clientId,
    		    @Param("typeClientEnum") String typeClientEnum,
    		    @Param("dateFrom") Instant dateFrom,
    		    @Param("dateTo") Instant dateTo,
    		    @Param("montantMin") BigDecimal montantMin,
    		    @Param("montantMax") BigDecimal montantMax,
    		    Pageable pageable
    		);

    //----------------------------------------------------------------------------------------------

    @Query("""
    	    SELECT 
    	        e.agence.region AS region,
    	        e.agence.code AS agenceCode,
    	        e.agence.designation AS agenceNom,
    	        e.client.typeClient AS clientType,
    	        e.client.code AS clientCode,
    	        e.client.raisonSociale AS clientNom,
    	        FUNCTION('DATE_FORMAT', e.dateDepot, '%Y-%m') AS month,
    	        SUM(CASE WHEN e.numeroEnvoi LIKE 'BA%' THEN 1 ELSE 0 END) AS nbNational,
    	        SUM(CASE WHEN e.numeroEnvoi IS NULL OR e.numeroEnvoi NOT LIKE 'BA%' THEN 1 ELSE 0 END) AS nbInternational,
    	        SUM(
    	            (SELECT COALESCE(SUM(c.poids), 0) 
    	             FROM Colis c 
    	             WHERE c.envoi = e)
    	        ) AS poidsTotal,
    	        SUM(e.totalTtc) AS totalTtc
    	    FROM Envoi e
    	    WHERE e.dateDepot >= :dateFrom 
    	      AND e.dateDepot < :dateTo
    	      AND (:typeClient IS NULL OR e.client.typeClient = :typeClient)
    	    GROUP BY e.agence.region, e.agence.code, e.agence.designation, 
    	             e.client.typeClient, e.client.code, e.client.raisonSociale,
    	             FUNCTION('DATE_FORMAT', e.dateDepot, '%Y-%m')
    	    ORDER BY e.agence.region, e.agence.code, e.client.typeClient, e.client.code
    	""")
    	List<Object[]> findFacturationStatsAgence(
    	        @Param("dateFrom") Instant dateFrom,
    	        @Param("dateTo") Instant dateTo,
    	        @Param("typeClient") String typeClient
    	);

    
    
    	
    	
    	
    	
    	
    	@Query("""
    		    SELECT 
    		        FUNCTION('DATE_FORMAT', e.dateDepot, '%Y-%m') AS month,
    		        COUNT(e.id) AS total,
    		        SUM(CASE WHEN e.statut = 'IMPRIME' THEN 1 ELSE 0 END) AS livres,
    		        SUM(CASE WHEN e.statut = 'EN_ATTENTE' THEN 1 ELSE 0 END) AS en_attente,
    		        SUM(CASE WHEN e.statut NOT IN ('IMPRIME','EN_ATTENTE') THEN 1 ELSE 0 END) AS en_cours
    		    FROM Envoi e
    		    WHERE e.client.id = :clientId
    		      AND FUNCTION('YEAR', e.dateDepot) = FUNCTION('YEAR', CURRENT_DATE)
    		    GROUP BY FUNCTION('DATE_FORMAT', e.dateDepot, '%Y-%m')
    		    ORDER BY FUNCTION('DATE_FORMAT', e.dateDepot, '%Y-%m') ASC
    		""")
    		List<Object[]> findMonthlyStatsByClient(@Param("clientId") Long clientId);

    	
    		@Query("""
    			    SELECT 
    			        COUNT(e.id) AS total,
    			        SUM(CASE WHEN e.statut = 'IMPRIME' THEN 1 ELSE 0 END) AS livres,
    			        SUM(CASE WHEN e.statut = 'EN_ATTENTE' THEN 1 ELSE 0 END) AS en_attente,
    			        SUM(CASE WHEN e.statut NOT IN ('IMPRIME','EN_ATTENTE') THEN 1 ELSE 0 END) AS en_cours
    			    FROM Envoi e
    			    WHERE e.client.id = :clientId
    			      AND FUNCTION('YEAR', e.dateDepot) = FUNCTION('YEAR', CURRENT_DATE)
    			""")
    			List<Object[]> findGlobalStatsByClient(@Param("clientId") Long clientId);

    	
    	
    			
    			*/
    	

    	
    	
    	
    	
    	/*fait */

    /*			@Query("""
    				    select
    					        extract(year from e.dateDepot),
    					        extract(month from e.dateDepot),
    					        count(e.id),
    					        sum(case when e.statut = 'IMPRIME' then 1 else 0 end),
    					        sum(case when e.statut = 'EN_ATTENTE' then 1 else 0 end),
    					        sum(case when e.statut not in ('IMPRIME','EN_ATTENTE') then 1 else 0 end),
    					        sum(e.totalTtc)
    					    from Envoi e
    					    where
    					        (:clientId is null or e.client.id = :clientId)
    					    and (:userId is null or e.utilisateur.id = :userId)
    					    and (:agenceId is null or e.agence.id = :agenceId)
    					    and (
    					            :typeEnvoi is null
    					            or (:typeEnvoi = 'NATIONAL' and e.numeroEnvoi like 'BA%')
    					            or (:typeEnvoi = 'INTERNATIONAL'
    					                and (e.numeroEnvoi is null or e.numeroEnvoi not like 'BA%'))
    					        )
    					    and (
    					            :serviceIndicatorPattern is null
    					            or e.numeroEnvoi like :serviceIndicatorPattern
    					        )
    					    and e.dateDepot >= :dateFrom
    					    and e.dateDepot < :dateTo
    					    group by extract(year from e.dateDepot), extract(month from e.dateDepot)
    					    order by extract(year from e.dateDepot), extract(month from e.dateDepot)
    					""")
    					List<MonthlyStats> findAdminMonthlyStats( 
    					        @Param("userId") Long userId,
    					        @Param("clientId") Long clientId,
    					        @Param("agenceId") Long agenceId,
    					        @Param("typeEnvoi") String typeEnvoi,
    					        @Param("serviceIndicatorPattern") String serviceIndicatorPattern,
    					        @Param("dateFrom") Instant dateFrom,
    					        @Param("dateTo") Instant dateTo
    					);

*/
    				
    		//fait
    			
    				
    /*				@Query("""
   					    select
    					        count(e.id),
    					        sum(case when e.statut = 'IMPRIME' then 1 else 0 end),
    					        sum(case when e.statut = 'EN_ATTENTE' then 1 else 0 end),
    					        sum(case when e.statut not in ('IMPRIME','EN_ATTENTE') then 1 else 0 end),
    					        sum(e.totalTtc)
    					    from Envoi e
    					    where
    					        (:clientId is null or e.client.id = :clientId)
    					    and (:userId is null or e.utilisateur.id = :userId)
    					    and (:agenceId is null or e.agence.id = :agenceId)
    					    and (:typeEnvoi is null
    					         or (:typeEnvoi = 'NATIONAL' and e.numeroEnvoi like :nationalPattern)
    					         or (:typeEnvoi = 'INTERNATIONAL' and (e.numeroEnvoi is null or e.numeroEnvoi not like :nationalPattern))
    					    )
    					    and e.dateDepot >= :dateFrom
    					    and e.dateDepot < :dateTo
    					""")
    					List<GlobalStats> findAdminGlobalStats(
    					        @Param("userId") Long userId,
    					        @Param("clientId") Long clientId,
    					        @Param("agenceId") Long agenceId,
    					        @Param("typeEnvoi") String typeEnvoi,
    					        @Param("nationalPattern") String nationalPattern,
    					        @Param("dateFrom") Instant dateFrom,
    					        @Param("dateTo") Instant dateTo
    					);

*/
    				
    				//fait
    				
    		/*		@Query("""
    					    select
    					        count(e.id),
    					        sum(case when e.statut = 'IMPRIME' then 1 else 0 end),
    					        sum(case when e.statut = 'EN_ATTENTE' then 1 else 0 end),
    					        sum(case when e.statut not in ('IMPRIME','EN_ATTENTE') then 1 else 0 end),
    					        sum(e.totalTtc)
    					    from Envoi e
    					    where
    					        (:clientId is null or e.client.id = :clientId)
    					    and FUNCTION('YEAR', e.dateDepot) = FUNCTION('YEAR', CURRENT_DATE)
    					""")
    					List<GlobalStats> findGlobalStatsByClient(
    					        @Param("clientId") Long clientId
    					);

    				
    				*/
    				
    				
    				 /*---------------------------------------------------------------------------------------*/ 	 				
    		    				
    				
    	/*			@Query("""
    					    select e from Envoi e
    					    join e.client c
    					    join e.agence a
    					    where
    					        (
    					            :q is null or :q = '' or
    					            lower(e.numeroEnvoi) like lower(concat('%', :q, '%')) or
    					            lower(coalesce(e.expedNom, '')) like lower(concat('%', :q, '%')) or
    					            lower(coalesce(e.destNom, '')) like lower(concat('%', :q, '%')) or
    					            lower(coalesce(e.expedTel, '')) like lower(concat('%', :q, '%')) or
    					            lower(coalesce(e.destTel, '')) like lower(concat('%', :q, '%'))
    					        )
    					        and (:statut is null or e.statut = :statut)
    					        and (:agenceId is null or a.id = :agenceId)
    					        and (:userId is null or c.id = :userId)
    					        and (:clientId is null or c.id = :clientId)
    					        and (:typeClient is null or c.typeClient = :typeClient)
    					        and (:dateFrom is null or e.dateDepot >= :dateFrom)
    					        and (:dateTo is null or e.dateDepot < :dateTo)
    					        and (:montantMin is null or e.totalTtc >= :montantMin)
    					        and (:montantMax is null or e.totalTtc <= :montantMax)
    					""")
    					Page<Envoi> search(
    					        @Param("q") String q,
    					        @Param("statut") String statut,
    					        @Param("agenceId") Long agenceId,
    					        @Param("userId") Long userId,
    					        @Param("clientId") Long clientId,
    					        @Param("typeClient") String typeClient, // 🔥 STRING
    					        @Param("dateFrom") Instant dateFrom,
    					        @Param("dateTo") Instant dateTo,
    					        @Param("montantMin") BigDecimal montantMin,
    					        @Param("montantMax") BigDecimal montantMax,
    					        Pageable pageable
    					);

    				*/
    				
    				
}
