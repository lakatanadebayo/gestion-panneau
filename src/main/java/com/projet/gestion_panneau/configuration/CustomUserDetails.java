package com.projet.gestion_panneau.configuration;

import com.projet.gestion_panneau.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Getter
public class CustomUserDetails implements UserDetails {

    private final User user;

    private final Collection<? extends GrantedAuthority> roles;

    private final Collection<? extends GrantedAuthority> permissions;

    public CustomUserDetails(
            User user,
            Collection<? extends GrantedAuthority> roles,
            Collection<? extends GrantedAuthority> permissions) {

        this.user = user;
        this.roles = roles;
        this.permissions = permissions;
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {

        Set<GrantedAuthority> authorities = new LinkedHashSet<>();

        authorities.addAll(roles);
        authorities.addAll(permissions);

        return List.copyOf(authorities);
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return "Active".equalsIgnoreCase(user.getState()) && !Boolean.TRUE.equals(user.getIsDeleted());
    }

    public Collection<? extends GrantedAuthority> getRoles() {
        return roles;
    }

    public Collection<? extends GrantedAuthority> getPermissions() {
        return permissions;
    }
}
