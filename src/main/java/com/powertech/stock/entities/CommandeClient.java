package com.powertech.stock.entities;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "commandes_client")
public class CommandeClient {

    public static final String STATUT_EN_ATTENTE = "EN_ATTENTE_PAIEMENT";
    public static final String STATUT_PAYEE = "PAYEE";
    public static final String STATUT_ANNULEE = "ANNULEE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 12)
    private String code;

    private String technicoCommercialNom;
    private String clientNom;
    private String clientAdresse;
    private String clientContact;
    private String interlocuteur;
    private String transporteur;

    @Column(nullable = false)
    private String statut = STATUT_EN_ATTENTE;

    private Double montantTotal = 0.0;
    private String zoneLivraisonNom;
    private Double fraisTransport = 0.0;
    private LocalDateTime dateCreation;
    private String caissierNom;
    private LocalDateTime datePaiement;

    @ManyToOne
    @JoinColumn(name = "facture_id")
    private Facture facture;

    @OneToMany(mappedBy = "commandeClient", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneCommandeClient> lignes = new ArrayList<>();

    public CommandeClient() {
        this.dateCreation = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getTechnicoCommercialNom() { return technicoCommercialNom; }
    public void setTechnicoCommercialNom(String v) { this.technicoCommercialNom = v; }
    public String getClientNom() { return clientNom; }
    public void setClientNom(String v) { this.clientNom = v; }
    public String getClientAdresse() { return clientAdresse; }
    public void setClientAdresse(String v) { this.clientAdresse = v; }
    public String getClientContact() { return clientContact; }
    public void setClientContact(String v) { this.clientContact = v; }
    public String getInterlocuteur() { return interlocuteur; }
    public void setInterlocuteur(String v) { this.interlocuteur = v; }
    public String getTransporteur() { return transporteur; }
    public void setTransporteur(String v) { this.transporteur = v; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public Double getMontantTotal() { return montantTotal; }
    public void setMontantTotal(Double v) { this.montantTotal = v; }
    public String getZoneLivraisonNom() { return zoneLivraisonNom; }
    public void setZoneLivraisonNom(String v) { this.zoneLivraisonNom = v; }
    public Double getFraisTransport() { return fraisTransport; }
    public void setFraisTransport(Double v) { this.fraisTransport = v; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime v) { this.dateCreation = v; }
    public String getCaissierNom() { return caissierNom; }
    public void setCaissierNom(String v) { this.caissierNom = v; }
    public LocalDateTime getDatePaiement() { return datePaiement; }
    public void setDatePaiement(LocalDateTime v) { this.datePaiement = v; }
    public Facture getFacture() { return facture; }
    public void setFacture(Facture facture) { this.facture = facture; }
    public List<LigneCommandeClient> getLignes() { return lignes; }
    public void setLignes(List<LigneCommandeClient> lignes) { this.lignes = lignes; }
}