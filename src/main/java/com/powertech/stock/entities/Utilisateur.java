package com.powertech.stock.entities;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "utilisateurs")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 191)
    private String email;

    @Column(nullable = false)
    private String motDePasse;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String role;

    private boolean actif = true;

    private LocalDateTime dateCreation;

    public Utilisateur() {
        this.dateCreation = LocalDateTime.now();
    }

    // Getters
    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getMotDePasse() { return motDePasse; }
    public String getNom() { return nom; }
    public String getRole() { return role; }
    public boolean isActif() { return actif; }
    public LocalDateTime getDateCreation() { return dateCreation; }

    // Setters
    public void setId(Long id) { this.id = id; }
    public void setEmail(String email) { this.email = email; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
    public void setNom(String nom) { this.nom = nom; }
    public void setRole(String role) { this.role = role; }
    public void setActif(boolean actif) { this.actif = actif; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
}
