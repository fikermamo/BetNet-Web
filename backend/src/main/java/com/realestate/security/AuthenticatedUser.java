package com.realestate.security;

import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.RoleName;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class AuthenticatedUser implements UserDetails {

    private final UUID userId;
    private final String username;
    private final String fullName;
    private final String passwordHash;
    private final AccountStatus accountStatus;
    private final Set<RoleName> roles;
    private final Set<AdminPermissionCode> permissions;
    private final Set<GrantedAuthority> authorities;

    public AuthenticatedUser(User user,
                             Set<RoleName> roles,
                             Set<AdminPermissionCode> permissions) {
        this.userId = user.id();
        this.username = user.email() != null ? user.email() : user.phone();
        this.fullName = user.fullName();
        this.passwordHash = user.passwordHash();
        this.accountStatus = user.accountStatus();
        this.roles = Set.copyOf(roles);
        this.permissions = Set.copyOf(permissions);

        Set<GrantedAuthority> granted = new HashSet<>();
        for (RoleName role : roles) {
            granted.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
        }
        for (AdminPermissionCode permission : permissions) {
            granted.add(new SimpleGrantedAuthority("PERM_" + permission.name()));
        }
        this.authorities = Set.copyOf(granted);
    }

    public UUID getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public Set<RoleName> getRoles() {
        return roles;
    }

    public Set<AdminPermissionCode> getPermissions() {
        return permissions;
    }

    public boolean hasPermission(AdminPermissionCode code) {
        return permissions.contains(code);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountStatus != AccountStatus.SUSPENDED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return accountStatus == AccountStatus.ACTIVE;
    }
}
