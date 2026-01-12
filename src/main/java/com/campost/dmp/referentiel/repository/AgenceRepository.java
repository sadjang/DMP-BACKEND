package com.campost.dmp.referentiel.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campost.dmp.referentiel.entity.Agence;
import com.campost.dmp.referentiel.entity.Region;

import java.util.Optional;
import java.util.List;

public interface AgenceRepository extends JpaRepository<Agence, Long> {
    Optional<Agence> findByCode(String code);
    boolean existsByCode(String code);
    List<Agence> findByActive(Boolean active);
    List<Agence> findByRegion(Region region);
    Optional<Agence> findById(Long id);
    @Query("select a from Agence a where (:active is null or a.active = :active) and (lower(a.code) like lower(concat('%', :q, '%')) or lower(a.designation) like lower(concat('%', :q, '%'))) ")
    List<Agence> search(@Param("q") String q, @Param("active") Boolean active);
    
    
    @Query("""
    	    select a
    	    from Agence a
    	    join fetch a.arrondissement
    	    where a.id = :id
    	""")
    	Optional<Agence> findByIdWithArrondissement(@Param("id") Long id);

}
