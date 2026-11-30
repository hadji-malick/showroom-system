package com.powertech.stock.controllers;

import com.powertech.stock.entities.*;
import com.powertech.stock.dto.VentePanierRequest;
import com.powertech.stock.repositories.*;
import com.powertech.stock.security.JwtUtil;
import com.powertech.stock.services.NotificationService;
import com.powertech.stock.services.StockService;
import com.powertech.stock.util.TvaUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.powertech.stock.dto.ClotureCaisseRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/produits")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:3000}")
public class ProduitController {
    @Autowired
    private FournisseurRepository fournisseurRepository;

    @Autowired
    private JwtUtil jwtUtil;


    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private StockService stockService;

    @Autowired
    private ProduitRepository produitRepository;

    @Autowired
    private FactureRepository factureRepository;

    @Autowired
    private PaiementRepository paiementRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UtilisateurRepository utilisateurRepository;


    // GET - RÃ©cupÃ©rer tous les produits
    @GetMapping
    public List<Produit> getAllProduits() {
        return stockService.getAllProduits();
    }

    // GET - RÃ©cupÃ©rer un produit par son ID
    @GetMapping("/{id}")
    public ResponseEntity<Produit> getProduitById(@PathVariable Long id) {
        Produit produit = stockService.getProduitById(id);
        if (produit == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(produit);
    }

    // POST - CrÃ©er un nouveau produit
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping
    public ResponseEntity<?> createProduit(@RequestBody Map<String, Object> payload) {
        try {
            Produit produit = new Produit();
            produit.setReference((String) payload.get("reference"));
            produit.setNom((String) payload.get("nom"));
            if (payload.get("referencePowertech") != null) {
                produit.setReferencePowertech(payload.get("referencePowertech").toString());
            }
            if (payload.get("designation") != null) {
                produit.setDesignation(payload.get("designation").toString());
            }
            if (payload.get("emplacement") != null) {
                produit.setEmplacement(payload.get("emplacement").toString());
            }
            produit.setPrixVente(Double.parseDouble(payload.get("prixVente").toString()));
            produit.setQuantiteStock(Integer.parseInt(payload.get("quantiteStock").toString()));
            if (payload.containsKey("marque")) {
                produit.setMarque((String) payload.get("marque"));
            }

            // Gestion du fournisseur
            if (payload.containsKey("fournisseurId") && payload.get("fournisseurId") != null) {
                Long fournisseurId = Long.parseLong(payload.get("fournisseurId").toString());
                Fournisseur fournisseur = fournisseurRepository.findById(fournisseurId)
                        .orElseThrow(() -> new RuntimeException("Fournisseur non trouvÃ©"));
                produit.setFournisseur(fournisseur);
            }

            Produit nouveauProduit = stockService.createProduit(produit);
            return ResponseEntity.status(HttpStatus.CREATED).body(nouveauProduit);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    // PUT - Modifier un produit
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateProduit(@PathVariable Long id, @RequestBody Map<String, Object> updates) {
        try {
            Produit produit = produitRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Produit non trouvÃ©"));

            if (updates.containsKey("reference")) produit.setReference((String) updates.get("reference"));
            if (updates.containsKey("nom")) produit.setNom((String) updates.get("nom"));
            if (updates.get("referencePowertech") != null) produit.setReferencePowertech(updates.get("referencePowertech").toString());
            if (updates.get("designation") != null) produit.setDesignation(updates.get("designation").toString());
            if (updates.get("emplacement") != null) produit.setEmplacement(updates.get("emplacement").toString());
            if (updates.containsKey("prixVente")) produit.setPrixVente(Double.valueOf(updates.get("prixVente").toString()));
            if (updates.containsKey("seuilAlerte")) produit.setSeuilAlerte(Integer.valueOf(updates.get("seuilAlerte").toString()));
            if (updates.containsKey("marque")) produit.setMarque((String) updates.get("marque"));

            // Gestion du fournisseur
            if (updates.containsKey("fournisseurId")) {
                Object fournisseurIdObj = updates.get("fournisseurId");
                if (fournisseurIdObj != null && !fournisseurIdObj.toString().isEmpty()) {
                    Long fournisseurId = Long.valueOf(fournisseurIdObj.toString());
                    Fournisseur fournisseur = fournisseurRepository.findById(fournisseurId)
                            .orElseThrow(() -> new RuntimeException("Fournisseur non trouvÃ©"));
                    produit.setFournisseur(fournisseur);
                } else {
                    produit.setFournisseur(null);
                }
            }

            return ResponseEntity.ok(produitRepository.save(produit));
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    // DELETE - Supprimer un produit
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduit(@PathVariable Long id) {
        stockService.deleteProduit(id);
        return ResponseEntity.noContent().build();
    }

    // GET - Produits en stock bas
    @GetMapping("/stock-bas")
    public List<Produit> getProduitsEnStockBas() {
        return stockService.getProduitsEnStockBas();
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @GetMapping("/test-email")
    public ResponseEntity<?> testEmail() {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo("malickmbengue1556@gmail.com"); // REMPLACE PAR TON EMAIL
            message.setSubject("Test Powertech");
            message.setText("Si tu reÃ§ois ce mail, la config SMTP fonctionne !");
            mailSender.send(message);
            return ResponseEntity.ok(Map.of("message", "Email envoyÃ© avec succÃ¨s !"));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    // GET - Statistiques du dashboard
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/dashboard/stats")
    public Map<String, Object> getDashboardStats() {
        return stockService.getDashboardStats();
    }
    // POST - Vendre un produit
    @PreAuthorize("hasAnyRole('VENDEUR','ADMIN','DIRECTEUR')")
    @PostMapping("/{id}/vendre")
    public ResponseEntity<?> vendreProduit(
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload) {
        try {
            int quantite = (int) payload.get("quantite");
            String vendeur = (String) payload.getOrDefault("vendeur", "Vendeur");

            Produit produit = stockService.vendreProduit(id, quantite, vendeur);

            Map<String, Object> response = new HashMap<>();
            response.put("produit", produit);
            response.put("message", "Vente effectuÃ©e avec succÃ¨s");
            response.put("stockRestant", produit.getQuantiteStock());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    @PreAuthorize("hasAnyRole('VENDEUR','ADMIN','DIRECTEUR')")
    @PostMapping("/vente-multi")
    public ResponseEntity<?> vendreMultiProduits(@RequestBody VentePanierRequest request) {
        try {
            String numeroFacture = "FACT-" + System.currentTimeMillis();
            List<Map<String, Object>> resultats = new ArrayList<>();
            double totalVenteHT = 0;

            Facture facture = new Facture(numeroFacture, 0.0, request.getVendeur());
            facture = factureRepository.save(facture);

            for (VentePanierRequest.PanierItem item : request.getItems()) {
                Produit produit = produitRepository.findById(item.getProduitId())
                        .orElseThrow(() -> new RuntimeException("Produit non trouvé: " + item.getProduitId()));

                if (produit.getQuantiteStock() < item.getQuantite()) {
                    throw new RuntimeException("Stock insuffisant pour " + produit.getNom() +
                            ". Stock actuel: " + produit.getQuantiteStock());
                }

                double sousTotal = item.getQuantite() * produit.getPrixVente();
                totalVenteHT += sousTotal;

                Vente vente = new Vente(produit, item.getQuantite(), produit.getPrixVente(), request.getVendeur());
                vente.setFacture(facture);
                venteRepository.save(vente);

                produit.setQuantiteStock(produit.getQuantiteStock() - item.getQuantite());
                produitRepository.save(produit);

                Map<String, Object> resultat = new HashMap<>();
                resultat.put("produit", produit.getNom());
                resultat.put("quantite", item.getQuantite());
                resultat.put("sousTotal", sousTotal);
                resultats.add(resultat);
            }

            List<VentePanierRequest.PaiementItem> paiementsRequest = request.getPaiements();
            if (paiementsRequest == null || paiementsRequest.isEmpty()) {
                throw new RuntimeException("Aucun mode de paiement fourni");
            }

            double tva = Math.round(TvaUtil.calculerTVA(totalVenteHT));
            double totalTTC = totalVenteHT + tva;

            double totalPaiements = paiementsRequest.stream()
                    .mapToDouble(VentePanierRequest.PaiementItem::getMontant)
                    .sum();

            if (Math.abs(totalPaiements - totalTTC) > 1.0) {
                throw new RuntimeException(String.format(
                        "Le total des paiements (%.0f FCFA) ne correspond pas au montant TTC de la vente (%.0f FCFA)",
                        totalPaiements, totalTTC));
            }

            List<Map<String, Object>> paiementsResultat = new ArrayList<>();
            for (VentePanierRequest.PaiementItem p : paiementsRequest) {
                if (p.getMontant() <= 0) {
                    continue;
                }
                Paiement paiement = new Paiement(facture, p.getMode(), p.getMontant());
                paiementRepository.save(paiement);

                Map<String, Object> pr = new HashMap<>();
                pr.put("mode", p.getMode());
                pr.put("montant", p.getMontant());
                paiementsResultat.add(pr);
            }

            facture.setMontantTotal(totalTTC);
            factureRepository.save(facture);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Vente effectuée avec succès");
            response.put("numeroFacture", numeroFacture);
            response.put("details", resultats);
            response.put("totalHT", totalVenteHT);
            response.put("tva", tva);
            response.put("total", totalTTC);
            response.put("paiements", paiementsResultat);

            notificationService.envoyerNotification(
                    "Nouvelle vente enregistree",
                    "VENTE",
                    "Vente de " + request.getItems().size() + " produit(s) pour " + totalTTC + " FCFA",
                    "/historique"
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    // POST - EntrÃ©e de stock (rÃ©approvisionnement)
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping("/{id}/entree")
    public ResponseEntity<?> entreeStock(
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload) {
        try {
            int quantite = (int) payload.get("quantite");
            String fournisseur = (String) payload.getOrDefault("fournisseur", "Inconnu");
            String note = (String) payload.getOrDefault("note", "");

            Produit produit = stockService.entreeStock(id, quantite, fournisseur, note);

            Map<String, Object> response = new HashMap<>();
            response.put("produit", produit);
            response.put("message", "RÃ©approvisionnement effectuÃ© avec succÃ¨s");
            response.put("nouveauStock", produit.getQuantiteStock());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    @Autowired
    private VenteRepository venteRepository;

    // GET - Historique des ventes
    // âœ… APRÃˆS â€” toutes les ventes, triÃ©es du plus rÃ©cent au plus ancien
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/ventes")
    public List<Vente> getHistoriqueVentes(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {

        // Si pas de pagination demandÃ©e â†’ renvoie tout (comportement actuel du frontend).
        if (page == null || size == null) {
            return venteRepository.findAllByOrderByDateVenteDesc();
        }

        // Sinon pagination Spring (prÃªt pour plus tard si besoin)
        org.springframework.data.domain.Pageable pageable =
                org.springframework.data.domain.PageRequest.of(page, size,
                        org.springframework.data.domain.Sort.by("dateVente").descending());
        return venteRepository.findAll(pageable).getContent();
    }
    // GET - Historique des ventes d'un produit spÃ©cifique
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/{id}/ventes")
    public List<Vente> getVentesByProduit(@PathVariable Long id) {
        return venteRepository.findByProduitIdOrderByDateVenteDesc(id);
    }
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/stats/ventes-par-jour")
    public Map<String, Object> getVentesParJour() {
        List<Vente> ventes = venteRepository.findAll();

        Map<String, Integer> ventesParJour = new HashMap<>();
        for (Vente v : ventes) {
            String jour = v.getDateVente().toLocalDate().toString();
            ventesParJour.put(jour, ventesParJour.getOrDefault(jour, 0) + v.getQuantite());
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("labels", ventesParJour.keySet());
        stats.put("data", ventesParJour.values());
        stats.put("totalVentes", ventes.size());
        stats.put("chiffreAffaire", ventes.stream().mapToDouble(v -> v.getMontantTotal()).sum());

        return stats;
    }
    @Autowired
    private ClotureCaisseRepository clotureRepository;

    // VÃ©rifier si la caisse du jour est dÃ©jÃ  clÃ´turÃ©e
    @PreAuthorize("hasAnyRole('VENDEUR','ADMIN','DIRECTEUR')")
    @GetMapping("/cloture/statut")
    public ResponseEntity<?> getClotureStatut() {
        LocalDate aujourdhui = LocalDate.now();
        Optional<ClotureCaisse> clotureExistante = clotureRepository.findByDate(aujourdhui);

        Map<String, Object> response = new HashMap<>();
        response.put("estCloturee", clotureExistante.isPresent());

        if (clotureExistante.isPresent()) {
            ClotureCaisse cloture = clotureExistante.get();
            response.put("cloture", Map.of(
                    "montantTheorique", cloture.getMontantTheorique(),
                    "montantReel", cloture.getMontantReel(),
                    "ecart", cloture.getEcart(),
                    "typeEcart", cloture.getTypeEcart()
            ));
        } else {
            // Calculer le montant thÃ©orique des ventes du jour
            LocalDateTime debut = aujourdhui.atStartOfDay();
            LocalDateTime fin = aujourdhui.plusDays(1).atStartOfDay();
            List<Vente> ventesJour = venteRepository.findByDateVenteBetween(debut, fin);

            double montantTheorique = TvaUtil.calculerTTC(
                    ventesJour.stream().mapToDouble(Vente::getMontantTotal).sum()
            );

            response.put("montantTheorique", montantTheorique);
            response.put("nombreVentes", ventesJour.size());
        }

        return ResponseEntity.ok(response);
    }
    // Effectuer la clÃ´ture de caisse
    @PreAuthorize("hasAnyRole('VENDEUR','ADMIN','DIRECTEUR')")
    @PostMapping("/cloture")
    public ResponseEntity<?> effectuerCloture(
            @RequestBody ClotureCaisseRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            LocalDate aujourdhui = LocalDate.now();

            // VÃ©rifier si dÃ©jÃ  clÃ´turÃ©e
            if (clotureRepository.findByDate(aujourdhui).isPresent()) {
                return ResponseEntity.badRequest().body(Map.of("error", "La caisse du jour est dÃ©jÃ  clÃ´turÃ©e"));
            }

            // Calculer le montant thÃ©orique
            LocalDateTime debut = aujourdhui.atStartOfDay();
            LocalDateTime fin = aujourdhui.plusDays(1).atStartOfDay();
            List<Vente> ventesJour = venteRepository.findByDateVenteBetween(debut, fin);

            double montantTheorique = TvaUtil.calculerTTC(
                    ventesJour.stream().mapToDouble(Vente::getMontantTotal).sum()
            );

            double montantReel = request.getMontantReel();
            double ecart = montantReel - montantTheorique;
            String typeEcart;

            if (ecart < 0) {
                typeEcart = "MANQUANT";
            } else if (ecart > 0) {
                typeEcart = "EXCEDENT";
            } else {
                typeEcart = "OK";
            }

            // ===== RÃ‰CUPÃ‰RER LE CAISSIER DEPUIS LE TOKEN =====
            String caissier = "Vendeur"; // â† VALEUR PAR DÃ‰FAUT (nÃ©cessaire)
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                try {
                    String token = authHeader.substring(7);
                    String email = jwtUtil.extractEmail(token);

                    // Essayer de rÃ©cupÃ©rer le nom complet depuis la base
                    if (utilisateurRepository != null) {
                        Utilisateur utilisateur = utilisateurRepository.findByEmail(email).orElse(null);
                        if (utilisateur != null && utilisateur.getNom() != null) {
                            caissier = utilisateur.getNom(); // â† Nom complet !
                        } else {
                            caissier = email; // Fallback sur l'email
                        }
                    } else {
                        caissier = email;
                    }
                } catch (Exception e) {
                    // Garder "Vendeur" par dÃ©faut en cas d'erreur
                    System.err.println("âŒ Erreur rÃ©cupÃ©ration caissier: " + e.getMessage());
                }
            }

            // CrÃ©er la clÃ´ture
            ClotureCaisse cloture = new ClotureCaisse();
            cloture.setMontantTheorique(montantTheorique);
            cloture.setMontantReel(montantReel);
            cloture.setEcart(Math.abs(ecart));
            cloture.setTypeEcart(typeEcart);
            cloture.setCommentaire(request.getCommentaire());
            cloture.setCaissier(caissier); // â† Maintenant avec le vrai nom ou "Vendeur"

            clotureRepository.save(cloture);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "ClÃ´ture effectuÃ©e avec succÃ¨s");
            response.put("montantTheorique", montantTheorique);
            response.put("montantReel", montantReel);
            response.put("ecart", Math.abs(ecart));
            response.put("typeEcart", typeEcart);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    // Historique des clÃ´tures
    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @GetMapping("/cloture/historique")
    public ResponseEntity<List<ClotureCaisse>> getHistoriqueClotures() {
        return ResponseEntity.ok(clotureRepository.findByOrderByDateDesc());
    }
    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/ca-mois")
    public ResponseEntity<Double> getCAMois() {
        LocalDateTime debutMois = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0);
        double ca = venteRepository.findByDateVenteBetween(debutMois, LocalDateTime.now())
                .stream().mapToDouble(Vente::getMontantTotal).sum();
        return ResponseEntity.ok(ca);
    }
}


