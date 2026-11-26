package com.projet.gestion_panneau.util;

import com.projet.gestion_panneau.entity.Pays;
import com.projet.gestion_panneau.entity.Permission;
import com.projet.gestion_panneau.entity.Role;
import com.projet.gestion_panneau.entity.User;
import com.projet.gestion_panneau.enumeration.ActionEnum;
import com.projet.gestion_panneau.enumeration.ResourceEnum;
import com.projet.gestion_panneau.repository.PaysRepository;
import com.projet.gestion_panneau.repository.PermissionRepository;
import com.projet.gestion_panneau.repository.RoleRepository;
import com.projet.gestion_panneau.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DatabaseInitializer implements CommandLineRunner {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PaysRepository paysRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username:admin}")
    private String adminUsername;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Value("${app.admin.email:admin@gestion-panneau.com}")
    private String adminEmail;

    @Override
    @Transactional
    public void run(String... args) {

        // 1. Création de toutes les permissions
        List<Permission> permissions = initializePermissions();

        // 2. Création du rôle ADMIN et attribution des permissions
        Role adminRole = initializeAdminRole(permissions);

        // 3. Création de l'utilisateur ADMIN et attribution du rôle
        initializeAdminUser(adminRole);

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

    private Role initializeAdminRole(List<Permission> permissions) {

        Role adminRole = roleRepository.findByLibelle("ADMIN")
                .orElseGet(() -> Role.builder()
                        .libelle("ADMIN")
                        .permissions(new ArrayList<>())
                        .isDeleted(false)
                        .build());

        if (adminRole.getPermissions() == null) {
            adminRole.setPermissions(new ArrayList<>());
        }

        // Ajouter toutes les permissions manquantes
        for (Permission permission : permissions) {

            boolean permissionAlreadyAssigned = adminRole.getPermissions()
                    .stream()
                    .anyMatch(existingPermission ->
                            existingPermission.getId().equals(permission.getId()));

            if (!permissionAlreadyAssigned) {
                adminRole.getPermissions().add(permission);
            }
        }

        // Sauvegarde du rôle et de ses permissions
        return roleRepository.save(adminRole);
    }

    // =========================================================
    // 3. INITIALISATION DU USER ADMIN
    // =========================================================

    private void initializeAdminUser(Role adminRole) {

        User adminUser = userRepository.findByUsername(adminUsername)
                .orElseGet(() -> createAdminUser(adminRole));

        // Si l'utilisateur ADMIN existe déjà, vérifier qu'il possède le rôle ADMIN
        if (adminUser.getRoles() == null) {
            adminUser.setRoles(new ArrayList<>());
        }

        boolean roleAlreadyAssigned = adminUser.getRoles()
                .stream()
                .anyMatch(role -> role.getId().equals(adminRole.getId()));

        if (!roleAlreadyAssigned) {
            adminUser.getRoles().add(adminRole);
        }

        userRepository.save(adminUser);
    }

    private User createAdminUser(Role adminRole) {

        Pays pays = paysRepository.findAll()
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Impossible de créer l'utilisateur ADMIN : aucun pays n'existe en base."
                ));

        return User.builder()
                .titre("Administrateur")
                .nom("ADMIN")
                .prenom("SYSTEME")
                .email(adminEmail)
                .username(adminUsername)
                .password(passwordEncoder.encode(adminPassword))
                .state("Active")
                .pays(pays)
                .roles(new ArrayList<>(List.of(adminRole)))
                .ajoutCompteClient(false)
                .ajouteCompteProprietaire(false)
                .isDeleted(false)
                .build();
    }
}