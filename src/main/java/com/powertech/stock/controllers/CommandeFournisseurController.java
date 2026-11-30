package com.powertech.stock.controllers;

import com.powertech.stock.entities.CommandeFournisseur;
import com.powertech.stock.entities.Fournisseur;
import com.powertech.stock.entities.LigneCommande;
import com.powertech.stock.entities.Produit;
import com.powertech.stock.repositories.FournisseurRepository;
import com.powertech.stock.repositories.LigneCommandeRepository;
import com.powertech.stock.repositories.ProduitRepository;
import com.powertech.stock.security.JwtUtil;
import com.powertech.stock.services.EmailService;
import com.powertech.stock.services.NotificationService;
import com.powertech.stock.services.StockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/commandes")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:3000}")
public class CommandeFournisseurController {

    @Autowired
    private StockService stockService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private FournisseurRepository fournisseurRepository;

    @Autowired
    private ProduitRepository produitRepository;

    @Autowired
    private LigneCommandeRepository ligneCommandeRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private NotificationService notificationService;

    @Value("${app.frontend-url:${app.base-url:http://localhost:3000}}")
    private String frontendUrl;

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping
    public List<CommandeFournisseur> getAllCommandes() {
        return stockService.getAllCommandes();
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping
    public ResponseEntity<?> createCommande(
            @RequestBody Map<String, Object> payload,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            System.out.println("=== CREATION COMMANDE FOURNISSEUR ===");
            System.out.println("Payload recu: " + payload);
            String emailStockManager = null;
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                try {
                    emailStockManager = jwtUtil.extractEmail(token);
                } catch (Exception e) {
                    System.err.println("Token JWT invalide pour recuperer l'email stock manager: " + e.getMessage());
                }
            }

            // Extraire les données
            Object fournisseurIdObj = payload.get("fournisseurId");
            if (fournisseurIdObj == null) {
                throw new RuntimeException("fournisseurId est obligatoire");
            }
            Long fournisseurId = Long.parseLong(fournisseurIdObj.toString());

            String numero = payload.get("numero") != null ? payload.get("numero").toString().trim() : "";
            if (numero.isEmpty()) {
                numero = "CMD-" + System.currentTimeMillis();
            }
            String commentaire = (String) payload.getOrDefault("commentaire", "");

            // Créer la commande
            CommandeFournisseur commande = new CommandeFournisseur();
            commande.setNumero(numero);
            commande.setCommentaire(commentaire);
            commande.setStatut("DEMANDE_CREEE");
            commande.setEmailStockManager(emailStockManager);

            // Récupérer le fournisseur
            Fournisseur fournisseur = fournisseurRepository.findById(fournisseurId)
                    .orElseThrow(() -> new RuntimeException("Fournisseur non trouvé"));
            commande.setFournisseur(fournisseur);

            // Extraire les lignes
            Object lignesObj = payload.get("lignes");
            if (!(lignesObj instanceof List<?> rawLignes) || rawLignes.isEmpty()) {
                throw new RuntimeException("Au moins une ligne de commande est obligatoire");
            }
            List<Map<String, Object>> lignesData = (List<Map<String, Object>>) lignesObj;
            List<LigneCommande> lignes = new ArrayList<>();

            for (Map<String, Object> ligneData : lignesData) {
                Object produitIdObj = ligneData.get("produitId") != null ? ligneData.get("produitId") : ligneData.get("id");
                if (produitIdObj == null) {
                    throw new RuntimeException("Chaque ligne doit contenir un produitId");
                }
                Long produitId = Long.parseLong(produitIdObj.toString());

                Object quantiteObj = ligneData.get("quantite");
                int quantite = quantiteObj != null ? Integer.parseInt(quantiteObj.toString()) : 1;
                String marque = (String) ligneData.getOrDefault("marque", "");

                Produit produit = produitRepository.findById(produitId)
                        .orElseThrow(() -> new RuntimeException("Produit non trouvé"));

                double prixUnitaire = 0.0;
                if (ligneData.get("prixUnitaire") != null) {
                    prixUnitaire = Double.parseDouble(ligneData.get("prixUnitaire").toString());
                } else if (produit.getPrixVente() != null) {
                    prixUnitaire = produit.getPrixVente();
                }

                LigneCommande ligne = new LigneCommande(commande, produit, quantite, prixUnitaire);
                ligne.setMarque(marque);
                lignes.add(ligne);
            }

            // Sauvegarder la commande
            CommandeFournisseur saved = stockService.createCommande(commande, lignes);

            // ===== ENVOI AUTOMATIQUE DE L'EMAIL =====
            try {
                // Générer un token pour la commande
                String token = java.util.UUID.randomUUID().toString();
                saved.setTokenConfirmation(token);
                saved = stockService.saveCommande(saved);

                // Envoyer l'email au fournisseur
                String emailFournisseur = saved.getFournisseur().getEmail();
                if (emailFournisseur != null && !emailFournisseur.isEmpty()) {
                    List<LigneCommande> lignesSaved = ligneCommandeRepository.findByCommandeId(saved.getId());
                    emailService.envoyerDemandeDevis(emailFournisseur, saved.getNumero(), token, lignesSaved);
                    System.out.println("✅ Email de demande de devis envoyé à: " + emailFournisseur);
                } else {
                    System.err.println("❌ Aucun email pour le fournisseur: " + saved.getFournisseur().getNom());
                }
            } catch (Exception e) {
                System.err.println("❌ Erreur envoi email: " + e.getMessage());
                e.printStackTrace();
            }

            return ResponseEntity.ok(saved);

        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PutMapping("/{id}/statut")
    public ResponseEntity<?> updateStatut(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        try {
            String nouveauStatut = payload.get("statut");
            CommandeFournisseur commande = stockService.updateStatutCommande(id, nouveauStatut);

            // 🔔 Notification selon le statut
            if ("EXPEDIEE".equals(nouveauStatut)) {
                notificationService.envoyerNotification(
                        "📦 Commande expédiée",
                        "COMMANDE_EXPEDIEE",
                        "La commande " + commande.getNumero() + " a été expédiée",
                        "/commandes"
                );
            }

            if ("LIVREE".equals(nouveauStatut)) {
                notificationService.envoyerNotification(
                        "✅ Commande livrée",
                        "COMMANDE_LIVREE",
                        "La commande " + commande.getNumero() + " a été livrée",
                        "/commandes"
                );
            }

            return ResponseEntity.ok(commande);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/{id}/lignes")
    public ResponseEntity<?> getLignesCommande(@PathVariable Long id) {
        try {
            List<LigneCommande> lignes = ligneCommandeRepository.findByCommandeId(id);
            return ResponseEntity.ok(lignes);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/modifier/{token}")
    public ResponseEntity<?> getCommandeForModification(@PathVariable String token) {
        try {
            CommandeFournisseur commande = stockService.getCommandeByToken(token);
            List<LigneCommande> lignes = ligneCommandeRepository.findByCommandeId(commande.getId());

            Map<String, Object> response = new HashMap<>();
            response.put("commande", commande);
            response.put("lignes", lignes);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/modifier/{token}")
    public ResponseEntity<?> proposerModification(@PathVariable String token, @RequestBody Map<String, Object> payload) {
        try {
            // Récupérer les quantités modifiées
            Map<Long, Integer> nouvellesQuantites = toLongIntegerMap(payload.get("quantites"));
            // Récupérer les prix modifiés
            Map<Long, Double> nouveauxPrix = toLongDoubleMap(payload.get("prix"));

            System.out.println("Quantites recues: " + nouvellesQuantites);
            System.out.println("Prix recus: " + nouveauxPrix);

            String commentaire = (String) payload.getOrDefault("commentaire", "");

            // Appeler la méthode avec les deux paramètres
            stockService.proposerModificationCommande(token, nouvellesQuantites, nouveauxPrix, commentaire);

            // 🔔 Notification : Modification proposée
            CommandeFournisseur commande = stockService.getCommandeByToken(token);
            if (commande != null) {
                notificationService.envoyerNotification(
                        "📝 Modification proposée",
                        "MODIFICATION_PROPOSEE",
                        "Le fournisseur a proposé une modification pour " + commande.getNumero(),
                        "/commandes"
                );
            }

            return ResponseEntity.ok(Map.of("message", "Modification envoyée avec succès"));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping("/{id}/envoyer-email")
    public ResponseEntity<?> envoyerCommandeParEmail(@PathVariable Long id) {
        try {
            stockService.envoyerCommandeParEmail(id);
            return ResponseEntity.ok(Map.of("message", "Email envoyé avec succès au fournisseur"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/accepter-modification/{token}")
    public ResponseEntity<String> accepterModification(@PathVariable String token) {
        String frontendConfirmationUrl = normalizeUrl(frontendUrl) + "/commande/confirmation?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        try {
            stockService.accepterModificationCommande(token);

            // 🔔 Notification : Modification acceptée
            CommandeFournisseur commande = stockService.getCommandeByToken(token);
            if (commande != null) {
                notificationService.envoyerNotification(
                        "✅ Modification acceptée",
                        "MODIFICATION_ACCEPTEE",
                        "La modification pour " + commande.getNumero() + " a été acceptée",
                        "/commandes"
                );
            }

            String html = "<!doctype html><html><head><meta charset=\"utf-8\"><title>Acceptation</title>"
                    + "<meta http-equiv=\"refresh\" content=\"5;url=" + frontendUrl + "\"/>"
                    + "<style>body{font-family:Arial,Helvetica,sans-serif;background:#f6f8fa;padding:40px} .card{max-width:700px;margin:0 auto;background:#fff;border-radius:12px;padding:30px;text-align:center;box-shadow:0 4px 20px rgba(0,0,0,0.08)} h1{color:#10b981} p{color:#334155}</style></head><body>"
                    + "<div class=\"card\"><h1>✅ Modification acceptée</h1><p>Merci — la modification a été acceptée. Vous allez être redirigé...</p>"
                    + "<p><a href=\"" + frontendUrl + "\">Aller à la confirmation</a></p></div></body></html>";
            return ResponseEntity.ok().header("Content-Type", "text/html; charset=UTF-8").body(html);
        } catch (Exception e) {
            String msg = e.getMessage() == null ? "Erreur inconnue" : e.getMessage();
            String errUrl = frontendUrl + "&status=error&message=" + URLEncoder.encode(msg, StandardCharsets.UTF_8);
            String html = "<!doctype html><html><head><meta charset=\"utf-8\"><title>Erreur</title>"
                    + "<meta http-equiv=\"refresh\" content=\"7;url=" + errUrl + "\"/>"
                    + "<style>body{font-family:Arial,Helvetica,sans-serif;background:#f6f8fa;padding:40px} .card{max-width:700px;margin:0 auto;background:#fff;border-radius:12px;padding:30px;text-align:center;box-shadow:0 4px 20px rgba(0,0,0,0.08)} h1{color:#ef4444} p{color:#334155}</style></head><body>"
                    + "<div class=\"card\"><h1>❌ Erreur</h1><p>" + msg + "</p>"
                    + "<p><a href=\"" + errUrl + "\">Voir la confirmation</a></p></div></body></html>";
            return ResponseEntity.status(HttpStatus.OK).header("Content-Type", "text/html; charset=UTF-8").body(html);
        }
    }

    @PostMapping("/accepter-modification-api")
    public ResponseEntity<?> accepterModificationApi(@RequestParam String token) {
        try {
            stockService.accepterModificationCommande(token);
            return ResponseEntity.ok(Map.of("status", "ok", "message", "Modification acceptée"));
        } catch (Exception e) {
            String msg = e.getMessage() == null ? "Erreur inconnue" : e.getMessage();
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", msg));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/{id}/modifications")
    public ResponseEntity<?> getModifications(@PathVariable Long id) {
        try {
            CommandeFournisseur commande = stockService.getCommandeById(id);
            if (commande == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Commande non trouvée"));
            }

            Map<String, Object> result = new HashMap<>();
            result.put("commentaire", commande.getCommentaireModification());

            List<LigneCommande> lignesOriginales = ligneCommandeRepository.findByCommandeId(id);

            // Parser les modifications
            Map<Long, Integer> quantitesProposees = new HashMap<>();
            Map<Long, Double> prixProposes = new HashMap<>();

            if (commande.getQuantitesProposees() != null && !commande.getQuantitesProposees().isEmpty()) {
                try {
                    ObjectMapper mapper = new ObjectMapper();
                    Map<String, Object> modifications = mapper.readValue(commande.getQuantitesProposees(),
                            new TypeReference<Map<String, Object>>() {});

                    if (modifications.containsKey("quantites")) {
                        Map<String, Integer> q = (Map<String, Integer>) modifications.get("quantites");
                        for (Map.Entry<String, Integer> entry : q.entrySet()) {
                            quantitesProposees.put(Long.parseLong(entry.getKey()), entry.getValue());
                        }
                    }
                    if (modifications.containsKey("prix")) {
                        Map<String, Double> p = (Map<String, Double>) modifications.get("prix");
                        for (Map.Entry<String, Double> entry : p.entrySet()) {
                            prixProposes.put(Long.parseLong(entry.getKey()), entry.getValue());
                        }
                    }
                } catch (Exception e) {}
            }

            List<Map<String, Object>> lignesResult = new ArrayList<>();
            for (LigneCommande ligne : lignesOriginales) {
                Map<String, Object> l = new HashMap<>();
                l.put("produitNom", ligne.getProduit().getNom());
                l.put("quantiteCommandee", ligne.getQuantite());
                l.put("quantiteProposee", quantitesProposees.getOrDefault(ligne.getProduit().getId(), ligne.getQuantite()));
                l.put("prixInitial", ligne.getPrixUnitaire());
                l.put("prixPropose", prixProposes.getOrDefault(ligne.getProduit().getId(), ligne.getPrixUnitaire()));
                lignesResult.add(l);
            }
            result.put("lignes", lignesResult);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping("/{id}/approuver-modification")
    public ResponseEntity<?> approuverModification(@PathVariable Long id) {
        try {
            CommandeFournisseur commande = stockService.approuverModificationCommande(id);

            // 🔔 Notification : Modification approuvée
            notificationService.envoyerNotification(
                    "✅ Modification approuvée",
                    "MODIFICATION_APPROUVEE",
                    "Le stock manager a approuvé la modification pour " + commande.getNumero(),
                    "/commandes"
            );

            return ResponseEntity.ok(Map.of("message", "Modification approuvée avec succès", "statut", commande.getStatut()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping("/{id}/expedier")
    public ResponseEntity<?> expedierCommande(@PathVariable Long id) {
        try {
            CommandeFournisseur commande = stockService.updateStatutCommande(id, CommandeFournisseur.STATUT_EXPEDIEE);

            // 🔔 Notification : Commande expédiée
            notificationService.envoyerNotification(
                    "📦 Commande expédiée",
                    "COMMANDE_EXPEDIEE",
                    "La commande " + commande.getNumero() + " a été expédiée",
                    "/commandes"
            );

            return ResponseEntity.ok(Map.of("message", "Commande marquée comme expédiée", "statut", commande.getStatut()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping("/{id}/livrer")
    public ResponseEntity<?> livrerCommande(@PathVariable Long id) {
        try {
            CommandeFournisseur commande = stockService.updateStatutCommande(id, CommandeFournisseur.STATUT_LIVREE);

            // 🔔 Notification : Commande livrée
            notificationService.envoyerNotification(
                    "✅ Commande livrée",
                    "COMMANDE_LIVREE",
                    "La commande " + commande.getNumero() + " a été livrée",
                    "/commandes"
            );

            return ResponseEntity.ok(Map.of("message", "Commande marquée comme livrée", "statut", commande.getStatut()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping("/{id}/refuser-modification")
    public ResponseEntity<?> refuserModification(@PathVariable Long id) {
        try {
            CommandeFournisseur commande = stockService.refuserModificationCommande(id);

            // 🔔 Notification : Modification refusée
            notificationService.envoyerNotification(
                    "❌ Modification refusée",
                    "MODIFICATION_REFUSEE",
                    "Le stock manager a refusé la modification pour " + commande.getNumero(),
                    "/commandes"
            );

            return ResponseEntity.ok(Map.of("message", "Modification refusée avec succès", "statut", commande.getStatut()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private Map<Long, Integer> toLongIntegerMap(Object value) {
        Map<Long, Integer> result = new HashMap<>();
        if (!(value instanceof Map<?, ?> rawMap)) {
            return result;
        }

        for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
            result.put(Long.valueOf(entry.getKey().toString()), Integer.valueOf(entry.getValue().toString()));
        }
        return result;
    }

    private Map<Long, Double> toLongDoubleMap(Object value) {
        Map<Long, Double> result = new HashMap<>();
        if (!(value instanceof Map<?, ?> rawMap)) {
            return result;
        }

        for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
            result.put(Long.valueOf(entry.getKey().toString()), Double.valueOf(entry.getValue().toString()));
        }
        return result;
    }

    private <T> T getProposition(Map<Long, T> propositions, LigneCommande ligne, T defaultValue) {
        T proposition = propositions.get(ligne.getId());
        if (proposition == null && ligne.getProduit() != null) {
            proposition = propositions.get(ligne.getProduit().getId());
        }
        return proposition != null ? proposition : defaultValue;
    }

    @GetMapping("/confirmer/{token}")
    public ResponseEntity<?> confirmerCommande(@PathVariable String token) {
        try {
            stockService.confirmerCommande(token);
            return ResponseEntity.ok(Map.of("message", "Commande confirmée avec succès"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Récupérer les détails du devis
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/{id}/devis-detail")
    public ResponseEntity<?> getDevisDetail(@PathVariable Long id) {
        try {
            CommandeFournisseur commande = stockService.getCommandeById(id);
            List<LigneCommande> lignes = ligneCommandeRepository.findByCommandeId(id);

            Map<String, Object> result = new HashMap<>();
            double sousTotal = lignes.stream()
                    .mapToDouble(l -> l.getQuantite() * l.getPrixUnitaire())
                    .sum();

            Double fraisTransport = commande.getFraisTransport() != null ? commande.getFraisTransport() : 0.0;
            Integer delaiLivraison = commande.getDelaiLivraisonPropose() != null ? commande.getDelaiLivraisonPropose() : 0;

            result.put("lignes", lignes);
            result.put("sousTotal", sousTotal);
            result.put("fraisTransport", fraisTransport);
            result.put("delaiLivraison", delaiLivraison);
            result.put("incoterm", commande.getIncoterm());
            result.put("total", sousTotal + fraisTransport);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Valider le devis
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping("/{id}/valider-devis")
    public ResponseEntity<?> validerDevis(@PathVariable Long id) {
        try {
            CommandeFournisseur commande = stockService.validerDevis(id);

            // 🔔 Notification : Devis validé
            notificationService.envoyerNotification(
                    "✅ Devis validé",
                    "DEVIS_VALIDE",
                    "Le devis pour " + commande.getNumero() + " a été validé",
                    "/commandes"
            );

            // Email au fournisseur (récupéré depuis la base)
            String emailFournisseur = commande.getFournisseur().getEmail();
            if (emailFournisseur != null && !emailFournisseur.isEmpty()) {
                emailService.envoyerConfirmationDateExpedition(
                        emailFournisseur,
                        commande.getNumero(),
                        commande.getTokenConfirmation()
                );
                System.out.println("Email envoye au fournisseur: " + emailFournisseur);
            }

            return ResponseEntity.ok(Map.of("message", "Devis validé avec succès"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping("/{id}/proposer-date")
    public ResponseEntity<?> proposerDateExpedition(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        try {
            String dateStr = payload.get("dateExpedition");
            LocalDateTime date = LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            CommandeFournisseur commande = stockService.proposerDateExpedition(id, date);
            return ResponseEntity.ok(Map.of("message", "Date proposée", "date", date));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/date/{token}")
    public ResponseEntity<?> getCommandeForDate(@PathVariable String token) {
        try {
            CommandeFournisseur commande = stockService.getCommandeByToken(token);
            return ResponseEntity.ok(commande);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/confirmer-date/{token}")
    public ResponseEntity<?> confirmerDateExpedition(
            @PathVariable String token,
            @RequestBody Map<String, String> payload) {
        try {
            // Récupérer l'email du stock manager
            String dateStr = payload.get("dateExpedition");
            LocalDateTime date = LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            CommandeFournisseur commande = stockService.confirmerDateExpedition(token, date);

            // 🔔 Notification : Date d'expédition confirmée
            notificationService.envoyerNotification(
                    "📅 Date d'expédition confirmée",
                    "DATE_EXPEDITION_CONFIRMEE",
                    "Le fournisseur a confirmé la date d'expédition pour " + commande.getNumero(),
                    "/commandes"
            );

            String emailStockManager = commande.getEmailStockManager();
            if (emailStockManager != null && !emailStockManager.isEmpty()) {
                emailService.envoyerDateExpeditionProposee(emailStockManager, commande.getNumero(), dateStr);
                System.out.println("Email envoye au stock manager: " + emailStockManager);
            } else {
                System.err.println("Aucun email stock manager trouve dans la commande");
            }

            return ResponseEntity.ok(Map.of("message", "Date confirmée avec succès"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/{id}/expedition-status")
    public ResponseEntity<?> getExpeditionStatus(@PathVariable Long id) {
        try {
            CommandeFournisseur commande = stockService.getCommandeById(id);
            LocalDateTime dateExpedition = commande.getDateExpeditionProposee();
            LocalDateTime maintenant = LocalDateTime.now();

            Map<String, Object> response = new HashMap<>();
            response.put("commandeId", commande.getId());
            response.put("numero", commande.getNumero());
            response.put("statut", commande.getStatut());
            response.put("dateExpedition", dateExpedition);
            response.put("dateConfirmee", dateExpedition != null);

            if (CommandeFournisseur.STATUT_LIVREE.equals(commande.getStatut())) {
                response.put("etat", "LIVREE");
                response.put("message", "Commande livree");
                response.put("tempsRestantSecondes", 0);
                response.put("retardSecondes", 0);
                return ResponseEntity.ok(response);
            }

            if (dateExpedition == null) {
                response.put("etat", "EN_ATTENTE_DATE");
                response.put("message", "En attente de confirmation de la date d'expedition par le fournisseur");
                response.put("tempsRestantSecondes", null);
                response.put("retardSecondes", null);
                return ResponseEntity.ok(response);
            }

            long secondes = Duration.between(maintenant, dateExpedition).getSeconds();
            if (secondes >= 0) {
                response.put("etat", "EXPEDITION_PLANIFIEE");
                response.put("message", "Expedition planifiee par le fournisseur");
                response.put("tempsRestantSecondes", secondes);
                response.put("retardSecondes", 0);
            } else {
                response.put("etat", "EXPEDITION_EN_RETARD");
                response.put("message", "La date d'expedition confirmee est depassee");
                response.put("tempsRestantSecondes", 0);
                response.put("retardSecondes", Math.abs(secondes));
            }

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Refuser le devis
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping("/{id}/refuser-devis")
    public ResponseEntity<?> refuserDevis(@PathVariable Long id) {
        try {
            CommandeFournisseur commande = stockService.refuserDevis(id);

            // 🔔 Notification : Devis refusé
            notificationService.envoyerNotification(
                    "❌ Devis refusé",
                    "DEVIS_REFUSE",
                    "Le devis pour " + commande.getNumero() + " a été refusé",
                    "/commandes"
            );

            String emailFournisseur = commande.getFournisseur().getEmail();
            if (emailFournisseur != null && !emailFournisseur.isEmpty()) {
                emailService.envoyerDevisRefuse(emailFournisseur, commande.getNumero());
                System.out.println("Email refus devis envoye au fournisseur: " + emailFournisseur);
            }
            return ResponseEntity.ok(Map.of("message", "Devis refusé", "statut", commande.getStatut()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/rejeter-demande/{token}")
    public ResponseEntity<?> getCommandeForRejetDemande(@PathVariable String token) {
        try {
            CommandeFournisseur commande = stockService.getCommandeByToken(token);
            List<LigneCommande> lignes = ligneCommandeRepository.findByCommandeId(commande.getId());
            Map<String, Object> response = new HashMap<>();
            response.put("commande", commande);
            response.put("lignes", lignes);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/rejeter-demande/{token}")
    public ResponseEntity<?> rejeterDemandeDevis(@PathVariable String token, @RequestBody Map<String, String> payload) {
        try {
            String commentaire = payload.getOrDefault("commentaire", "");
            CommandeFournisseur commande = stockService.rejeterDemandeDevis(token, commentaire);
            return ResponseEntity.ok(Map.of("message", "Demande rejetée", "statut", commande.getStatut()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/devis/{token}")
    public ResponseEntity<?> getDevisByToken(@PathVariable String token) {
        try {
            System.out.println("🔍 Recherche du token: " + token);

            CommandeFournisseur commande = stockService.getCommandeByToken(token);
            if (commande == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Commande non trouvée"));
            }

            List<LigneCommande> lignes = ligneCommandeRepository.findByCommandeId(commande.getId());

            Map<String, Object> response = new HashMap<>();
            response.put("commande", commande);
            response.put("lignes", lignes);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }

    }

    @PostMapping("/devis/{token}")
    public ResponseEntity<?> soumettreDevis(
            @PathVariable String token,
            @RequestBody Map<String, Object> payload) {
        try {
            System.out.println("📥 Réception du devis pour le token: " + token);

            // ===== 2. Récupérer et convertir les prix =====
            Map<String, Object> prixPayload = (Map<String, Object>) payload.get("prix");
            if (prixPayload == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Les prix sont obligatoires"));
            }

            Map<Long, Double> prix = new HashMap<>();
            for (Map.Entry<String, Object> entry : prixPayload.entrySet()) {
                try {
                    Long produitId = Long.parseLong(entry.getKey());
                    Double valeur = Double.parseDouble(entry.getValue().toString());
                    if (valeur < 0) {
                        return ResponseEntity.badRequest().body(Map.of("error", "Le prix ne peut pas être négatif pour le produit " + produitId));
                    }
                    prix.put(produitId, valeur);
                    System.out.println("💰 Produit " + produitId + " -> " + valeur + " FCFA");
                } catch (Exception e) {
                    return ResponseEntity.badRequest().body(Map.of("error", "Format de prix invalide pour le produit " + entry.getKey()));
                }
            }

            // ===== 3. Récupérer les autres champs du devis =====
            Double fraisTransport = payload.containsKey("fraisTransport") ?
                    Double.parseDouble(payload.get("fraisTransport").toString()) : 0.0;
            if (fraisTransport < 0) {
                return ResponseEntity.badRequest().body(Map.of("error", "Les frais de transport ne peuvent pas être négatifs"));
            }

            Integer delaiLivraison = payload.containsKey("delaiLivraisonPropose") ?
                    Integer.parseInt(payload.get("delaiLivraisonPropose").toString()) : 5;
            if (delaiLivraison < 1) {
                return ResponseEntity.badRequest().body(Map.of("error", "Le délai de livraison doit être supérieur à 0"));
            }

            String dateValidite = (String) payload.get("dateValidite");
            String conditionsPaiement = (String) payload.getOrDefault("conditionsPaiement", "");
            String incoterm = (String) payload.getOrDefault("incoterm", "");

            System.out.println("📦 Frais transport: " + fraisTransport);
            System.out.println("📦 Délai livraison: " + delaiLivraison);
            System.out.println("📦 Date validité: " + dateValidite);

            // ===== 4. Sauvegarder le devis =====
            CommandeFournisseur commande = stockService.soumettreDevis(
                    token, prix, fraisTransport, delaiLivraison, dateValidite, conditionsPaiement, incoterm
            );
            String emailStockManager = commande.getEmailStockManager();

            // ===== 5. Envoyer l'email au stock manager =====
            if (emailStockManager != null && !emailStockManager.isEmpty()) {
                try {
                    emailService.envoyerDevisSoumis(emailStockManager, commande.getNumero(), commande.getFournisseur().getNom());
                    System.out.println("✅ Email envoyé au stock manager: " + emailStockManager);
                } catch (Exception e) {
                    System.err.println("⚠️ Erreur envoi email au stock manager: " + e.getMessage());
                }
            }

            // 🔔 Notification : Nouveau devis reçu
            notificationService.envoyerNotification(
                    "📄 Nouveau devis reçu",
                    "DEVIS_RECU",
                    "Devis de " + commande.getFournisseur().getNom() + " pour " + commande.getNumero(),
                    "/commandes"
            );

            // ===== 6. Retourner la réponse =====
            return ResponseEntity.ok(Map.of(
                    "message", "Devis soumis avec succès",
                    "commande", commande
            ));

        } catch (Exception e) {
            System.err.println("❌ Erreur lors de la soumission du devis: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Erreur lors de la soumission du devis: " + e.getMessage()
            ));

        }
    }

    private String normalizeUrl(String url) {
        if (url == null) {
            return "";
        }
        return url.replaceAll("/+$", "");
    }
}
