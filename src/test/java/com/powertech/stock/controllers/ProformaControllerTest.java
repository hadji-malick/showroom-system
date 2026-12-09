package com.powertech.stock.controllers;

import com.powertech.stock.dto.ProformaEmailRequest;
import com.powertech.stock.services.EmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProformaControllerTest {

    @Mock
    private EmailService emailService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private ProformaController proformaController;

    @Test
    void envoyer_shouldEmailPdfAndUseAuthenticatedUserAsReplyTo() throws Exception {
        String pdfBase64 = Base64.getEncoder().encodeToString(
                "%PDF-1.4 test".getBytes(StandardCharsets.UTF_8));
        ProformaEmailRequest request = new ProformaEmailRequest(
                "client@example.com", "PF-2026-01", "Client", "Voici la proforma",
                "Technico", pdfBase64);
        when(authentication.getName()).thenReturn("technico@example.com");

        var response = proformaController.envoyer(request, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(emailService).envoyerProforma(
                "client@example.com", "Client", "PF-2026-01", "Voici la proforma",
                pdfBase64, "technico@example.com", "Technico");
    }

    @Test
    void envoyer_shouldRejectContentThatIsNotPdf() {
        ProformaEmailRequest request = new ProformaEmailRequest(
                "client@example.com", "PF-2026-01", "Client", "", "Technico",
                Base64.getEncoder().encodeToString("not a pdf".getBytes(StandardCharsets.UTF_8)));
        when(authentication.getName()).thenReturn("technico@example.com");

        var response = proformaController.envoyer(request, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(emailService);
    }
}
