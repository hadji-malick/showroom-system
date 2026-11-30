package com.powertech.stock.dto;

import java.util.List;

public class VentePanierRequest {
    private List<PanierItem> items;
    private String vendeur;
    private String commentaire;
    private List<PaiementItem> paiements;

    public static class PanierItem {
        private Long produitId;
        private int quantite;

        public Long getProduitId() { return produitId; }
        public void setProduitId(Long produitId) { this.produitId = produitId; }
        public int getQuantite() { return quantite; }
        public void setQuantite(int quantite) { this.quantite = quantite; }
    }

    public List<PanierItem> getItems() { return items; }
    public void setItems(List<PanierItem> items) { this.items = items; }
    public String getVendeur() { return vendeur; }
    public void setVendeur(String vendeur) { this.vendeur = vendeur; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
    public List<PaiementItem> getPaiements() { return paiements; }
    public void setPaiements(List<PaiementItem> paiements) { this.paiements = paiements; }

    public static class PaiementItem {
        private String mode;
        private double montant;

        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
        public double getMontant() { return montant; }
        public void setMontant(double montant) { this.montant = montant; }
    }
}
