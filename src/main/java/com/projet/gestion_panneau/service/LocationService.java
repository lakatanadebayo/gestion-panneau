package com.projet.gestion_panneau.service;

import com.projet.gestion_panneau.audit.AuditCreation;
import com.projet.gestion_panneau.dto.LocationDto;
import com.projet.gestion_panneau.dto.LocationPanneauDto;
import com.projet.gestion_panneau.entity.Client;
import com.projet.gestion_panneau.entity.Location;
import com.projet.gestion_panneau.entity.LocationPanneau;
import com.projet.gestion_panneau.entity.Panneau;
import com.projet.gestion_panneau.repository.ClientRepository;
import com.projet.gestion_panneau.repository.LocationPanneauRepository;
import com.projet.gestion_panneau.repository.LocationRepository;
import com.projet.gestion_panneau.repository.PanneauRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class LocationService {

    private final ClientRepository clientRepository;
    private final LocationRepository locationRepository;
    private final LocationPanneauRepository locationPanneauRepository;
    private final PanneauRepository panneauRepository;
    private final PanneauService panneauService;

    public Location save(LocationDto locationDto) {

        Client client = clientRepository.findById(locationDto.getIdClient()).orElseThrow(() -> new RuntimeException("Client introuvable : " + locationDto.getIdClient()));

        Location location = Location.builder()
                .dateLocation(locationDto.getDateLocation())
                .client(client)
                .montantLocation(locationDto.getMontantLocation())
                .auditCreation(new AuditCreation(LocalDateTime.now()))
                .codeUtilisateurCreation("SYSTEM")
                .isDeleted(false)
                .build();
        Location savedLocation = locationRepository.save(location);

        locationDto.getListPanneaux().forEach(detailRequest -> {

            Panneau panneau = panneauRepository.findById(detailRequest.getIdPanneau()).orElseThrow(() -> new RuntimeException("Panneau introuvable : " + detailRequest.getIdPanneau()));

            if (!panneauService.estPanneauDisponible(panneau.getId(), detailRequest.getDateDebut(), detailRequest.getDateFin())) {
                throw new RuntimeException("Le panneau " + panneau.getId() + " est déjà loué pour cette période.");
            }

            LocationPanneau detail = LocationPanneau.builder()
                    .location(savedLocation)
                    .panneau(panneau)
                    .dateDebut(detailRequest.getDateDebut())
                    .dateFin(detailRequest.getDateFin())
                    .montantLigne(detailRequest.getMontantLigne())
                    .auditCreation(new AuditCreation(LocalDateTime.now()))
                    .codeUtilisateurCreation("SYSTEM")
                    .isDeleted(false)
                    .build();

            locationPanneauRepository.save(detail);
        });

        return savedLocation;
    }

    public List<LocationDto> getAll() {

        return locationRepository.findAll()
                .stream()
                .filter(location -> !Boolean.TRUE.equals(location.getIsDeleted()))
                .map(location -> LocationDto.builder()
                        .id(location.getId())
                        .dateLocation(location.getDateLocation())
                        .idClient(location.getClient().getId())
                        .nomPrenomClient(String.format("%s %s",
                                location.getClient().getUser().getNom(),
                                location.getClient().getUser().getPrenom()))
                        .montantLocation(location.getMontantLocation())
                        .auditCreation(location.getAuditCreation())
                        .codeUtilisateurCreation(location.getCodeUtilisateurCreation())
                        .auditModification(location.getAuditModification())
                        .codeUtilisateurModification(location.getCodeUtilisateurModification())
                        .isDeleted(location.getIsDeleted())
                        .listPanneaux(
                                locationPanneauRepository
                                        .findByLocationIdLocation(location.getId())
                                        .stream()
                                        .map(locationPanneau -> LocationPanneauDto.builder()
                                                .id(locationPanneau.getId())
                                                .idLocation(locationPanneau.getLocation().getId())
                                                .idPanneau(locationPanneau.getPanneau().getId())
                                                .dateDebut(locationPanneau.getDateDebut())
                                                .dateFin(locationPanneau.getDateFin())
                                                .montantLigne(locationPanneau.getMontantLigne())
                                                .auditCreation(locationPanneau.getAuditCreation())
                                                .codeUtilisateurCreation(locationPanneau.getCodeUtilisateurCreation())
                                                .auditModification(locationPanneau.getAuditModification())
                                                .codeUtilisateurModification(locationPanneau.getCodeUtilisateurModification())
                                                .isDeleted(locationPanneau.getIsDeleted())
                                                .build())
                                        .toList()
                        )
                        .build())
                .toList();
    }

    public Optional<LocationDto> getById(UUID id) {

        return locationRepository.findById(id)
                .filter(location -> !Boolean.TRUE.equals(location.getIsDeleted()))
                .map(location -> {

                    List<LocationPanneauDto> locationPanneauDtoList =
                            locationPanneauRepository
                                    .findByLocationIdLocation(location.getId())
                                    .stream()
                                    .filter(locationPanneau ->
                                            !Boolean.TRUE.equals(locationPanneau.getIsDeleted()))
                                    .map(locationPanneau -> LocationPanneauDto.builder()
                                            .id(locationPanneau.getId())
                                            .idLocation(locationPanneau.getLocation().getId())
                                            .idPanneau(locationPanneau.getPanneau().getId())
                                            .dateDebut(locationPanneau.getDateDebut())
                                            .dateFin(locationPanneau.getDateFin())
                                            .montantLigne(locationPanneau.getMontantLigne())
                                            .auditCreation(locationPanneau.getAuditCreation())
                                            .codeUtilisateurCreation(
                                                    locationPanneau.getCodeUtilisateurCreation())
                                            .auditModification(locationPanneau.getAuditModification())
                                            .codeUtilisateurModification(
                                                    locationPanneau.getCodeUtilisateurModification())
                                            .isDeleted(locationPanneau.getIsDeleted())
                                            .build())
                                    .toList();

                    return LocationDto.builder()
                            .id(location.getId())
                            .dateLocation(location.getDateLocation())
                            .idClient(location.getClient().getId())
                            .nomPrenomClient(String.format("%s %s",
                                    location.getClient().getUser().getNom(),
                                    location.getClient().getUser().getPrenom()))
                            .montantLocation(location.getMontantLocation())
                            .auditCreation(location.getAuditCreation())
                            .codeUtilisateurCreation(location.getCodeUtilisateurCreation())
                            .auditModification(location.getAuditModification())
                            .codeUtilisateurModification(location.getCodeUtilisateurModification())
                            .isDeleted(location.getIsDeleted())
                            .listPanneaux(locationPanneauDtoList)
                            .build();
                });
    }

    @Transactional
    public void delete(UUID idLocation) {

        Location location = locationRepository.findById(idLocation)
                .orElseThrow(() -> new RuntimeException(
                        "Location panneau introuvable : " + idLocation));

        location.setIsDeleted(true);
        locationRepository.save(location);

        List<LocationPanneau> locationPanneaux =
                locationPanneauRepository.findByLocationIdLocation(idLocation);

        locationPanneaux.forEach(lp -> lp.setIsDeleted(true));

        locationPanneauRepository.saveAll(locationPanneaux);
    }
}