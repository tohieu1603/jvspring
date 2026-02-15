package com.example.auth_service.config;

import com.example.auth_service.infrastructure.persistence.jpa.entity.*;
import com.example.auth_service.infrastructure.persistence.jpa.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final PermissionJpaRepository permissionRepository;
    private final RoleJpaRepository roleRepository;
    private final UserJpaRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        log.info("Initializing database with sample data...");

        // Create Permissions
        PermissionJpaEntity userRead = createPermission("USER_READ", "USER", "READ", "Permission to read user data");
        PermissionJpaEntity userWrite = createPermission("USER_WRITE", "USER", "WRITE", "Permission to create/update user data");
        PermissionJpaEntity userDelete = createPermission("USER_DELETE", "USER", "DELETE", "Permission to delete user data");

        PermissionJpaEntity productRead = createPermission("PRODUCT_READ", "PRODUCT", "READ", "Permission to read product data");
        PermissionJpaEntity productWrite = createPermission("PRODUCT_WRITE", "PRODUCT", "WRITE", "Permission to create/update product data");
        PermissionJpaEntity productDelete = createPermission("PRODUCT_DELETE", "PRODUCT", "DELETE", "Permission to delete product data");

        PermissionJpaEntity orderRead = createPermission("ORDER_READ", "ORDER", "READ", "Permission to read order data");
        PermissionJpaEntity orderWrite = createPermission("ORDER_WRITE", "ORDER", "WRITE", "Permission to create/update order data");
        PermissionJpaEntity orderDelete = createPermission("ORDER_DELETE", "ORDER", "DELETE", "Permission to delete order data");

        log.info("Created {} permissions", permissionRepository.count());

        // Create Roles
        RoleJpaEntity roleUser = createRole("ROLE_USER", "Standard user role", Set.of(
                productRead, orderRead
        ));

        RoleJpaEntity roleManager = createRole("ROLE_MANAGER", "Manager role with extended permissions", Set.of(
                userRead, productRead, productWrite, orderRead, orderWrite
        ));

        RoleJpaEntity roleAdmin = createRole("ROLE_ADMIN", "Administrator role with full access", Set.of(
                userRead, userWrite, userDelete,
                productRead, productWrite, productDelete,
                orderRead, orderWrite, orderDelete
        ));

        log.info("Created {} roles", roleRepository.count());

        // Create Users
        createUser("admin", "admin123", "admin@example.com", "Admin", "User", Set.of(roleAdmin));
        createUser("manager", "manager123", "manager@example.com", "Manager", "User", Set.of(roleManager));
        createUser("user", "user123", "user@example.com", "Normal", "User", Set.of(roleUser));

        log.info("Created {} users", userRepository.count());
        log.info("Database initialization completed successfully!");
        log.info("==================================================");
        log.info("Sample Credentials:");
        log.info("Admin    - username: admin    password: admin123");
        log.info("Manager  - username: manager  password: manager123");
        log.info("User     - username: user     password: user123");
        log.info("==================================================");
    }

    private PermissionJpaEntity createPermission(String name, String resource, String action, String description) {
        return permissionRepository.findByName(name).orElseGet(() -> {
            PermissionJpaEntity permission = PermissionJpaEntity.builder()
                    .name(name)
                    .resource(resource)
                    .action(action)
                    .description(description)
                    .build();
            return permissionRepository.save(permission);
        });
    }

    private RoleJpaEntity createRole(String name, String description, Set<PermissionJpaEntity> permissions) {
        return roleRepository.findByName(name).orElseGet(() -> {
            RoleJpaEntity role = RoleJpaEntity.builder()
                    .name(name)
                    .description(description)
                    .permissions(permissions)
                    .build();
            return roleRepository.save(role);
        });
    }

    private UserJpaEntity createUser(String username, String password, String email, String firstName, String lastName, Set<RoleJpaEntity> roles) {
        return userRepository.findByUsername(username).orElseGet(() -> {
            UserJpaEntity user = UserJpaEntity.builder()
                    .username(username)
                    .password(passwordEncoder.encode(password))
                    .email(email)
                    .firstName(firstName)
                    .lastName(lastName)
                    .enabled(true)
                    .accountNonExpired(true)
                    .accountNonLocked(true)
                    .credentialsNonExpired(true)
                    .roles(roles)
                    .build();
            return userRepository.save(user);
        });
    }
}
