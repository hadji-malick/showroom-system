package com.powertech.stock.entities;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bons_retrait")
public class BonRetrait {

    public static final String STATUT_EMIS = "EMIS";
    public static final String STATUT_RETIRE = "RETIRE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 12)
    private String code;

    @ManyToOne
    @JoinColumn(name = "commande_client_id", nullable = false)
    private CommandeClient commandeClient;

    @Column(nullable = false)
    private String statut = STATUT_EMIS;

    private String stockeurNom;
    private LocalDateTime dateRetrait;
    private LocalDateTime dateCreation;

    public BonRetrait() { this.dateCreation = LocalDateTime.now(); }

    public BonRetrait(String code, CommandeClient commandeClient) {
        this.code = code;
        this.commandeClient = commandeClient;
        this.dateCreation = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public CommandeClient getCommandeClient() { return commandeClient; }
    public void setCommandeClient(CommandeClient v) { this.commandeClient = v; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public String getStockeurNom() { return stockeurNom; }
    public void setStockeurNom(String v) { this.stockeurNom = v; }
    public LocalDateTime getDateRetrait() { return dateRetrait; }
    public void setDateRetrait(LocalDateTime v) { this.dateRetrait = v; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime v) { this.dateCreation = v; }
}