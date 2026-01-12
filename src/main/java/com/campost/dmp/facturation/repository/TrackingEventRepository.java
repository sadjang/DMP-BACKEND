package com.campost.dmp.facturation.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.facturation.entity.TrackingEvent;

import java.util.List;

public interface TrackingEventRepository extends JpaRepository<TrackingEvent, Long> {
    List<TrackingEvent> findByEnvoiIdOrderByDateEventAsc(Long envoiId);
}
