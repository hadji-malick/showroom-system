package com.powertech.stock.controllers;

import com.powertech.stock.entities.Fournisseur;
import com.powertech.stock.repositories.FournisseurRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fournisseurs")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:3000}")
public class FournisseurController {

    @Autowired
    private FournisseurRepository fournisseurRepository;

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping
    public List<Fournisseur> listAll() {
        return fournisseurRepository.findAll();
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        var opt = fournisseurRepository.findById(id);
        if (opt.isPresent()) {
            return ResponseEntity.ok(opt.get());
        } else {
            return ResponseEntity.badRequest().body(Map.of("error", "Fournisseur introuvable"));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody Fournisseur f) {
        if (f.getNom() == null || f.getNom().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Nom requis"));
        }
        if (fournisseurRepository.existsByNom(f.getNom())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Fournisseur déjà existant"));
        }
        Fournisseur saved = fournisseurRepository.save(f);
        return ResponseEntity.ok(saved);
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @Valid @RequestBody Fournisseur payload) {
        try {
            Fournisseur existing = fournisseurRepository.findById(id).orElseThrow(() -> new RuntimeException("Fournisseur introuvable"));
            if (payload.getNom() != null) existing.setNom(payload.getNom());
            if (payload.getContact() != null) existing.setContact(payload.getContact());
            if (payload.getTelephone() != null) existing.setTelephone(payload.getTelephone());
            if (payload.getEmail() != null) existing.setEmail(payload.getEmail());
            if (payload.getAdresse() != null) existing.setAdresse(payload.getAdresse());
            fournisseurRepository.save(existing);
            return ResponseEntity.ok(existing);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PreAuthorize("hasAnyRole('STOCK_MANAGER','ADMIN','DIRECTEUR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            fournisseurRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "Fournisseur supprimé"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
