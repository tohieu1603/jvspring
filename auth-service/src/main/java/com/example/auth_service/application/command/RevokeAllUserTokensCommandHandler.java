package com.example.auth_service.application.command;

import com.example.auth_service.application.common.CommandHandler;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import com.example.auth_service.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles the "revoke all tokens" nuclear option.
 *
 * Strategy: increment User.tokenVersion in the DB.
 * Every subsequent JWT validation checks that the token's embedded tokenVersion
 * matches the user's current version; a mismatch means the token was issued
 * before the revocation and is therefore rejected.
 *
 * This approach requires no per-token bookkeeping; a single DB write invalidates
 * an unlimited number of previously issued tokens instantly.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RevokeAllUserTokensCommandHandler implements CommandHandler<RevokeAllUserTokensCommand, Void> {

    private final UserRepository userRepository;

    @Override
    @Transactional
    public Void handle(RevokeAllUserTokensCommand command) {
        UserId userId = UserId.of(command.getUserId());

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException(
                "User not found: " + command.getUserId()));

        // Increment version — all JWTs carrying the old version become invalid
        user.incrementTokenVersion();
        userRepository.save(user);

        log.info("Revoked all tokens for user {} (reason: {}). New tokenVersion={}",
            command.getUserId(), command.getReason(), user.getTokenVersion());

        return null;
    }
}
