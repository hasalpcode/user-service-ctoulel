package com.hasalp.ctoulel_user_service.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * Changement de mot de passe depuis un compte deja connecte (ecran Profil) :
 * contrairement a PasswordResetDTO (flux "mot de passe oublie" par token
 * envoye par email), ici on verifie le mot de passe actuel plutot qu'un
 * token - l'utilisateur est deja authentifie.
 */
@Getter
@Setter
public class ChangePasswordRequestDTO {
    @NotBlank(message = "Le mot de passe actuel est obligatoire")
    private String currentPassword;

    @NotBlank(message = "Le nouveau mot de passe est obligatoire")
    private String newPassword;

    @NotBlank(message = "La confirmation du mot de passe est obligatoire")
    private String confirmPassword;
}
