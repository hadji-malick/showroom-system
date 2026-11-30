package com.powertech.stock.entities;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "clotures_caisse")
public class ClotureCaisse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    private Double montantTheorique;

    private Double montantReel;

    private Double ecart;

    private String typeEcart; // "MANQUANT", "EXCEDENT", "OK"

    private String commentaire;

    private String caissier;

    private LocalDateTime dateCloture;

    private boolean valide = true;

    public ClotureCaisse() {
        this.dateCloture = LocalDateTime.now();
        this.date = LocalDate.now();
    }

    // Getters et Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public Double getMontantTheorique() { return montantTheorique; }
    public void setMontantTheorique(Double montantTheorique) { this.montantTheorique = montantTheorique; }

    public Double getMontantReel() { return montantReel; }
    public void setMontantReel(Double montantReel) { this.montantReel = montantReel; }

    public Double getEcart() { return ecart; }
    public void setEcart(Double ecart) { this.ecart = ecart; }

    public String getTypeEcart() { return typeEcart; }
    public void setTypeEcart(String typeEcart) { this.typeEcart = typeEcart; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }

    public String getCaissier() { return caissier; }
    public void setCaissier(String caissier) { this.caissier = caissier; }

    public LocalDateTime getDateCloture() { return dateCloture; }
    public void setDateCloture(LocalDateTime dateCloture) { this.dateCloture = dateCloture; }

    public boolean isValide() { return valide; }
    public void setValide(boolean valide) { this.valide = valide; }
}