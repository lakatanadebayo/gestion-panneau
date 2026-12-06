package com.projet.gestion_panneau.controller;

import com.projet.gestion_panneau.entity.Proprietaire;
import com.projet.gestion_panneau.repository.ProprietaireRepository;
import com.projet.gestion_panneau.util.UserId;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/proprietaire")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ProprietaireController {

    private final ProprietaireRepository proprietaireRepository;

    @PreAuthorize("hasAuthority('PROPRIETAIRE_WRITE')")
    @PostMapping( "/save")
    public ResponseEntity<?> save(@Valid @RequestBody Proprietaire proprietaire) throws IOException {

        Optional<Proprietaire> optionalProprietaire = proprietaireRepository.findByUserId(proprietaire.getUser().getId());

        if(!optionalProprietaire.isPresent()){
            Proprietaire tempProprietaire = Proprietaire.builder()
                    .user(proprietaire.getUser())
                    .isDeleted(false)
                    .build();
            Proprietaire savedProprietaire = proprietaireRepository.save(tempProprietaire);
            return new ResponseEntity<>(savedProprietaire, HttpStatus.OK);
        }
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body("Propriétaire introuvable.");
    }

    @PreAuthorize("hasAuthority('PROPRIETAIRE_WRITE')")
    @PatchMapping("/update/{id}")
    public ResponseEntity<Proprietaire> changerEtatClient(@PathVariable UUID id) {

        Proprietaire proprietaire = proprietaireRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Proprietaire introuvable."
                ));

        // Inverser l'état du client
        proprietaire.setState("Active".equalsIgnoreCase(proprietaire.getState()) ? "Inactive" : "Active");

        Proprietaire savedProprietaire = proprietaireRepository.save(proprietaire);

        return ResponseEntity.ok(savedProprietaire);
    }

    @PreAuthorize("hasAuthority('PROPRIETAIRE_READ')")
    @GetMapping("/all")
    public ResponseEntity<?> findAll(){
        List<Proprietaire> proprietaires = proprietaireRepository.findAll()
                .stream()
                .filter(proprietaire -> !proprietaire.getIsDeleted())
                .toList();
        return ResponseEntity.ok(proprietaires);
    }

    @PreAuthorize("hasAuthority('PROPRIETAIRE_READ')")
    @GetMapping("/{id}")
    public ResponseEntity<?> findById(@PathVariable("id") UUID id){
        Optional<Proprietaire> proprietaire = proprietaireRepository.findById(id);
        if(proprietaire.isPresent()){
            return new ResponseEntity<>(proprietaire.get(), HttpStatus.OK);
        }
        return ResponseEntity.notFound().build();
    }

    @PreAuthorize("hasAuthority('PROPRIETAIRE_READ')")
    @PostMapping("/findbyuser")
    public ResponseEntity<?> findByuser(@Valid @RequestBody UserId userId){
        Optional<Proprietaire> proprietaire = proprietaireRepository.findByUserId(userId.getUserId());
        if(proprietaire.isPresent()){
            return new ResponseEntity<>(proprietaire.get(), HttpStatus.OK);
        }
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("status", 404, "message", "Utilisateur sans compte propriétaire"));
    }

    @PreAuthorize("hasAuthority('PROPRIETAIRE_DELETE')")
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> update(@PathVariable("id")UUID id){
        Optional<Proprietaire> proprietaire = proprietaireRepository.findById(id);
        if(proprietaire.isPresent()){
            proprietaire.get().setIsDeleted(true);
            proprietaireRepository.save(proprietaire.get());
            return new ResponseEntity<>("Proprietaire :"+id+" supprimé avec succès", HttpStatus.OK);
        }
        return new ResponseEntity<>("Echec suppression proprietaire : "+id, HttpStatus.OK);
    }
}
