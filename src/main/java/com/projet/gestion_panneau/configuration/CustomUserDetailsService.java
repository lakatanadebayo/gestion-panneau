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

import java.util.List;
import java.util.stream.Stream;

@Service("customUserDetailsService")
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;
	private final UserRoleRepository userRoleRepository;
	private final RolePermissionRepository rolePermissionRepository;

	@Transactional(readOnly = true)
	@Override
	public UserDetails loadUserByUsername(String username)
			throws UsernameNotFoundException {

		User user = userRepository.findByUsername(username)
				.orElseThrow(() ->
						new UsernameNotFoundException("Username not found")
				);

		return new org.springframework.security.core.userdetails.User(
				user.getUsername(),
				user.getPassword(),
				"Active".equalsIgnoreCase(user.getState()),
				true,
				true,
				true,
				getGrantedAuthorities(user)
		);
	}

	private List<GrantedAuthority> getGrantedAuthorities(User user) {

		List<UserRole> userRoles = userRoleRepository.findUserRoleByUserId(user.getId());

		return userRoles.stream()

				// Exclure les associations UserRole supprimées
				.filter(userRole -> !Boolean.TRUE.equals(userRole.getIsDeleted()))

				// Récupérer le rôle associé
				.map(UserRole::getRole)

				// Exclure les rôles supprimés
				.filter(role -> !Boolean.TRUE.equals(role.getIsDeleted()))

				.flatMap(role -> {

					List<RolePermission> rolePermissions = rolePermissionRepository.findRolePermissionByRoleId(role.getId());

					// Autorité associée au rôle
					Stream<GrantedAuthority> roleAuthority = Stream.of(new SimpleGrantedAuthority("ROLE_" + role.getLibelle()));

					// Autorités associées aux permissions
					Stream<GrantedAuthority> permissionAuthorities =
							rolePermissions.stream()
									.filter(rolePermission -> !Boolean.TRUE.equals(rolePermission.getIsDeleted()))
									.map(RolePermission::getPermission)
									.filter(permission -> !Boolean.TRUE.equals(permission.getIsDeleted()))
									.map(permission -> new SimpleGrantedAuthority(permission.getResource().name() + "_" + permission.getAction().name()));

					return Stream.concat(roleAuthority, permissionAuthorities);
				})

				// Éviter les doublons d'autorités
				.distinct()
				.toList();
	}
}
