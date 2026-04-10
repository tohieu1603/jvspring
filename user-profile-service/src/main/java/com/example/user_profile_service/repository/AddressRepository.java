package com.example.user_profile_service.repository;

import com.example.user_profile_service.entity.AddressJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<AddressJpaEntity, Long> {

    List<AddressJpaEntity> findByUserId(Long userId);

    Optional<AddressJpaEntity> findByIdAndUserId(Long id, Long userId);

    Optional<AddressJpaEntity> findByUserIdAndIsDefaultTrue(Long userId);

    @Transactional
    @Modifying
    @Query("UPDATE AddressJpaEntity a SET a.isDefault = false WHERE a.userId = :userId")
    void clearDefaultForUser(Long userId);
}
