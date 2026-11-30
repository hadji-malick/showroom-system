package com.powertech.stock.controllers;

import com.powertech.stock.entities.ZoneLivraison;
import com.powertech.stock.repositories.ZoneLivraisonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/zones-livraison")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:3000}")
public class ZoneLivraisonController {

    @Autowired
    private ZoneLivraisonRepository zoneLivraisonRepository;

    @GetMapping
    public List<ZoneLivraison> getAll() {
        return zoneLivraisonRepository.findByActifTrue();
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @GetMapping("/all")
    public List<ZoneLivraison> getAllIncludingInactive() {
        return zoneLivraisonRepository.findAll();
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @PostMapping
    public ResponseEntity<?> create(@RequestBody ZoneLivraison z) {
        try {
            if (z.getNom() == null || z.getNom().isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Le nom de la zone est obligatoire"));
            }
            String nom = z.getNom().trim();
            if (zoneLivraisonRepository.findByNomIgnoreCase(nom).stream().findAny().isPresent()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Une zone avec ce nom existe déjà"));
            }
            if (z.getPrixTransport() == null || z.getPrixTransport() < 0) {
                return ResponseEntity.badRequest().body(Map.of("error", "Le prix de transport doit être positif"));
            }
            z.setNom(nom);
            return ResponseEntity.ok(zoneLivraisonRepository.save(z));
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Une zone avec ce nom existe déjà"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody ZoneLivraison payload) {
        try {
            ZoneLivraison z = zoneLivraisonRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Zone introuvable"));
            if (payload.getNom() != null) {
                String nom = payload.getNom().trim();
                if (!nom.equalsIgnoreCase(z.getNom()) && zoneLivraisonRepository.findByNomIgnoreCase(nom).stream()
                        .anyMatch(existing -> !existing.getId().equals(id))) {
                    return ResponseEntity.badRequest().body(Map.of("error", "Une zone avec ce nom existe déjà"));
                }
                z.setNom(nom);
            }
            if (payload.getPrixTransport() != null) z.setPrixTransport(payload.getPrixTransport());
            z.setActif(payload.isActif());
            return ResponseEntity.ok(zoneLivraisonRepository.save(z));
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Une zone avec ce nom existe déjà"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','DIRECTEUR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        zoneLivraisonRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Zone supprimée"));
    }
}
