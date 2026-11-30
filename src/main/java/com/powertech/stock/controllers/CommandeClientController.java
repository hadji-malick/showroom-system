package com.powertech.stock.controllers;

import com.powertech.stock.dto.CommandeClientRequest;
import com.powertech.stock.dto.EncaissementRequest;
import com.powertech.stock.entities.*;
import com.powertech.stock.repositories.*;
import com.powertech.stock.security.JwtUtil;
import com.powertech.stock.services.NotificationService;
import com.powertech.stock.util.TvaUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/commandes-client")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:3000}")
public class CommandeClientController {

    @Autowired private CommandeClientRepository commandeClientRepository;
    @Autowired private LigneCommandeClientRepository ligneCommandeClientRepository;
    @Autowired private BonRetraitRepository bonRetraitRepository;
    @Autowired private ProduitRepository produitRepository;
    @Autowired private ZoneLivraisonRepository zoneLivraisonRepository;
    @Autowired private VenteRepository venteRepository;
    @Autowired private FactureRepository factureRepository;
    @Autowired private PaiementRepository paiementRepository;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private NotificationService notificationService;

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    private String genererCodeUnique(java.util.function.Function<String, Boolean> existe) {
        String code;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) sb.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            code = sb.toString();
        } while (existe.apply(code));
        return code;
    }

    private String extraireNomUtilisateur(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return "Inconnu";
        try {
            String token = authHeader.substring(7);
            String email = jwtUtil.extractEmail(token);
            return utilisateurRepository.findByEmail(email).map(Utilisateur::getNom).orElse(email);
        } catch (Exception e) {
            return "Inconnu";
        }
    }
    @PreAuthorize("hasAnyRole('TECHNICO_COMMERCIAL','ADMIN','DIRECTEUR')")
@PostMapping("/code/{code}/annuler")
public ResponseEntity<?> annuler(
        @PathVariable String code,
        @RequestHeader(value = "Authorization", required = false) String authHeader) {
    try {
        CommandeClient commande = commandeClientRepository.findByCode(code.toUpperCase())
                .orElseThrow(() -> new RuntimeException("Aucune commande trouvée pour ce code"));

        if (!CommandeClient.STATUT_EN_ATTENTE.equals(commande.getStatut())) {
            return ResponseEntity.badRequest().body(Map.of("error",
                    "Impossible d'annuler : cette commande a déjà été " +
                    ("PAYEE".equals(commande.getStatut()) ? "payée" : "traitée")));
        }

        commande.setStatut(CommandeClient.STATUT_ANNULEE);
        commandeClientRepository.save(commande);

        return ResponseEntity.ok(Map.of("message", "Commande annulée avec succès"));
    } catch (Exception e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}

    @PreAuthorize("hasRole('TECHNICO_COMMERCIAL')")
    @PostMapping
    public ResponseEntity<?> creerCommande(
            @Valid @RequestBody CommandeClientRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (request.getLignes() == null || request.getLignes().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Ajoutez au moins un produit"));
            }

            CommandeClient commande = new CommandeClient();
            commande.setCode(genererCodeUnique(c -> commandeClientRepository.findByCode(c).isPresent()));
            commande.setTechnicoCommercialNom(extraireNomUtilisateur(authHeader));
            commande.setClientNom(request.getClientNom());
            commande.setStatut(CommandeClient.STATUT_EN_ATTENTE);
            commande = commandeClientRepository.save(commande);

            double fraisTransport = 0.0;
            String zoneNom = null;
            if (request.getZoneLivraisonId() != null) {
                ZoneLivraison zone = zoneLivraisonRepository.findById(request.getZoneLivraisonId())
                        .orElseThrow(() -> new RuntimeException("Zone de livraison introuvable"));
                fraisTransport = zone.getPrixTransport();
                zoneNom = zone.getNom();
            }

            double total = 0;
            for (CommandeClientRequest.LigneItem item : request.getLignes()) {
                Produit produit = produitRepository.findById(item.getProduitId())
                        .orElseThrow(() -> new RuntimeException("Produit non trouvé: " + item.getProduitId()));
                LigneCommandeClient ligne = new LigneCommandeClient(commande, produit, item.getQuantite(), produit.getPrixVente());
                ligneCommandeClientRepository.save(ligne);
                total += ligne.getSousTotal();
            }
            commande.setZoneLivraisonNom(zoneNom);
            commande.setClientAdresse(request.getClientAdresse());
            commande.setClientContact(request.getClientContact());
            commande.setInterlocuteur(request.getInterlocuteur());
            commande.setTransporteur(request.getTransporteur());
            commande.setFraisTransport(fraisTransport);
            commande.setMontantTotal(total + fraisTransport);
            commande = commandeClientRepository.save(commande);

            return ResponseEntity.ok(commande);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('VENDEUR','ADMIN','DIRECTEUR')")
    @GetMapping("/code/{code}")
    public ResponseEntity<?> getByCode(@PathVariable String code) {
        try {
            CommandeClient commande = commandeClientRepository.findByCode(code.toUpperCase())
                    .orElseThrow(() -> new RuntimeException("Aucune commande trouvée pour ce code"));
            List<LigneCommandeClient> lignes = ligneCommandeClientRepository.findByCommandeClientId(commande.getId());

            Map<String, Object> response = new HashMap<>();
            response.put("commande", commande);
            response.put("lignes", lignes);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @GetMapping("/technico/{nom}/date/{date}")
    public ResponseEntity<?> getByTechnicoAndDate(@PathVariable String nom, @PathVariable String date) {
        try {
            LocalDate d = LocalDate.parse(date);
            LocalDateTime debut = d.atStartOfDay();
            LocalDateTime fin = d.plusDays(1).atStartOfDay();
            List<CommandeClient> commandes = commandeClientRepository.findByTechnicoCommercialNomAndDateCreationBetween(nom, debut, fin);

            List<Map<String, Object>> result = new ArrayList<>();
            for (CommandeClient c : commandes) {
                List<LigneCommandeClient> lignes = ligneCommandeClientRepository.findByCommandeClientId(c.getId());
                Map<String, Object> m = new HashMap<>();
                m.put("commande", c);
                m.put("lignes", lignes);
                result.add(m);
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    
    @PreAuthorize("hasAnyRole('VENDEUR','ADMIN','DIRECTEUR')")
    @PostMapping("/code/{code}/encaisser")
    public ResponseEntity<?> encaisser(
            @PathVariable String code,
            @RequestBody EncaissementRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            CommandeClient commande = commandeClientRepository.findByCode(code.toUpperCase())
                    .orElseThrow(() -> new RuntimeException("Aucune commande trouvée pour ce code"));

            if (!CommandeClient.STATUT_EN_ATTENTE.equals(commande.getStatut())) {
                return ResponseEntity.badRequest().body(Map.of("error", "Cette commande a déjà été traitée (statut: " + commande.getStatut() + ")"));
            }

            List<LigneCommandeClient> lignes = ligneCommandeClientRepository.findByCommandeClientId(commande.getId());
            if (lignes.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Commande vide"));
            }

            for (LigneCommandeClient ligne : lignes) {
                if (ligne.getProduit().getQuantiteStock() < ligne.getQuantite()) {
                    return ResponseEntity.badRequest().body(Map.of("error",
                            "Stock insuffisant pour " + ligne.getProduit().getNom() +
                                    ". Stock actuel: " + ligne.getProduit().getQuantiteStock()));
                }
            }

            double montantHT = commande.getMontantTotal();
            double tva = TvaUtil.calculerTVA(montantHT);
            double montantTTC = montantHT + tva;

            if (request.getPaiements() == null || request.getPaiements().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Aucun mode de paiement fourni"));
            }
            double totalPaiements = request.getPaiements().stream().mapToDouble(EncaissementRequest.PaiementItem::getMontant).sum();
            if (Math.abs(totalPaiements - montantTTC) > 1.0) {
                return ResponseEntity.badRequest().body(Map.of("error", String.format(
                        "Le total des paiements (%.0f FCFA) ne correspond pas au montant TTC de la commande (%.0f FCFA)",
                        totalPaiements, montantTTC)));
            }

            String numeroFacture = "FACT-" + System.currentTimeMillis();
            Facture facture = new Facture(numeroFacture, montantTTC, extraireNomUtilisateur(authHeader));
            facture = factureRepository.save(facture);

            List<Map<String, Object>> details = new ArrayList<>();
            for (LigneCommandeClient ligne : lignes) {
                Produit produit = ligne.getProduit();

                Vente vente = new Vente(produit, ligne.getQuantite(), ligne.getPrixUnitaire(), extraireNomUtilisateur(authHeader));
                vente.setFacture(facture);
                venteRepository.save(vente);

                produit.setQuantiteStock(produit.getQuantiteStock() - ligne.getQuantite());
                produitRepository.save(produit);

                Map<String, Object> d = new HashMap<>();
                d.put("produit", produit.getNom());
                d.put("quantite", ligne.getQuantite());
                d.put("sousTotal", ligne.getSousTotal());
                details.add(d);
            }

            for (EncaissementRequest.PaiementItem p : request.getPaiements()) {
                if (p.getMontant() <= 0) continue;
                paiementRepository.save(new Paiement(facture, p.getMode(), p.getMontant()));
            }

            commande.setStatut(CommandeClient.STATUT_PAYEE);
            commande.setCaissierNom(extraireNomUtilisateur(authHeader));
            commande.setDatePaiement(LocalDateTime.now());
            commande.setFacture(facture);
            commande = commandeClientRepository.save(commande);

            String codeBR = genererCodeUnique(c -> bonRetraitRepository.findByCode(c).isPresent());
            BonRetrait bonRetrait = bonRetraitRepository.save(new BonRetrait(codeBR, commande));

            notificationService.envoyerNotification(
                    "💰 Nouvelle vente showroom",
                    "VENTE",
                    "Commande " + commande.getCode() + " encaissée pour " + montantTTC + " FCFA",
                    "/historique"
            );

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Paiement encaissé avec succès");
            response.put("numeroFacture", numeroFacture);
            response.put("details", details);
            response.put("totalHT", montantHT);
            response.put("tva", tva);
            response.put("total", montantTTC);
            response.put("bonRetrait", bonRetrait);
            response.put("bonsRetrait", List.of(bonRetrait));

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @GetMapping
    public List<CommandeClient> getAll() {
        return commandeClientRepository.findAll();
    }
}

