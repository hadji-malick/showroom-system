package com.powertech.stock.controllers;

import com.powertech.stock.dto.AuthResponse;
import com.powertech.stock.dto.LoginRequest;
import com.powertech.stock.dto.RegisterRequest;
import com.powertech.stock.entities.Utilisateur;
import com.powertech.stock.repositories.UtilisateurRepository;
import com.powertech.stock.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:3000}")
public class AuthController {

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req) {
        try {
            Utilisateur u = utilisateurRepository.findByEmail(req.getEmail())
                    .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

            if (!passwordEncoder.matches(req.getMotDePasse(), u.getMotDePasse())) {
                return ResponseEntity.badRequest().body(Map.of("error", "Identifiants invalides"));
            }

            String token = jwtUtil.generateToken(u.getEmail(), u.getRole());
            return ResponseEntity.ok(new AuthResponse(token, u.getEmail(), u.getNom(), u.getRole()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }



    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest req,
                                      @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (utilisateurRepository.existsByEmail(req.getEmail())) {
                return ResponseEntity.badRequest().body(Map.of("error", "Email déjà utilisé"));
            }

            String desiredRole = req.getRole() == null ? "TECHNICO_COMMERCIAL" : req.getRole();

            // Si on veut créer un DIRECTEUR, vérifier que l'appelant est lui-même DIRECTEUR
            if ("DIRECTEUR".equalsIgnoreCase(desiredRole)) {
                if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                    return ResponseEntity.status(403).body(Map.of("error", "Accès refusé"));
                }
                String token = authHeader.substring(7);
                String callerRole = jwtUtil.extractRole(token);
                if (!"DIRECTEUR".equalsIgnoreCase(callerRole)) {
                    return ResponseEntity.status(403).body(Map.of("error", "Seul un Directeur peut créer un Directeur"));
                }
            }

            Utilisateur u = new Utilisateur();
            u.setEmail(req.getEmail());
            u.setNom(req.getNom());
            u.setRole(desiredRole.toUpperCase());
            u.setMotDePasse(passwordEncoder.encode(req.getMotDePasse()));
            utilisateurRepository.save(u);

            return ResponseEntity.ok(Map.of("message", "Utilisateur créé"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }


    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @GetMapping("/utilisateurs")
    public List<Utilisateur> listUsers() {
        return utilisateurRepository.findAll();
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @GetMapping("/utilisateurs/{id}")
    public ResponseEntity<?> getUser(@PathVariable Long id) {
        var opt = utilisateurRepository.findById(id);
        if (opt.isPresent()) {
            return ResponseEntity.ok(opt.get());
        } else {
            return ResponseEntity.badRequest().body(Map.of("error", "Utilisateur introuvable"));
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @PutMapping("/utilisateurs/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id,
                                        @RequestBody Map<String, Object> payload,
                                        @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Utilisateur u = utilisateurRepository.findById(id).orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

            if (payload.containsKey("nom")) u.setNom(payload.get("nom").toString());
            if (payload.containsKey("motDePasse") && payload.get("motDePasse") != null) {
                u.setMotDePasse(passwordEncoder.encode(payload.get("motDePasse").toString()));
            }
            if (payload.containsKey("role") && payload.get("role") != null) {
                String newRole = payload.get("role").toString().toUpperCase();
                if ("DIRECTEUR".equals(newRole)) {
                    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                        return ResponseEntity.status(403).body(Map.of("error", "Accès refusé"));
                    }
                    String token = authHeader.substring(7);
                    String callerRole = jwtUtil.extractRole(token);
                    if (!"DIRECTEUR".equalsIgnoreCase(callerRole)) {
                        return ResponseEntity.status(403).body(Map.of("error", "Seul un Directeur peut promouvoir un utilisateur en Directeur"));
                    }
                }
                u.setRole(newRole);
            }

            utilisateurRepository.save(u);
            return ResponseEntity.ok(Map.of("message", "Utilisateur mis à jour"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @DeleteMapping("/utilisateurs/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id,
                                        @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Utilisateur u = utilisateurRepository.findById(id).orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));
            if ("DIRECTEUR".equalsIgnoreCase(u.getRole())) {
                if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                    return ResponseEntity.status(403).body(Map.of("error", "Accès refusé"));
                }
                String token = authHeader.substring(7);
                String callerRole = jwtUtil.extractRole(token);
                if (!"DIRECTEUR".equalsIgnoreCase(callerRole)) {
                    return ResponseEntity.status(403).body(Map.of("error", "Seul un Directeur peut supprimer un Directeur"));
                }
            }
            utilisateurRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "Utilisateur supprimé"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

}