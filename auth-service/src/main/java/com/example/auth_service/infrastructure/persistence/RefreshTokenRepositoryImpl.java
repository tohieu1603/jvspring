package com.example.auth_service.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.example.auth_service.domain.model.token.RefreshToken;
import com.example.auth_service.domain.model.token.valueobject.GenerationNumber;
import com.example.auth_service.domain.model.token.valueobject.RevokedReason;
import com.example.auth_service.domain.model.token.valueobject.TokenExpiry;
import com.example.auth_service.domain.model.token.valueobject.TokenFamily;
import com.example.auth_service.domain.model.token.valueobject.TokenId;
import com.example.auth_service.domain.model.token.valueobject.TokenValue;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import com.example.auth_service.domain.repository.RefreshTokenRepository;
import com.example.auth_service.infrastructure.persistence.jpa.entity.RefreshTokenJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.entity.UserJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.repository.RefreshTokenJpaRepository;
import com.example.auth_service.infrastructure.persistence.jpa.repository.UserJpaRepository;

@Repository
public class RefreshTokenRepositoryImpl implements RefreshTokenRepository {

    private final RefreshTokenJpaRepository jpaRepository;
    private final UserJpaRepository userJpaRepository;

    public RefreshTokenRepositoryImpl(
        RefreshTokenJpaRepository jpaRepository,
        UserJpaRepository userJpaRepository
    ) {
        this.jpaRepository = jpaRepository;
        this.userJpaRepository = userJpaRepository;
    }

    @Override
    @Transactional
    public RefreshToken save(RefreshToken token) {
        UserJpaEntity userEntity = userJpaRepository.findById(token.getUserId().getValue())
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        RefreshTokenJpaEntity entity;

        if (token.getId() == null) {
            entity = RefreshTokenJpaEntity.builder()
                .token(token.getTokenValue().getValue())
                .user(userEntity)
                .expiryDate(token.getExpiry().getExpiryDate())
                .revoked(token.isRevoked())
                .revokedAt(token.getRevokedAt())
                .family(token.getFamily().getValue())
                .generation(token.getGeneration().getValue())
                .revokedReason(token.getRevokedReason() != null ? token.getRevokedReason().getValue() : null)
                .build();

            entity = jpaRepository.save(entity);
            token.setId(TokenId.of(entity.getId()));
        } else {
            entity = jpaRepository.findById(token.getId().getValue())
                .orElseThrow(() -> new IllegalArgumentException("Token not found"));

            entity.setRevoked(token.isRevoked());
            entity.setRevokedAt(token.getRevokedAt());
            entity.setRevokedReason(token.getRevokedReason() != null ? token.getRevokedReason().getValue() : null);
            entity = jpaRepository.save(entity);
        }

        return toDomain(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RefreshToken> findById(TokenId tokenId) {
        return jpaRepository.findById(tokenId.getValue())
            .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RefreshToken> findByTokenValue(TokenValue tokenValue) {
        return jpaRepository.findByToken(tokenValue.getValue())
            .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RefreshToken> findByUserId(UserId userId) {
        return jpaRepository.findByUserId(userId.getValue()).stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<RefreshToken> findValidTokensByUserId(UserId userId) {
        return jpaRepository.findValidTokensByUserId(userId.getValue(), Instant.now()).stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<RefreshToken> findByFamily(TokenFamily family) {
        return jpaRepository.findByFamily(family.getValue()).stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void delete(RefreshToken token) {
        if (token.getId() != null) {
            jpaRepository.deleteById(token.getId().getValue());
        }
    }

    @Override
    @Transactional
    public void deleteByUserId(UserId userId) {
        jpaRepository.deleteByUserId(userId.getValue());
    }

    @Override
    @Transactional
    public int deleteExpiredTokens() {
        return jpaRepository.deleteExpiredTokens(Instant.now());
    }

    @Override
    @Transactional
    public void revokeAllTokensForUser(UserId userId) {
        jpaRepository.revokeAllTokensForUser(userId.getValue(), Instant.now());
    }

    private RefreshToken toDomain(RefreshTokenJpaEntity entity) {
        return RefreshToken.reconstitute(
            TokenId.of(entity.getId()),
            TokenValue.of(entity.getToken()),
            UserId.of(entity.getUser().getId()),
            TokenExpiry.of(entity.getExpiryDate()),
            entity.getRevoked(),
            entity.getCreatedAt(),
            entity.getRevokedAt(),
            TokenFamily.of(entity.getFamily()),
            GenerationNumber.of(entity.getGeneration()),
            entity.getRevokedReason() != null ? RevokedReason.of(entity.getRevokedReason()) : null
        );
    }
}
