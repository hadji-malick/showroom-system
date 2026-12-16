package com.powertech.stock.controllers;

import com.powertech.stock.dto.ProformaEmailRequest;
import com.powertech.stock.services.EmailService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Base64;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/proforma")
public class ProformaController {

    private static final Logger logger = LoggerFactory.getLogger(ProformaController.class);
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    @Autowired
    private EmailService emailService;

    @PreAuthorize("hasAnyAuthority('TECHNICO_COMMERCIAL','ROLE_TECHNICO_COMMERCIAL','ADMIN','ROLE_ADMIN','DIRECTEUR','ROLE_DIRECTEUR')")
    @PostMapping("/envoyer")
    public ResponseEntity<Map<String, String>> envoyer(
            @Valid @RequestBody ProformaEmailRequest request,
            Authentication authentication) {
        String replyToEmail = authentication == null ? null : authentication.getName();
        if (replyToEmail == null || !EMAIL.matcher(replyToEmail).matches()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Adresse email de l'expéditeur invalide"));
        }

        byte[] pdf;
        try {
            pdf = Base64.getDecoder().decode(request.pdfBase64());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Fichier PDF invalide"));
        }
        if (pdf.length < 5
                || pdf[0] != '%'
                || pdf[1] != 'P'
                || pdf[2] != 'D'
                || pdf[3] != 'F'
                || pdf[4] != '-') {
            return ResponseEntity.badRequest().body(Map.of("error", "Fichier PDF invalide"));
        }

        try {
            emailService.envoyerProforma(
                    request.email(),
                    request.clientNom(),
                    request.numero(),
                    request.message(),
                    request.pdfBase64(),
                    replyToEmail,
                    request.expediteurNom()
            );
            return ResponseEntity.ok(Map.of(
                    "message", "Facture proforma envoyée à " + request.email()
            ));
        } catch (Exception e) {
            logger.error("Échec de l'envoi de la proforma {} à {}", request.numero(), request.email(), e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Échec de l'envoi de la facture proforma"));
        }
    }
}
