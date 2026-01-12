package com.campost.dmp.security.repository;



import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campost.dmp.security.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    Page<AuditLog> findAll(Pageable pageable);

    @Query(value = "select * from audit_log a where (:q is null or :q = '' or " +
            " lower(a.username) like concat('%',:q,'%') or " +
            " lower(a.action) like concat('%',:q,'%') or " +
            " lower(a.entity) like concat('%',:q,'%') or " +
            " lower(a.entity_id) like concat('%',:q,'%') or " +
            " lower(a.outcome) like concat('%',:q,'%') or " +
            " lower(a.severity) like concat('%',:q,'%') or " +
            " lower(a.ip) like concat('%',:q,'%') or " +
            " lower(a.user_agent) like concat('%',:q,'%') or " +
            " lower(a.agence) like concat('%',:q,'%') or " +
            " lower(a.details) like concat('%',:q,'%'))",
            countQuery = "select count(*) from audit_log a where (:q is null or :q = '' or " +
            " lower(a.username) like concat('%',:q,'%') or " +
            " lower(a.action) like concat('%',:q,'%') or " +
            " lower(a.entity) like concat('%',:q,'%') or " +
            " lower(a.entity_id) like concat('%',:q,'%') or " +
            " lower(a.outcome) like concat('%',:q,'%') or " +
            " lower(a.severity) like concat('%',:q,'%') or " +
            " lower(a.ip) like concat('%',:q,'%') or " +
            " lower(a.user_agent) like concat('%',:q,'%') or " +
            " lower(a.agence) like concat('%',:q,'%') or " +
            " lower(a.details) like concat('%',:q,'%'))",
            nativeQuery = true)
    Page<AuditLog> search(@Param("q") String q, Pageable pageable);
}
