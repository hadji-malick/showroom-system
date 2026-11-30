package com.powertech.stock.entities;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "rapports_activite")
public class RapportActivite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String role; // TECHNICO_COMMERCIAL ou STOCKEUR

    @Column(nullable = false)
    private String utilisateurNom;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private int compteur;

    private String commentaire;
    private LocalDateTime dateCreation;

    public RapportActivite() { this.dateCreation = LocalDateTime.now(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getUtilisateurNom() { return utilisateurNom; }
    public void setUtilisateurNom(String v) { this.utilisateurNom = v; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public int getCompteur() { return compteur; }
    public void setCompteur(int compteur) { this.compteur = compteur; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String v) { this.commentaire = v; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime v) { this.dateCreation = v; }
}