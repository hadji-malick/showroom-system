package com.powertech.stock.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "ventes")
public class Vente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "produit_id", nullable = false)
    private Produit produit;

    @ManyToOne
    @JoinColumn(name = "facture_id")
    private Facture facture;

    @JsonIgnore
    public Facture getFacture() { return facture; }
    public void setFacture(Facture facture) { this.facture = facture; }

    public Long getFactureId() {
        return facture != null ? facture.getId() : null;
    }

    @JsonIgnore
    public List<Paiement> getPaiements() {
        return facture != null ? facture.getPaiements() : List.of();
    }

    private int quantite;

    private double prixUnitaire;

    private double montantTotal;

    private String vendeur;

    private LocalDateTime dateVente;

    // Constructeur par défaut
    public Vente() {
        this.dateVente = LocalDateTime.now();
    }

    // Constructeur avec paramètres
    public Vente(Produit produit, int quantite, double prixUnitaire, String vendeur) {
        this.produit = produit;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
        this.montantTotal = quantite * prixUnitaire;
        this.vendeur = vendeur;
        this.dateVente = LocalDateTime.now();
    }

    // Getters et Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Produit getProduit() { return produit; }
    public void setProduit(Produit produit) { this.produit = produit; }

    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }

    public double getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(double prixUnitaire) { this.prixUnitaire = prixUnitaire; }

    public double getMontantTotal() { return montantTotal; }
    public void setMontantTotal(double montantTotal) { this.montantTotal = montantTotal; }

    public String getVendeur() { return vendeur; }
    public void setVendeur(String vendeur) { this.vendeur = vendeur; }

    public LocalDateTime getDateVente() { return dateVente; }
    public void setDateVente(LocalDateTime dateVente) { this.dateVente = dateVente; }

}
