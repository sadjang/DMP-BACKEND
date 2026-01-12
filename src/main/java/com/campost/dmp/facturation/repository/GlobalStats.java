package com.campost.dmp.facturation.repository;

import java.math.BigDecimal;

public class GlobalStats {

    private Long totalEnvois;          // count(e.id)
    private Long totalImprimes;        // sum(case when e.statut = 'IMPRIME' then 1 else 0 end)
    private Long totalEnAttente;       // sum(case when e.statut = 'EN_ATTENTE' then 1 else 0 end)
    private Long totalAutres;          // sum(case when e.statut not in ('IMPRIME','EN_ATTENTE') then 1 else 0 end)
    private BigDecimal totalTtc;       // sum(e.totalTtc)

    public GlobalStats(Long totalEnvois, Long totalImprimes, Long totalEnAttente, Long totalAutres, BigDecimal totalTtc) {
        this.totalEnvois = totalEnvois;
        this.totalImprimes = totalImprimes;
        this.totalEnAttente = totalEnAttente;
        this.totalAutres = totalAutres;
        this.totalTtc = totalTtc;
    }

    // Getters et setters

    public Long getTotalEnvois() {
        return totalEnvois;
    }

    public void setTotalEnvois(Long totalEnvois) {
        this.totalEnvois = totalEnvois;
    }

    public Long getTotalImprimes() {
        return totalImprimes;
    }

    public void setTotalImprimes(Long totalImprimes) {
        this.totalImprimes = totalImprimes;
    }

    public Long getTotalEnAttente() {
        return totalEnAttente;
    }

    public void setTotalEnAttente(Long totalEnAttente) {
        this.totalEnAttente = totalEnAttente;
    }

    public Long getTotalAutres() {
        return totalAutres;
    }

    public void setTotalAutres(Long totalAutres) {
        this.totalAutres = totalAutres;
    }

    public BigDecimal getTotalTtc() {
        return totalTtc;
    }

    public void setTotalTtc(BigDecimal totalTtc) {
        this.totalTtc = totalTtc;
    }
}
