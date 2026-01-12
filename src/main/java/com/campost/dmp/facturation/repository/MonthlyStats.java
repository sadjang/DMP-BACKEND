package com.campost.dmp.facturation.repository;

import java.math.BigDecimal;

public class MonthlyStats {

    private Integer year;
    private Integer month;
    private Long total;
    private Long imprime;
    private Long enAttente;
    private Long enCours;
    private Double montantTotal;

    public MonthlyStats(Number year, Number month, Number total, Number imprime, Number enAttente, Number enCours, Number montantTotal) {
        this.year = year != null ? year.intValue() : null;
        this.month = month != null ? month.intValue() : null;
        this.total = total != null ? total.longValue() : null;
        this.imprime = imprime != null ? imprime.longValue() : null;
        this.enAttente = enAttente != null ? enAttente.longValue() : null;
        this.enCours = enCours != null ? enCours.longValue() : null;
        this.montantTotal = montantTotal != null ? montantTotal.doubleValue() : null;
    }

    // getters
    public Integer getYear() { return year; }
    public Integer getMonth() { return month; }
    public Long getTotal() { return total; }
    public Long getImprime() { return imprime; }
    public Long getEnAttente() { return enAttente; }
    public Long getEnCours() { return enCours; }
    public Double getMontantTotal() { return montantTotal; }
}
