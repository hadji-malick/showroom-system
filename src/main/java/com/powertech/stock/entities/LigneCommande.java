package com.powertech.stock.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "lignes_commandes")
public class LigneCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "commande_id", nullable = false)
    private CommandeFournisseur commande;

    @ManyToOne
    @JoinColumn(name = "produit_id", nullable = false)
    private Produit produit;

    private Integer quantite;

    private Double prixUnitaire;

    private Double sousTotal;

    // ===== NOUVEAU CHAMP MARQUE =====
    private String marque;

    public LigneCommande() {}

    public LigneCommande(CommandeFournisseur commande, Produit produit, Integer quantite, Double prixUnitaire) {
        this.commande = commande;
        this.produit = produit;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
        this.sousTotal = quantite * prixUnitaire;
    }

    // Getters et Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CommandeFournisseur getCommande() { return commande; }
    public void setCommande(CommandeFournisseur commande) { this.commande = commande; }

    public Produit getProduit() { return produit; }
    public void setProduit(Produit produit) { this.produit = produit; }

    public Integer getQuantite() { return quantite; }
    public void setQuantite(Integer quantite) { this.quantite = quantite; }

    public Double getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(Double prixUnitaire) { this.prixUnitaire = prixUnitaire; }

    public Double getSousTotal() { return sousTotal; }
    public void setSousTotal(Double sousTotal) { this.sousTotal = sousTotal; }

    // ===== GETTER ET SETTER POUR MARQUE =====
    public String getMarque() { return marque; }
    public void setMarque(String marque) { this.marque = marque; }
}