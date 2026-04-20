package com.example.user_profile_service.service;

import com.example.user_profile_service.dto.AddressDTO;
import com.example.user_profile_service.dto.AddressRequest;
import com.example.user_profile_service.dto.UpdateProfileRequest;
import com.example.user_profile_service.dto.UserProfileDTO;
import com.example.user_profile_service.entity.AddressJpaEntity;
import com.example.user_profile_service.entity.UserProfileJpaEntity;
import com.example.user_profile_service.exception.AddressNotFoundException;
import com.example.user_profile_service.exception.ProfileNotFoundException;
import com.example.user_profile_service.repository.AddressRepository;
import com.example.user_profile_service.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserProfileApplicationService {

    private final UserProfileRepository profileRepository;
    private final AddressRepository addressRepository;

    @Transactional
    public UserProfileDTO getOrCreateProfile(Long userId) {
        UserProfileJpaEntity profile = profileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    log.debug("Creating new profile for userId={}", userId);
                    UserProfileJpaEntity newProfile = UserProfileJpaEntity.builder()
                            .userId(userId)
                            .build();
                    return profileRepository.save(newProfile);
                });
        return toDto(profile);
    }

    @Transactional
    public UserProfileDTO updateProfile(Long userId, UpdateProfileRequest req) {
        UserProfileJpaEntity profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ProfileNotFoundException(userId));

        profile.setFirstName(req.getFirstName());
        profile.setLastName(req.getLastName());
        profile.setPhone(req.getPhone());
        profile.setBirthDate(req.getBirthDate());
        profile.setGender(req.getGender());
        profile.setAvatarUrl(req.getAvatarUrl());
        profile.setBio(req.getBio());

        return toDto(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<AddressDTO> getAddresses(Long userId) {
        return addressRepository.findByUserId(userId).stream()
                .map(this::toAddressDto)
                .toList();
    }

    @Transactional
    public AddressDTO addAddress(Long userId, AddressRequest req) {
        AddressJpaEntity address = AddressJpaEntity.builder()
                .userId(userId)
                .label(req.getLabel() != null ? req.getLabel() : "HOME")
                .recipientName(req.getRecipientName())
                .phone(req.getPhone())
                .street(req.getStreet())
                .ward(req.getWard())
                .district(req.getDistrict())
                .city(req.getCity())
                .country(req.getCountry() != null ? req.getCountry() : "Vietnam")
                .postalCode(req.getPostalCode())
                .isDefault(false)
                .build();
        return toAddressDto(addressRepository.save(address));
    }

    @Transactional
    public AddressDTO updateAddress(Long userId, Long addressId, AddressRequest req) {
        AddressJpaEntity address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new AddressNotFoundException(addressId));

        address.setLabel(req.getLabel() != null ? req.getLabel() : address.getLabel());
        address.setRecipientName(req.getRecipientName());
        address.setPhone(req.getPhone());
        address.setStreet(req.getStreet());
        address.setWard(req.getWard());
        address.setDistrict(req.getDistrict());
        address.setCity(req.getCity());
        if (req.getCountry() != null) {
            address.setCountry(req.getCountry());
        }
        address.setPostalCode(req.getPostalCode());

        return toAddressDto(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        AddressJpaEntity address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new AddressNotFoundException(addressId));
        addressRepository.delete(address);
    }

    @Transactional
    public AddressDTO setDefaultAddress(Long userId, Long addressId) {
        AddressJpaEntity address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new AddressNotFoundException(addressId));

        addressRepository.clearDefaultForUser(userId);
        address.setDefault(true);
        return toAddressDto(addressRepository.save(address));
    }

    @Transactional(readOnly = true)
    public AddressDTO getDefaultAddress(Long userId) {
        return addressRepository.findByUserIdAndIsDefaultTrue(userId)
                .map(this::toAddressDto)
                .orElseThrow(() -> new AddressNotFoundException("No default address found for userId: " + userId));
    }

    /**
     * Internal lookup for service-to-service calls (order-service khi tạo đơn).
     * Verify ownership bằng userId param để tránh order-service vô tình lấy address của user khác.
     */
    @Transactional(readOnly = true)
    public AddressDTO getAddressByIdInternal(Long userId, Long addressId) {
        AddressJpaEntity address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new AddressNotFoundException(addressId));
        return toAddressDto(address);
    }

    private UserProfileDTO toDto(UserProfileJpaEntity e) {
        return UserProfileDTO.builder()
                .id(e.getId())
                .userId(e.getUserId())
                .firstName(e.getFirstName())
                .lastName(e.getLastName())
                .phone(e.getPhone())
                .birthDate(e.getBirthDate())
                .gender(e.getGender())
                .avatarUrl(e.getAvatarUrl())
                .bio(e.getBio())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private AddressDTO toAddressDto(AddressJpaEntity e) {
        return AddressDTO.builder()
                .id(e.getId())
                .userId(e.getUserId())
                .label(e.getLabel())
                .recipientName(e.getRecipientName())
                .phone(e.getPhone())
                .street(e.getStreet())
                .ward(e.getWard())
                .district(e.getDistrict())
                .city(e.getCity())
                .country(e.getCountry())
                .postalCode(e.getPostalCode())
                .isDefault(e.isDefault())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}
