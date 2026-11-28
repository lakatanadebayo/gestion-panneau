package com.projet.gestion_panneau.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projet.gestion_panneau.audit.AuditCreation;
import com.projet.gestion_panneau.entity.*;
import com.projet.gestion_panneau.enumeration.ActionEnum;
import com.projet.gestion_panneau.enumeration.ResourceEnum;
import com.projet.gestion_panneau.repository.*;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DatabaseInitializer implements CommandLineRunner {

    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PaysRepository paysRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    @Value("${app.admin.username:admin}")
    private String adminUsername;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Value("${app.admin.email:admin@gestion-panneau.com}")
    private String adminEmail;

    @Override
    @Transactional
    public void run(String... args) {

        // 1. Chargement des pays
        initializePays();

        // 2. Création de toutes les permissions
        List<Permission> permissions = initializePermissions();

        // 3. Création du rôle ADMIN et attribution des permissions
        Role adminRole = initializeAdminRole(permissions);

        // 4. Création de l'utilisateur ADMIN et attribution du rôle
        initializeAdminUser();

    }

    // =========================================================
    // 1. INITIALISATION DES PERMISSIONS
    // =========================================================

    private List<Permission> initializePermissions() {

        List<Permission> permissions = new ArrayList<>();

        for (ResourceEnum resource : ResourceEnum.values()) {

            for (ActionEnum action : ActionEnum.values()) {

                Permission permission = permissionRepository
                        .findByResourceAndAction(resource, action)
                        .orElseGet(() -> createPermission(resource, action));

                permissions.add(permission);
            }
        }

        return permissions;
    }

    private Permission createPermission(ResourceEnum resource, ActionEnum action) {

        Permission permission = Permission.builder()
                .resource(resource)
                .action(action)
                .libelle(generatePermissionLabel(resource, action))
                .isDeleted(false)
                .build();

        return permissionRepository.save(permission);
    }

    private String generatePermissionLabel(ResourceEnum resource, ActionEnum action) {

        String resourceLabel = switch (resource) {
            case CLIENT -> "clients";
            case LOCATION -> "locations de panneau";
            case LOCATION_PANNEAU -> "détails d'une location";
            case PANNEAU -> "panneaux";
            case PAYS -> "pays";
            case PERMISSION -> "permissions";
            case PROPRIETAIRE -> "propriétaires de panneau";
            case ROLE -> "rôles";
            case ROLE_PERMISSION -> "permissions d'un rôle";
            case USER -> "utilisateurs";
            case USER_ROLE -> "rôles d'un utilisateur";
        };

        String actionLabel = switch (action) {
            case READ -> "Lecture des " + resourceLabel;
            case WRITE -> "Création ou modification des " + resourceLabel;
            case DELETE -> "Suppression des " + resourceLabel;
        };

        return actionLabel;
    }

    // =========================================================
    // 2. INITIALISATION DU ROLE ADMIN
    // =========================================================

    // =========================================================
// 2. INITIALISATION DU ROLE ADMIN
// =========================================================

    private Role initializeAdminRole(List<Permission> permissions) {

        // 1. Récupérer ou créer le rôle ADMIN
        Role adminRole = roleRepository.findByLibelle("ADMIN")
                .orElseGet(() -> Role.builder()
                        .libelle("ADMIN")
                        .isDeleted(false)
                        .build());

        // 2. S'assurer que le rôle est actif
        adminRole.setIsDeleted(false);

        // 3. Enregistrer le rôle avant les associations
        adminRole = roleRepository.save(adminRole);

        // 4. Parcourir les permissions disponibles
        for (Permission permission : permissions) {

            // Rechercher l'association existante
            RolePermission rolePermission = rolePermissionRepository
                    .findByRoleIdAndPermissionId(adminRole.getId(), permission.getId())
                    .orElse(null);

            if (rolePermission == null) {

                // 5. Créer une nouvelle association Role-Permission
                rolePermission = RolePermission.builder()
                        .role(adminRole)
                        .permission(permission)
                        .isDeleted(false)
                        .build();

            } else {

                // 6. Réactiver l'association si elle est supprimée logiquement
                rolePermission.setIsDeleted(false);

                // Garantir la cohérence des relations
                rolePermission.setRole(adminRole);
                rolePermission.setPermission(permission);
            }

            // 7. Enregistrer l'association dans la table role_permission
            rolePermissionRepository.save(rolePermission);
        }

        return adminRole;
    }

    // =========================================================
    // 3. INITIALISATION DU USER ADMIN
    // =========================================================

    private void initializeAdminUser() {

        // 1. Récupérer le rôle ADMIN
        Role adminRole = roleRepository.findByLibelle("ADMIN")
                .orElseThrow(() -> new IllegalStateException(
                        "Impossible de créer l'utilisateur ADMIN : rôle ADMIN introuvable."
                ));

        // 2. Vérifier si l'administrateur existe déjà
        if (userRepository.findByUsername(adminUsername).isPresent()) {
            System.out.println("L'utilisateur ADMIN existe déjà.");
            return;
        }

        // 3. Récupérer le pays par défaut
        Pays pays = paysRepository.findByNom("Bénin")
                .orElseThrow(() -> new IllegalStateException(
                        "Impossible de créer l'utilisateur ADMIN : aucun pays n'existe en base."
                ));

        // 4. Construire l'utilisateur ADMIN
        User admin = User.builder()
                .username(adminUsername)
                .password(passwordEncoder.encode(adminPassword))
                .nom("Administrateur")
                .prenom("Système")
                .email("admin@gestion-panneau.com")
                .pays(pays)
                .auditCreation(new AuditCreation(LocalDateTime.now()))
                .ajoutCompteClient(false)
                .ajouteCompteProprietaire(false)
                .state("Active")
                .isDeleted(false)
                .build();

        // 5. Enregistrer l'utilisateur AVANT son association
        admin = userRepository.save(admin);

        // 6. Construire l'association UserRole
        UserRole userRole = UserRole.builder()
                .user(admin)
                .role(adminRole)
                .isDeleted(false)
                .build();

        // 7. Enregistrer l'association
        userRoleRepository.save(userRole);
        System.out.println("Utilisateur ADMIN créé avec succès.");
    }

    private void initializePays() {

        // Vérifier si les pays ont déjà été chargés
        if (paysRepository.count() > 0) {
            System.out.println("Les pays sont déjà présents en base.");
            return;
        }

        try {

            ClassPathResource resource = new ClassPathResource("static/pays.json");

            try (InputStream inputStream = resource.getInputStream()) {
                List<Pays> paysList = objectMapper.readValue(inputStream, new TypeReference<List<Pays>>() {});

                paysList.forEach(pays -> {pays.setIsDeleted(false);});

                paysRepository.saveAll(paysList);

                System.out.println(paysList.size() + " pays chargés avec succès.");
            }
        } catch (Exception e) {
            throw new IllegalStateException("Erreur lors du chargement du fichier pays.json", e);
        }
    }
}