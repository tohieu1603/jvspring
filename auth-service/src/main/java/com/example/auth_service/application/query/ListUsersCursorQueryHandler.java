package com.example.auth_service.application.query;

import com.example.auth_service.application.common.QueryHandler;
import com.example.auth_service.application.dto.UserDTO;
import com.microservices.common.dto.CursorPage;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Cursor-based pagination handler for listing users.
 * <p>
 * Repository returns {@code size + 1} items so we can decide hasNext cheaply:
 *  - if we got {@code size + 1} → there is another page; drop the last item, return its id as cursor
 *  - otherwise → last page; nextCursor = null
 */
@Service
public class ListUsersCursorQueryHandler
    implements QueryHandler<ListUsersCursorQuery, CursorPage<UserDTO>> {

    /** Page-size safety bounds. */
    private static final int MIN_SIZE = 1;
    private static final int MAX_SIZE = 100;
    private static final int DEFAULT_SIZE = 20;

    private final UserRepository userRepository;

    public ListUsersCursorQueryHandler(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public CursorPage<UserDTO> handle(ListUsersCursorQuery query) {
        int size = clamp(query.getSize());
        List<User> fetched = userRepository.findAfterCursor(query.getCursor(), size);

        boolean hasNext = fetched.size() > size;
        List<User> pageItems = hasNext ? fetched.subList(0, size) : fetched;

        List<UserDTO> items = pageItems.stream()
            .map(this::toLightDTO)
            .collect(Collectors.toList());

        Long nextCursor = hasNext
            ? pageItems.get(pageItems.size() - 1).getId().getValue()
            : null;

        return CursorPage.<UserDTO>builder()
            .items(items)
            .nextCursor(nextCursor)
            .hasNext(hasNext)
            .size(items.size())
            .build();
    }

    /**
     * Lightweight DTO — CỐ Ý không include roles/permissions để tránh N+1.
     * User.roleIds là @ManyToMany LAZY; chạm vào sẽ trigger 1 query per user.
     * Nếu cần roles trong list view: dùng GET /api/auth/user/{id} (eager fetch) hoặc
     * thêm JOIN FETCH vào UserJpaRepository.findAfterCursor với 2-step pattern.
     */
    private UserDTO toLightDTO(User user) {
        return UserDTO.builder()
            .id(user.getId().getValue())
            .username(user.getUsername().getValue())
            .email(user.getEmail().getValue())
            .firstName(user.getPersonName().getFirstName())
            .lastName(user.getPersonName().getLastName())
            .enabled(user.getAccountStatus().isEnabled())
            .accountNonExpired(user.getAccountStatus().isAccountNonExpired())
            .accountNonLocked(user.getAccountStatus().isAccountNonLocked())
            .credentialsNonExpired(user.getAccountStatus().isCredentialsNonExpired())
            .createdAt(user.getCreatedAt())
            .updatedAt(user.getUpdatedAt())
            .lastLogin(user.getAccountStatus().getLastLogin())
            .build();
    }

    private int clamp(int size) {
        if (size <= 0) return DEFAULT_SIZE;
        if (size < MIN_SIZE) return MIN_SIZE;
        if (size > MAX_SIZE) return MAX_SIZE;
        return size;
    }
}
