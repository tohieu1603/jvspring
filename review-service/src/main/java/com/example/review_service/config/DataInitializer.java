package com.example.review_service.config;

import com.example.review_service.entity.ReviewJpaEntity;
import com.example.review_service.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final ReviewRepository reviewRepo;

    @Override
    public void run(String... args) {
        if (reviewRepo.count() > 0) {
            log.info("[ReviewData] Data already exists, skipping initialization.");
            return;
        }
        log.info("[ReviewData] Initializing review sample data...");

        // ── iPhone 15 Pro Max (productId="1") ──────────────────────────────────
        save("1", 3L, 5,
             "Xứng đáng từng đồng!",
             "Dùng được 2 tuần rồi, máy mượt vô cùng, chip A17 Pro nhanh hơn hẳn máy cũ. " +
             "Camera chụp đêm cực kỳ ấn tượng, màu sắc trung thực. Pin cũng khá hơn thế hệ trước.",
             "APPROVED");

        save("1", 4L, 4,
             "Màn hình đẹp, camera xuất sắc",
             "Màn hình hiển thị rất đẹp, chụp ảnh chất lượng cao. Giá hơi cao nhưng xứng đáng " +
             "với những gì bạn nhận được. Chỉ tiếc pin chưa đủ cho ngày dài.",
             "APPROVED");

        save("1", 5L, 3,
             "Tốt nhưng giá quá cao",
             "Máy chất lượng không thể phủ nhận, nhưng giá 35 triệu là hơi cao so với mức sống. " +
             "Android cùng tầm giá cấu hình mạnh hơn nhiều. Mua vì hệ sinh thái Apple thôi.",
             "APPROVED");

        // ── Samsung Galaxy S24 Ultra (productId="2") ────────────────────────────
        save("2", 6L, 5,
             "Bút S Pen là điểm cộng tuyệt vời",
             "Camera 200MP chụp ảnh cực nét, zoom 100x vẫn nhìn rõ. Bút S Pen tiện lợi cho " +
             "việc ghi chú và vẽ phác thảo. Galaxy AI hỗ trợ rất nhiều trong công việc hàng ngày.",
             "APPROVED");

        save("2", 7L, 4,
             "Flagship đỉnh của Samsung",
             "Thiết kế sang trọng, màn hình AMOLED 2X sắc nét. Pin khỏe, sạc nhanh tiện lợi. " +
             "Hơi nặng so với tay nhỏ nhưng dùng quen rồi thì ổn.",
             "APPROVED");

        // ── Xiaomi 14 Pro (productId="3") ───────────────────────────────────────
        save("3", 8L, 5,
             "Camera Leica vượt mọi kỳ vọng",
             "Sạc 120W siêu nhanh, đầy pin trong 20 phút! Camera Leica cho màu ảnh rất đặc trưng " +
             "và nghệ thuật. Màn hình OLED sắc nét, độ sáng cao. Giá tầm trung cao nhưng rất đáng.",
             "APPROVED");

        // ── MacBook Pro M3 (productId="4") ──────────────────────────────────────
        save("4", 3L, 5,
             "Laptop tốt nhất tôi từng dùng",
             "Chip M3 mạnh mẽ đến mức tôi chạy Final Cut Pro render 4K mà máy vẫn mát. " +
             "Pin 18 tiếng là thật, mình thường dùng được cả ngày không cắm sạc. " +
             "Màn hình Liquid Retina XDR xuất sắc cho công việc sáng tạo.",
             "APPROVED");

        save("4", 5L, 4,
             "Hiệu năng tốt, giá khá cao",
             "Hiệu năng M3 vượt trội, máy chạy mát và yên tĩnh. Nhưng 50 triệu là số tiền không nhỏ. " +
             "Cổng kết nối ít, cần thêm hub. Bàn phím gõ rất êm và chính xác.",
             "APPROVED");

        // ── Áo thun Uniqlo (productId="7") ──────────────────────────────────────
        save("7", 6L, 5,
             "Chất vải tốt, thoáng mát",
             "Mình mua 3 cái mặc hàng ngày. Vải AIRism thoáng mát ngay cả khi trời nóng 38 độ. " +
             "Áo không nhăn sau khi giặt, màu không phai. Rất đáng tiền.",
             "APPROVED");

        save("7", 4L, 4,
             "Đúng chất Uniqlo",
             "Form áo vừa vặn, chất vải mềm mịn. Mặc cả ngày vẫn không bí. " +
             "Chỉ tiếc size hơi nhỏ so với người dáng to, nên lấy lên 1 size.",
             "APPROVED");

        // ── Nike Air Max 90 (productId="9") ─────────────────────────────────────
        save("9", 7L, 5,
             "Kinh điển không bao giờ lỗi mốt",
             "Đôi Air Max 90 thứ 3 của mình. Đế Air êm chân cả ngày đứng. " +
             "Thiết kế retro phối với nhiều trang phục khác nhau. Hàng chính hãng, uy tín.",
             "APPROVED");

        save("9", 8L, 3,
             "Ổn nhưng phải break-in",
             "Lần đầu đi hơi cứng, cần khoảng 1 tuần để mềm dần. Sau đó rất êm. " +
             "Màu trắng dễ bẩn, cần bảo quản cẩn thận.",
             "APPROVED");

        // ── Adidas Ultraboost 23 (productId="10") ───────────────────────────────
        save("10", 5L, 5,
             "Đế BOOST là đẳng cấp",
             "Chạy 10km mà chân không mỏi nhờ đế BOOST. Mặt trên Primeknit ôm chân rất vừa. " +
             "Giá có hơi cao nhưng độ bền và thoải mái xứng đáng đầu tư.",
             "APPROVED");

        // ── AirPods Pro 2 (productId="12") ──────────────────────────────────────
        save("12", 3L, 5,
             "ANC tốt nhất thị trường",
             "Khử tiếng ồn ANC ở mức không tưởng, ngồi quán cà phê ồn mà không nghe gì bên ngoài. " +
             "Âm thanh trong trẻo, bass vừa phải. Kết nối với iPhone cực kỳ liền mạch.",
             "APPROVED");

        // ── Philips Air Fryer (productId="16") ──────────────────────────────────
        save("16", 7L, 5,
             "Cả nhà đều thích",
             "Chiên gà, khoai tây, chả giò đều giòn rụm mà không cần dầu. " +
             "Dung tích 7.3L đủ cho gia đình 4-5 người. Dễ vệ sinh, khay có thể bỏ vào máy rửa bát.",
             "APPROVED");

        save("16", 4L, 4,
             "Tiện lợi nhưng tốn điện",
             "Nấu ăn nhanh hơn, tiện lợi cho bữa tối bận rộn. Nhưng mỗi lần dùng 2000W " +
             "nên hóa đơn điện tăng khá nhiều. Tổng thể vẫn hài lòng.",
             "APPROVED");

        // ── Son MAC Ruby Woo (productId="18") ───────────────────────────────────
        save("18", 6L, 5,
             "Màu đỏ biểu tượng, không thể sai",
             "Ruby Woo là màu son kinh điển nhất của MAC. Chất matte lâu trôi thật sự, " +
             "ăn sáng xong vẫn còn màu. Không khô môi nếu dưỡng ẩm trước khi tô.",
             "APPROVED");

        save("18", 8L, 4,
             "Đẹp nhưng cần dưỡng ẩm",
             "Màu đỏ cực chuẩn, lên môi rất đẹp. Nhưng môi bình thường khô thì cần thoa son dưỡng trước. " +
             "Mùi thơm nhẹ đặc trưng của MAC. Đóng gói cao cấp.",
             "APPROVED");

        // ── Kem chống nắng Anessa (productId="19") ──────────────────────────────
        save("19", 5L, 5,
             "Sản phẩm không thể thiếu",
             "Dùng Anessa mấy năm rồi, không kem nào thay thế được. Thấm nhanh, không nhờn rít, " +
             "không trắng da giả. Chống nước rất tốt khi bơi hay đổ mồ hôi nhiều.",
             "APPROVED");

        save("19", 4L, 1,
             "Kích ứng da mình",
             "Bôi vào bị đỏ và ngứa ngay. Có thể do da mình nhạy cảm với một số thành phần. " +
             "Sản phẩm được đánh giá cao nhưng không hợp với da mình. Trả hàng được hỗ trợ nhiệt tình.",
             "APPROVED");

        log.info("[ReviewData] Initialized {} reviews.", reviewRepo.count());
    }

    private void save(String productId, Long userId, int rating,
                       String title, String comment, String status) {
        if (!reviewRepo.existsByProductIdAndUserId(productId, userId)) {
            ReviewJpaEntity e = ReviewJpaEntity.builder()
                    .productId(productId)
                    .userId(userId)
                    .rating(rating)
                    .title(title)
                    .comment(comment)
                    .status(status)
                    .build();
            reviewRepo.save(e);
        }
    }
}
