package com.projet.gestion_panneau.configuration;

import com.projet.gestion_panneau.entity.Role;
import com.projet.gestion_panneau.entity.RolePermission;
import com.projet.gestion_panneau.entity.User;
import com.projet.gestion_panneau.entity.UserRole;
import com.projet.gestion_panneau.repository.RolePermissionRepository;
import com.projet.gestion_panneau.repository.UserRepository;
import com.projet.gestion_panneau.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service("customUserDetailsService")
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        User user = userRepository.findByUsername(username)
                .filter(u -> !Boolean.TRUE.equals(u.getIsDeleted()))
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Utilisateur introuvable"
                        )
                );

        // 1. Récupération des rôles
        Collection<GrantedAuthority> roles =
                getRoleAuthorities(user);

        // 2. Récupération des permissions
        Collection<GrantedAuthority> permissions =
                getPermissionAuthorities(user);

        // 3. Création du UserDetails avec les deux collections
        return new CustomUserDetails(
                user,
                roles,
                permissions
        );
    }

    /**
     * Récupère uniquement les rôles actifs de l'utilisateur.
     */
    private Collection<GrantedAuthority> getRoleAuthorities(User user) {

        List<UserRole> userRoles =
                userRoleRepository.findUserRoleByUserId(user.getId());

        Set<GrantedAuthority> authorities = new LinkedHashSet<>();

        userRoles.stream()
                .filter(userRole ->
                        !Boolean.TRUE.equals(userRole.getIsDeleted()))
                .map(UserRole::getRole)
                .filter(Objects::nonNull)
                .filter(role ->
                        !Boolean.TRUE.equals(role.getIsDeleted()))
                .map(Role::getLibelle)
                .filter(Objects::nonNull)
                .filter(libelle -> !libelle.isBlank())
                .map(libelle ->
                        new SimpleGrantedAuthority(
                                libelle.startsWith("ROLE_")
                                        ? libelle
                                        : "ROLE_" + libelle
                        )
                )
                .forEach(authorities::add);

        return List.copyOf(authorities);
    }

    /**
     * Récupère uniquement les permissions actives de l'utilisateur.
     */
    private Collection<GrantedAuthority> getPermissionAuthorities(
            User user) {

        List<UserRole> userRoles =
                userRoleRepository.findUserRoleByUserId(user.getId());

        // Récupération des rôles actifs et non supprimés
        List<UUID> roleIds = userRoles.stream()
                .filter(userRole ->
                        !Boolean.TRUE.equals(userRole.getIsDeleted()))
                .map(UserRole::getRole)
                .filter(Objects::nonNull)
                .filter(role ->
                        !Boolean.TRUE.equals(role.getIsDeleted()))
                .map(Role::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Set<GrantedAuthority> authorities = new LinkedHashSet<>();

        if (roleIds.isEmpty()) {
            return List.of();
        }

        // Récupération des permissions associées aux rôles
        List<RolePermission> rolePermissions =
                rolePermissionRepository
                        .findRolePermissionByRoleIdIn(roleIds);

        rolePermissions.stream()
                .filter(rolePermission ->
                        !Boolean.TRUE.equals(
                                rolePermission.getIsDeleted()))
                .map(RolePermission::getPermission)
                .filter(Objects::nonNull)
                .filter(permission ->
                        !Boolean.TRUE.equals(
                                permission.getIsDeleted()))
                .filter(permission ->
                        permission.getResource() != null
                                && permission.getAction() != null)
                .map(permission ->
                        new SimpleGrantedAuthority(
                                permission.getResource().name()
                                        + "_"
                                        + permission.getAction().name()
                        )
                )
                .forEach(authorities::add);

        return List.copyOf(authorities);
    }
}