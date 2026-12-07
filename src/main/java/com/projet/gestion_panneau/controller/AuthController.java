package com.projet.gestion_panneau.controller;

import com.projet.gestion_panneau.configuration.CustomUserDetails;
import com.projet.gestion_panneau.configuration.JwtService;
import com.projet.gestion_panneau.dto.UserDto;
import com.projet.gestion_panneau.entity.User;
import com.projet.gestion_panneau.util.LoginRequest;
import com.projet.gestion_panneau.util.LoginResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {

        String username = request.getUsername().trim();

        // 1. Authentification
        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                username,
                                request.getPassword()
                        )
                );

        // 2. Récupération du principal authentifié
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        User user = userDetails.getUser();

        // 3. Génération du JWT
        String token = jwtService.generateToken(userDetails);

        // 4. Récupération des autorités
        List<String> authorities = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        // 5. Construction de la réponse
        LoginResponse response = LoginResponse.builder()
                .token(token)
                .username(userDetails.getUsername())
                .authorities(authorities)
                .userDto(userToUserDto(user))
                .build();

        return ResponseEntity.ok(response);
    }

    private UserDto userToUserDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .titre(user.getTitre())
                .nom(user.getNom())
                .prenom(user.getPrenom())
                .dateNaissance(user.getDateNaissance())
                .adresse(user.getAdresse())
                .idPays(user.getPays() != null ? user.getPays().getId() : null)
                .ville(user.getVille())
                .codePostal(user.getCodePostal())
                .email(user.getEmail())
                .telephone(user.getTelephone())
                .username(user.getUsername())
                .photo(user.getPhoto())
                .state(user.getState())
                .isDeleted(user.getIsDeleted())
                .ajoutCompteClient(user.getAjoutCompteClient())
                .ajouteCompteProprietaire(user.getAjouteCompteProprietaire())
                .build();
    }

}