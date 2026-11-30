package com.powertech.stock.controllers;

import com.powertech.stock.services.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal")
public class TestEmailController {

    @Autowired
    private EmailService emailService;

    @PostMapping("/test-email")
    public ResponseEntity<String> sendTestEmail(@RequestParam String to) {
        try {
            // Utilise une méthode existante pour envoyer un email simple
            emailService.envoyerApprobationModification(to, "TEST-CMD-001", "test-token-abc");
            return ResponseEntity.ok("Email de test envoyé à " + to);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Erreur lors de l'envoi: " + e.getMessage());
        }
    }

    @PostMapping("/check-smtp")
    public ResponseEntity<String> checkSmtp() {
        boolean ok = emailService.testerSmtp();
        if (ok) return ResponseEntity.ok("Connexion SMTP OK");
        else return ResponseEntity.status(500).body("Impossible de joindre le serveur SMTP");
    }
}
