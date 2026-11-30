package com.powertech.stock.dto;

import java.util.List;

public class EncaissementRequest {
    private List<PaiementItem> paiements;

    public static class PaiementItem {
        private String mode;
        private double montant;
        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
        public double getMontant() { return montant; }
        public void setMontant(double montant) { this.montant = montant; }
    }

    public List<PaiementItem> getPaiements() { return paiements; }
    public void setPaiements(List<PaiementItem> paiements) { this.paiements = paiements; }
}