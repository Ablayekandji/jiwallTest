package com.example.jiwalltest.identity.security;

import com.example.jiwalltest.identity.entities.UserRole;
import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Getter
public class JiwallUserDetails implements UserDetails {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final String phone;
    private final String fullName;
    private final String passwordHash;
    private final UserRole role;
    private final Long organizationId;
    private final Set<Long> projectIds;
    private final boolean enabled;

    public JiwallUserDetails(
            Long userId,
            String phone,
            String fullName,
            String passwordHash,
            UserRole role,
            Long organizationId,
            Set<Long> projectIds,
            boolean enabled
    ) {
        this.userId = userId;
        this.phone = phone;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.organizationId = organizationId;
        this.projectIds = Set.copyOf(projectIds);
        this.enabled = enabled;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    // Spring Security nomme "username" l'identifiant de connexion : ici, c'est le téléphone.
    @Override
    public String getUsername() {
        return phone;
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
        return enabled;
    }
}
