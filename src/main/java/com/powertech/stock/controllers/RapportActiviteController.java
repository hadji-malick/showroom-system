package com.powertech.stock.controllers;

import com.powertech.stock.entities.RapportActivite;
import com.powertech.stock.entities.Utilisateur;
import com.powertech.stock.repositories.*;
import com.powertech.stock.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rapports-activite")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:3000}")
public class RapportActiviteController {

    @Autowired private RapportActiviteRepository rapportActiviteRepository;
    @Autowired private CommandeClientRepository commandeClientRepository;
    @Autowired private BonRetraitRepository bonRetraitRepository;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private UtilisateurRepository utilisateurRepository;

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

    private String extraireRole(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            System.out.println("🔴 Pas de header Authorization valide");
            return null;
        }
        try {
            String token = authHeader.substring(7);
            String email = jwtUtil.extractEmail(token);
            String role = utilisateurRepository.findByEmail(email).map(Utilisateur::getRole).orElse(null);
            System.out.println("🔵 Email extrait: [" + email + "] | Rôle trouvé: [" + role + "]");
            return role;
        } catch (Exception e) {
            System.out.println("🔴 Erreur extraction rôle: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            return null;
        }
    }

    @PreAuthorize("hasAnyRole('TECHNICO_COMMERCIAL','STOCK_MANAGER')")
    @PostMapping
    public ResponseEntity<?> soumettreRapport(
            @RequestBody Map<String, String> payload,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            String nom = extraireNomUtilisateur(authHeader);
            String role = extraireRole(authHeader);
            LocalDate aujourdhui = LocalDate.now();

            if (!rapportActiviteRepository.findByUtilisateurNomAndDate(nom, aujourdhui).isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Le rapport du jour a déjà été soumis"));
            }

            LocalDateTime debut = aujourdhui.atStartOfDay();
            LocalDateTime fin = aujourdhui.plusDays(1).atStartOfDay();

            int compteur;
            if ("TECHNICO_COMMERCIAL".equals(role)) {
                compteur = commandeClientRepository.findByTechnicoCommercialNomAndDateCreationBetween(nom, debut, fin).size();
            } else if ("STOCK_MANAGER".equals(role)) {
                compteur = bonRetraitRepository.findByStockeurNomAndDateRetraitBetween(nom, debut, fin).size();
            } else {
                return ResponseEntity.badRequest().body(Map.of("error", "Ce rôle n'a pas de rapport d'activité"));
            }

            RapportActivite rapport = new RapportActivite();
            rapport.setRole(role);
            rapport.setUtilisateurNom(nom);
            rapport.setDate(aujourdhui);
            rapport.setCompteur(compteur);
            rapport.setCommentaire(payload.getOrDefault("commentaire", ""));
            rapportActiviteRepository.save(rapport);

            return ResponseEntity.ok(Map.of("message", "Rapport soumis avec succès", "compteur", compteur));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @GetMapping
    public List<RapportActivite> getAll() {
        return rapportActiviteRepository.findByOrderByDateDesc();
    }
}