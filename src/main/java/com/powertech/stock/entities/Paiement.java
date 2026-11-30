package com.powertech.stock.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "paiements")
public class Paiement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "facture_id", nullable = false)
    @JsonIgnore
    private Facture facture;

    @Column(nullable = false)
    private String mode;

    @Column(nullable = false)
    private double montant;

    private LocalDateTime dateCreation;

    public Paiement() {
        this.dateCreation = LocalDateTime.now();
    }

    public Paiement(Facture facture, String mode, double montant) {
        this.facture = facture;
        this.mode = mode;
        this.montant = montant;
        this.dateCreation = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @JsonIgnore
    public Facture getFacture() { return facture; }
    public void setFacture(Facture facture) { this.facture = facture; }

    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }

    public double getMontant() { return montant; }
    public void setMontant(double montant) { this.montant = montant; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
}
