package com.powertech.stock.entities;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "zones_livraison")
public class ZoneLivraison {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nom;

    @Column(nullable = false)
    private Double prixTransport;

    private boolean actif = true;
    private LocalDateTime dateCreation;

    public ZoneLivraison() {
        this.dateCreation = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public Double getPrixTransport() { return prixTransport; }
    public void setPrixTransport(Double v) { this.prixTransport = v; }
    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime v) { this.dateCreation = v; }
}
