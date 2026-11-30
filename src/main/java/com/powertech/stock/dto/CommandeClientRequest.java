package com.powertech.stock.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class CommandeClientRequest {
    private String clientNom;
    private Long zoneLivraisonId;
    private String clientAdresse;
    private String clientContact;
    private String interlocuteur;
    private String transporteur;

    @NotEmpty(message = "Ajoutez au moins un produit")
    @Valid
    private List<LigneItem> lignes;

    public static class LigneItem {
        private Long produitId;
        private int quantite;
        public Long getProduitId() { return produitId; }
        public void setProduitId(Long produitId) { this.produitId = produitId; }
        public int getQuantite() { return quantite; }
        public void setQuantite(int quantite) { this.quantite = quantite; }
    }

    public String getClientNom() { return clientNom; }
    public void setClientNom(String clientNom) { this.clientNom = clientNom; }
    public Long getZoneLivraisonId() { return zoneLivraisonId; }
    public void setZoneLivraisonId(Long v) { this.zoneLivraisonId = v; }
    public String getClientAdresse() { return clientAdresse; }
    public void setClientAdresse(String v) { this.clientAdresse = v; }
    public String getClientContact() { return clientContact; }
    public void setClientContact(String v) { this.clientContact = v; }
    public String getInterlocuteur() { return interlocuteur; }
    public void setInterlocuteur(String v) { this.interlocuteur = v; }
    public String getTransporteur() { return transporteur; }
    public void setTransporteur(String v) { this.transporteur = v; }
    public List<LigneItem> getLignes() { return lignes; }
    public void setLignes(List<LigneItem> lignes) { this.lignes = lignes; }
}