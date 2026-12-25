package com.realestate.security;

import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.RoleName;
import com.realestate.repository.user.RoleRepository;
import com.realestate.repository.user.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class MarketplaceUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public MarketplaceUserDetailsService(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        User user = userRepository.findByLoginIdentifier(identifier)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        Set<RoleName> roles = roleRepository.findRolesByUserId(user.id());
        Set<AdminPermissionCode> permissions = roleRepository.findPermissionsByUserId(user.id());
        return new AuthenticatedUser(user, roles, permissions);
    }

    public void refreshSessionPrincipal(AuthenticatedUser current,
                                        SecurityContextRepository securityContextRepository,
                                        HttpServletRequest request,
                                        HttpServletResponse response) {
        if (current == null || current.getUsername() == null) {
            return;
        }
        UserDetails reloaded = loadUserByUsername(current.getUsername());
        if (reloaded == null) {
            return;
        }
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                reloaded, null, reloaded.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
