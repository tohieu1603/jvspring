package com.example.auth_service.infrastructure.security;

import com.example.auth_service.infrastructure.persistence.jpa.entity.UserJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.repository.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserJpaRepository userRepository;
    private final RolePermissionCacheWarmup rolePermissionCache;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Lấy User và Roles trong 1 query duy nhất nhờ JOIN FETCH
        UserJpaEntity user = userRepository.findByUsernameWithRoles(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        return User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities(getAuthorities(user))
                .accountExpired(!user.getAccountNonExpired())
                .accountLocked(!user.getAccountNonLocked())
                .credentialsExpired(!user.getCredentialsNonExpired())
                .disabled(!user.getEnabled())
                .build();
    }

    private Collection<? extends GrantedAuthority> getAuthorities(UserJpaEntity user) {
        return user.getRoles().stream()
                .flatMap(role -> {
                    List<GrantedAuthority> authorities = new ArrayList<>();
                    
                    // Add Role Authority
                    authorities.add(new SimpleGrantedAuthority(role.getName()));
                    
                    // Lấy permission từ Redis Cache
                    List<String> cachedPermissions = rolePermissionCache.getCachedPermissions(role.getName());
                    
                    if (cachedPermissions != null) {
                        // HIT CACHE: Không cần truy vấn DB
                        cachedPermissions.forEach(perm -> authorities.add(new SimpleGrantedAuthority(perm)));
                    } else {
                        // MISS CACHE: Lấy từ DB (Fallback)
                        role.getPermissions().forEach(perm -> authorities.add(new SimpleGrantedAuthority(perm.getName())));
                    }
                    
                    return authorities.stream();
                })
                .collect(Collectors.toSet());
    }
}
