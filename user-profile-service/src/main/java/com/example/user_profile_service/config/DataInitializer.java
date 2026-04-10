package com.example.user_profile_service.config;

import com.example.user_profile_service.entity.AddressJpaEntity;
import com.example.user_profile_service.entity.UserProfileJpaEntity;
import com.example.user_profile_service.repository.AddressRepository;
import com.example.user_profile_service.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserProfileRepository profileRepo;
    private final AddressRepository addressRepo;

    @Override
    public void run(String... args) {
        if (profileRepo.count() > 0) {
            log.info("[UserProfileData] Data already exists, skipping initialization.");
            return;
        }
        log.info("[UserProfileData] Initializing user profile sample data...");

        // userId=1 → admin (from auth-service)
        UserProfileJpaEntity admin = saveProfile(
            1L, "Nguyễn", "Văn Admin",
            "0901234567",
            LocalDate.of(1985, 3, 15),
            "MALE",
            "https://placehold.co/200x200?text=Admin",
            "Quản trị viên hệ thống thương mại điện tử."
        );
        saveAddress(admin.getUserId(),
            "HOME", "Nguyễn Văn Admin", "0901234567",
            "123 Nguyễn Huệ", "Bến Nghé", "Quận 1", "Hồ Chí Minh", "700000", true);
        saveAddress(admin.getUserId(),
            "WORK", "Nguyễn Văn Admin", "0901234567",
            "456 Lê Lợi", "Bến Thành", "Quận 1", "Hồ Chí Minh", "700000", false);

        // userId=2 → manager
        UserProfileJpaEntity manager = saveProfile(
            2L, "Trần", "Thị Manager",
            "0912345678",
            LocalDate.of(1990, 7, 22),
            "FEMALE",
            "https://placehold.co/200x200?text=Manager",
            "Quản lý vận hành sàn thương mại điện tử."
        );
        saveAddress(manager.getUserId(),
            "HOME", "Trần Thị Manager", "0912345678",
            "78 Hoàn Kiếm", "Hàng Trống", "Hoàn Kiếm", "Hà Nội", "100000", true);

        // userId=3 → user
        UserProfileJpaEntity user = saveProfile(
            3L, "Lê", "Văn User",
            "0923456789",
            LocalDate.of(1995, 11, 5),
            "MALE",
            "https://placehold.co/200x200?text=User",
            "Khách hàng thân thiết của cửa hàng."
        );
        saveAddress(user.getUserId(),
            "HOME", "Lê Văn User", "0923456789",
            "25 Bạch Đằng", "Thạch Thang", "Hải Châu", "Đà Nẵng", "550000", true);

        // userId=4 → testuser1
        UserProfileJpaEntity tu1 = saveProfile(
            4L, "Phạm", "Thị Lan",
            "0934567890",
            LocalDate.of(1993, 4, 18),
            "FEMALE",
            "https://placehold.co/200x200?text=PhamLan",
            null
        );
        saveAddress(tu1.getUserId(),
            "HOME", "Phạm Thị Lan", "0934567890",
            "12 Trần Phú", "Vĩnh Ninh", "Thành phố Huế", "Thừa Thiên Huế", "530000", true);

        // userId=5 → testuser2
        UserProfileJpaEntity tu2 = saveProfile(
            5L, "Hoàng", "Minh Tuấn",
            "0945678901",
            LocalDate.of(1988, 9, 30),
            "MALE",
            "https://placehold.co/200x200?text=HoangTuan",
            null
        );
        saveAddress(tu2.getUserId(),
            "HOME", "Hoàng Minh Tuấn", "0945678901",
            "67 Lê Văn Lương", "Nhân Chính", "Thanh Xuân", "Hà Nội", "100000", true);
        saveAddress(tu2.getUserId(),
            "WORK", "Hoàng Minh Tuấn", "0945678901",
            "101 Nguyễn Chí Thanh", "Láng Thượng", "Đống Đa", "Hà Nội", "100000", false);

        // userId=6 → testuser3
        UserProfileJpaEntity tu3 = saveProfile(
            6L, "Vũ", "Thị Hương",
            "0956789012",
            LocalDate.of(1997, 2, 14),
            "FEMALE",
            "https://placehold.co/200x200?text=VuHuong",
            null
        );
        saveAddress(tu3.getUserId(),
            "HOME", "Vũ Thị Hương", "0956789012",
            "33 Hùng Vương", "An Hải Bắc", "Sơn Trà", "Đà Nẵng", "550000", true);

        // userId=7 → testuser4
        UserProfileJpaEntity tu4 = saveProfile(
            7L, "Đặng", "Văn Hùng",
            "0967890123",
            LocalDate.of(1992, 6, 8),
            "MALE",
            "https://placehold.co/200x200?text=DangHung",
            null
        );
        saveAddress(tu4.getUserId(),
            "HOME", "Đặng Văn Hùng", "0967890123",
            "55 Võ Thị Sáu", "Phường 6", "Quận 3", "Hồ Chí Minh", "700000", true);

        // userId=8 → testuser5
        UserProfileJpaEntity tu5 = saveProfile(
            8L, "Ngô", "Thị Bích Ngọc",
            "0978901234",
            LocalDate.of(1996, 12, 25),
            "FEMALE",
            "https://placehold.co/200x200?text=NgoBichNgoc",
            null
        );
        saveAddress(tu5.getUserId(),
            "HOME", "Ngô Thị Bích Ngọc", "0978901234",
            "89 Đinh Tiên Hoàng", "Đa Kao", "Quận 1", "Hồ Chí Minh", "700000", true);

        log.info("[UserProfileData] Initialized {} profiles, {} addresses.",
                 profileRepo.count(), addressRepo.count());
    }

    private UserProfileJpaEntity saveProfile(Long userId, String firstName, String lastName,
                                              String phone, LocalDate birthDate, String gender,
                                              String avatarUrl, String bio) {
        return profileRepo.findByUserId(userId).orElseGet(() -> {
            UserProfileJpaEntity e = UserProfileJpaEntity.builder()
                    .userId(userId)
                    .firstName(firstName)
                    .lastName(lastName)
                    .phone(phone)
                    .birthDate(birthDate)
                    .gender(gender)
                    .avatarUrl(avatarUrl)
                    .bio(bio)
                    .build();
            return profileRepo.save(e);
        });
    }

    private void saveAddress(Long userId, String label, String recipientName, String phone,
                              String street, String ward, String district, String city,
                              String postalCode, boolean isDefault) {
        boolean exists = !addressRepo.findByUserId(userId).isEmpty()
                && addressRepo.findByUserId(userId).stream()
                              .anyMatch(a -> a.getStreet().equals(street));
        if (!exists) {
            AddressJpaEntity e = AddressJpaEntity.builder()
                    .userId(userId)
                    .label(label)
                    .recipientName(recipientName)
                    .phone(phone)
                    .street(street)
                    .ward(ward)
                    .district(district)
                    .city(city)
                    .country("Vietnam")
                    .postalCode(postalCode)
                    .isDefault(isDefault)
                    .build();
            addressRepo.save(e);
        }
    }
}
