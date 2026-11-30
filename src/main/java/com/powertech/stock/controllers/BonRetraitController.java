package com.powertech.stock.controllers;

import com.powertech.stock.entities.BonRetrait;
import com.powertech.stock.entities.CommandeClient;
import com.powertech.stock.entities.LigneCommandeClient;
import com.powertech.stock.entities.Utilisateur;
import com.powertech.stock.repositories.BonRetraitRepository;
import com.powertech.stock.repositories.LigneCommandeClientRepository;
import com.powertech.stock.repositories.UtilisateurRepository;
import com.powertech.stock.security.JwtUtil;
import com.powertech.stock.services.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.ArrayList;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bons-retrait")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:3000}")
public class BonRetraitController {

    @Autowired private BonRetraitRepository bonRetraitRepository;
    @Autowired private LigneCommandeClientRepository ligneCommandeClientRepository;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private NotificationService notificationService;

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

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/code/{code}")
    public ResponseEntity<?> getByCode(@PathVariable String code) {
        try {
            BonRetrait br = bonRetraitRepository.findByCode(code.toUpperCase())
                    .orElseThrow(() -> new RuntimeException("Aucun bon de retrait trouvé pour ce code"));
            CommandeClient commande = br.getCommandeClient();
            List<LigneCommandeClient> lignes = ligneCommandeClientRepository.findByCommandeClientId(commande.getId());

            Map<String, Object> response = new HashMap<>();
            response.put("bonRetrait", br);
            response.put("commande", commande);
            response.put("lignes", lignes);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @GetMapping("/stockeur/{nom}/date/{date}")
    public ResponseEntity<?> getByStockeurAndDate(@PathVariable String nom, @PathVariable String date) {
        try {
            LocalDate d = LocalDate.parse(date);
            LocalDateTime debut = d.atStartOfDay();
            LocalDateTime fin = d.plusDays(1).atStartOfDay();
            List<BonRetrait> bons = bonRetraitRepository.findByStockeurNomAndDateRetraitBetween(nom, debut, fin);

            List<Map<String, Object>> result = new ArrayList<>();
            for (BonRetrait br : bons) {
                List<LigneCommandeClient> lignes = ligneCommandeClientRepository.findByCommandeClientId(br.getCommandeClient().getId());
                Map<String, Object> m = new HashMap<>();
                m.put("bonRetrait", br);
                m.put("lignes", lignes);
                result.add(m);
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasRole('STOCK_MANAGER')")
    @PostMapping("/code/{code}/valider")
    public ResponseEntity<?> valider(
            @PathVariable String code,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            BonRetrait br = bonRetraitRepository.findByCode(code.toUpperCase())
                    .orElseThrow(() -> new RuntimeException("Aucun bon de retrait trouvé pour ce code"));

            if (BonRetrait.STATUT_RETIRE.equals(br.getStatut())) {
                return ResponseEntity.badRequest().body(Map.of("error",
                        "Ce bon a déjà été retiré le " + br.getDateRetrait() + " par " + br.getStockeurNom()));
            }

            br.setStatut(BonRetrait.STATUT_RETIRE);
            br.setStockeurNom(extraireNomUtilisateur(authHeader));
            br.setDateRetrait(LocalDateTime.now());
            br = bonRetraitRepository.save(br);
            final BonRetrait bonRetraitValide = br;

            // Clôt les éventuels doublons (anciennes commandes qui avaient 2 BR)
            List<BonRetrait> doublons = bonRetraitRepository.findAll().stream()
                    .filter(o -> !o.getId().equals(bonRetraitValide.getId())
                            && o.getCommandeClient().getId().equals(bonRetraitValide.getCommandeClient().getId())
                            && !BonRetrait.STATUT_RETIRE.equals(o.getStatut()))
                    .toList();
            for (BonRetrait o : doublons) {
                o.setStatut(BonRetrait.STATUT_RETIRE);
            }
            bonRetraitRepository.saveAll(doublons);

            notificationService.envoyerNotification(
                    "📦 Retrait validé",
                    "BR_RETIRE",
                    "Bon de retrait " + br.getCode() + " validé pour la commande " + br.getCommandeClient().getCode(),
                    "/stockeur"
            );

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Retrait validé avec succès");
            response.put("bonRetrait", br);
            response.put("bonLivraison", br);
            response.put("lignes", ligneCommandeClientRepository.findByCommandeClientId(br.getCommandeClient().getId()));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/en-attente")
    public List<BonRetrait> getEnAttente() {
        Map<Long, BonRetrait> parCommande = new LinkedHashMap<>();
        for (BonRetrait br : bonRetraitRepository.findAll()) {
            if (!BonRetrait.STATUT_RETIRE.equals(br.getStatut())) {
                parCommande.putIfAbsent(br.getCommandeClient().getId(), br);
            }
        }
        return new ArrayList<>(parCommande.values());
    }
}
