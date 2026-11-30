package com.powertech.stock.entities;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "commandes_fournisseurs")
public class CommandeFournisseur {

    public static final String STATUT_EN_ATTENTE = "EN_ATTENTE";
    public static final String STATUT_CONFIRMEE = "CONFIRMEE";
    public static final String STATUT_MODIFICATION_ENVOYEE = "MODIFICATION_ENVOYEE";
    public static final String STATUT_MODIFICATION_APPROUVEE = "MODIFICATION_APPROUVEE";
    public static final String STATUT_MODIFICATION_REFUSEE = "MODIFICATION_REFUSEE";
    public static final String STATUT_EXPEDIEE = "EXPEDIEE";
    public static final String STATUT_LIVREE = "LIVREE";
    // Ajoute ces constantes
    public static final String STATUT_DEMANDE_CREEE = "DEMANDE_CREEE";
    public static final String STATUT_DEVIS_ENVOYE = "DEVIS_ENVOYE";
    public static final String STATUT_DEVIS_VALIDE = "DEVIS_VALIDE";
    public static final String STATUT_DEVIS_REFUSE = "DEVIS_REFUSE";
    public static final String STATUT_COMMANDE_CONFIRMEE = "COMMANDE_CONFIRMEE";


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 191)
    private String numero;

    @ManyToOne
    @JoinColumn(name = "fournisseur_id", nullable = false)
    private Fournisseur fournisseur;

    private LocalDateTime dateCommande;

    private LocalDateTime dateLivraisonPrevue;

    private String statut;

    private Double montantTotal;

    private String commentaire;

    private String tokenConfirmation;
    private boolean confirmee = false;

    @Column(columnDefinition = "TEXT")
    private String quantitesProposees;

    @Column(columnDefinition = "TEXT")
    private String prixProposes;

    @Column(columnDefinition = "TEXT")
    private String commentaireModification;

    @Column(nullable = false)
    private LocalDateTime dateCreation;
    // Nouveaux champs pour le devis
    private Double fraisTransport;
    private Integer delaiLivraisonPropose;
    private LocalDateTime dateValidite;
    private String conditionsPaiement;
    private String incoterm;
    private LocalDateTime dateExpeditionProposee;
    private LocalDateTime dateExpeditionReelle;
    private String emailStockManager;

    public String getEmailStockManager() { return emailStockManager; }
    public void setEmailStockManager(String emailStockManager) { this.emailStockManager = emailStockManager; }



    // Getters et Setters
    public LocalDateTime getDateExpeditionProposee() { return dateExpeditionProposee; }
    public void setDateExpeditionProposee(LocalDateTime dateExpeditionProposee) { this.dateExpeditionProposee = dateExpeditionProposee; }

    public LocalDateTime getDateExpeditionReelle() { return dateExpeditionReelle; }
    public void setDateExpeditionReelle(LocalDateTime dateExpeditionReelle) { this.dateExpeditionReelle = dateExpeditionReelle; }

    // Getters et Setters pour les nouveaux champs
    public Double getFraisTransport() { return fraisTransport; }
    public void setFraisTransport(Double fraisTransport) { this.fraisTransport = fraisTransport; }

    public Integer getDelaiLivraisonPropose() { return delaiLivraisonPropose; }
    public void setDelaiLivraisonPropose(Integer delaiLivraisonPropose) { this.delaiLivraisonPropose = delaiLivraisonPropose; }
    public LocalDateTime getDateValidite() { return dateValidite; }
    public void setDateValidite(LocalDateTime dateValidite) { this.dateValidite = dateValidite; }

    public String getConditionsPaiement() { return conditionsPaiement; }
    public void setConditionsPaiement(String conditionsPaiement) { this.conditionsPaiement = conditionsPaiement; }

    public String getIncoterm() { return incoterm; }
    public void setIncoterm(String incoterm) { this.incoterm = incoterm; }

    public CommandeFournisseur() {
        this.dateCreation = LocalDateTime.now();
        this.dateCommande = LocalDateTime.now();
        this.statut = STATUT_EN_ATTENTE;
    }

    // Getters et Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public Fournisseur getFournisseur() { return fournisseur; }
    public void setFournisseur(Fournisseur fournisseur) { this.fournisseur = fournisseur; }

    public LocalDateTime getDateCommande() { return dateCommande; }
    public void setDateCommande(LocalDateTime dateCommande) { this.dateCommande = dateCommande; }

    public LocalDateTime getDateLivraisonPrevue() { return dateLivraisonPrevue; }
    public void setDateLivraisonPrevue(LocalDateTime dateLivraisonPrevue) { this.dateLivraisonPrevue = dateLivraisonPrevue; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public Double getMontantTotal() { return montantTotal; }
    public void setMontantTotal(Double montantTotal) { this.montantTotal = montantTotal; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public String getTokenConfirmation() { return tokenConfirmation; }
    public void setTokenConfirmation(String tokenConfirmation) { this.tokenConfirmation = tokenConfirmation; }

    public boolean isConfirmee() { return confirmee; }
    public void setConfirmee(boolean confirmee) { this.confirmee = confirmee; }

    public String getQuantitesProposees() { return quantitesProposees; }
    public void setQuantitesProposees(String quantitesProposees) { this.quantitesProposees = quantitesProposees; }

    public String getPrixProposes() { return prixProposes; }
    public void setPrixProposes(String prixProposes) { this.prixProposes = prixProposes; }

    public String getCommentaireModification() { return commentaireModification; }
    public void setCommentaireModification(String commentaireModification) { this.commentaireModification = commentaireModification; }
}
