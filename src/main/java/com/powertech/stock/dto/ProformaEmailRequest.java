package com.powertech.stock.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProformaEmailRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{3,40}$") String numero,
        @Size(max = 120) String clientNom,
        @Size(max = 3000) String message,
        @Size(max = 100) String expediteurNom,
        @NotBlank @Size(max = 5_000_000) String pdfBase64
) {
}
