package com.powertech.stock.dto;

public class ClotureCaisseRequest {
    private Double montantReel;
    private String commentaire;

    public Double getMontantReel() { return montantReel; }
    public void setMontantReel(Double montantReel) { this.montantReel = montantReel; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
}