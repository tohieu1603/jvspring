package com.example.catalog_service.config;

import com.example.catalog_service.infrastructure.persistence.jpa.entity.*;
import com.example.catalog_service.infrastructure.persistence.jpa.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final CategoryJpaRepository categoryRepo;
    private final AttrJpaRepository attrRepo;
    private final AttrValJpaRepository attrValRepo;
    private final ProductJpaRepository productRepo;

    @Override
    public void run(String... args) {
        if (productRepo.count() > 0) {
            log.info("[CatalogData] Data already exists, skipping initialization.");
            return;
        }
        log.info("[CatalogData] Initializing catalog sample data...");

        // ── Categories ─────────────────────────────────────────────────────────────
        CategoryJpaEntity catDienThoai = saveCategory("Điện thoại", "Điện thoại thông minh các thương hiệu", null, 1);
        CategoryJpaEntity catLaptop    = saveCategory("Laptop", "Máy tính xách tay", null, 2);
        CategoryJpaEntity catQuanAo    = saveCategory("Quần áo", "Thời trang nam nữ", null, 3);
        CategoryJpaEntity catGiay      = saveCategory("Giày dép", "Giày thể thao và thời trang", null, 4);
        CategoryJpaEntity catPhuKien   = saveCategory("Phụ kiện", "Tai nghe, đồng hồ, pin dự phòng", null, 5);
        CategoryJpaEntity catGiaDung   = saveCategory("Đồ gia dụng", "Thiết bị gia dụng thông minh", null, 6);
        CategoryJpaEntity catMyPham    = saveCategory("Mỹ phẩm", "Son môi, kem chống nắng, dưỡng da", null, 7);

        // ── Attributes ─────────────────────────────────────────────────────────────
        AttrJpaEntity attrColor   = saveAttr("color",   "Màu sắc",  "SELECT", 1);
        AttrJpaEntity attrStorage = saveAttr("storage", "Dung lượng", "SELECT", 2);
        AttrJpaEntity attrRam     = saveAttr("ram",     "RAM",       "SELECT", 3);
        AttrJpaEntity attrSsd     = saveAttr("ssd",     "Ổ cứng SSD","SELECT", 4);
        AttrJpaEntity attrSize    = saveAttr("size",    "Kích cỡ",   "SELECT", 5);
        AttrJpaEntity attrShoe    = saveAttr("shoe_size","Cỡ giày",  "SELECT", 6);

        // Color values
        AttrValJpaEntity colBlack    = saveAttrVal(attrColor, "Đen",    "#000000", 1);
        AttrValJpaEntity colWhite    = saveAttrVal(attrColor, "Trắng",  "#FFFFFF", 2);
        AttrValJpaEntity colBlue     = saveAttrVal(attrColor, "Xanh dương", "#0000FF", 3);
        AttrValJpaEntity colGray     = saveAttrVal(attrColor, "Xám",    "#808080", 4);
        AttrValJpaEntity colGold     = saveAttrVal(attrColor, "Vàng Gold", "#FFD700", 5);
        AttrValJpaEntity colPurple   = saveAttrVal(attrColor, "Tím",    "#800080", 6);
        AttrValJpaEntity colRed      = saveAttrVal(attrColor, "Đỏ",     "#FF0000", 7);
        AttrValJpaEntity colNavy     = saveAttrVal(attrColor, "Xanh navy", "#001F5B", 8);
        saveAttrVal(attrColor, "Xanh lá", "#008000", 9);

        // Storage values
        saveAttrVal(attrStorage, "128GB", null, 1); // registered but not used by current variants
        AttrValJpaEntity st256  = saveAttrVal(attrStorage, "256GB", null, 2);
        AttrValJpaEntity st512  = saveAttrVal(attrStorage, "512GB", null, 3);
        AttrValJpaEntity st1tb  = saveAttrVal(attrStorage, "1TB",   null, 4);

        // RAM values
        AttrValJpaEntity ram16 = saveAttrVal(attrRam, "16GB", null, 1);
        AttrValJpaEntity ram32 = saveAttrVal(attrRam, "32GB", null, 2);
        AttrValJpaEntity ram64 = saveAttrVal(attrRam, "64GB", null, 3);

        // SSD values
        AttrValJpaEntity ssd512  = saveAttrVal(attrSsd, "512GB SSD", null, 1);
        AttrValJpaEntity ssd1tb  = saveAttrVal(attrSsd, "1TB SSD",   null, 2);
        AttrValJpaEntity ssd2tb  = saveAttrVal(attrSsd, "2TB SSD",   null, 3);

        // Clothing sizes
        AttrValJpaEntity sizeS  = saveAttrVal(attrSize, "S",  null, 1);
        AttrValJpaEntity sizeM  = saveAttrVal(attrSize, "M",  null, 2);
        AttrValJpaEntity sizeL  = saveAttrVal(attrSize, "L",  null, 3);
        saveAttrVal(attrSize, "XL", null, 4); // registered, available for future variants

        // Shoe sizes
        AttrValJpaEntity shoe39 = saveAttrVal(attrShoe, "39", null, 1);
        AttrValJpaEntity shoe40 = saveAttrVal(attrShoe, "40", null, 2);
        AttrValJpaEntity shoe41 = saveAttrVal(attrShoe, "41", null, 3);
        AttrValJpaEntity shoe42 = saveAttrVal(attrShoe, "42", null, 4);
        AttrValJpaEntity shoe43 = saveAttrVal(attrShoe, "43", null, 5);
        saveAttrVal(attrShoe, "44", null, 6); // registered, available for future variants

        // ── ĐIỆN THOẠI ─────────────────────────────────────────────────────────────

        // iPhone 15 Pro Max
        ProductJpaEntity iphone = buildProduct(
            "iPhone 15 Pro Max",
            "iphone-15-pro-max",
            "Siêu phẩm iPhone 15 Pro Max với chip A17 Pro mạnh mẽ, màn hình Super Retina XDR 6.7 inch, " +
            "hệ thống camera ProRes 48MP chuyên nghiệp và khung titanium cao cấp.",
            catDienThoai.getId(), "Apple",
            "https://placehold.co/400x400?text=iPhone15ProMax",
            "[\"https://placehold.co/800x800?text=iPhone15ProMax-1\"," +
             "\"https://placehold.co/800x800?text=iPhone15ProMax-2\"," +
             "\"https://placehold.co/800x800?text=iPhone15ProMax-3\"," +
             "\"https://placehold.co/800x800?text=iPhone15ProMax-4\"]",
            "iPhone 15 Pro Max - Chip A17 Pro | Apple Việt Nam",
            "Mua iPhone 15 Pro Max chính hãng tại Việt Nam. Chip A17 Pro, camera 48MP, khung titanium.",
            "iphone 15 pro max, apple, điện thoại cao cấp, chip a17 pro"
        );
        addVariant(iphone, "IP15PMBLK256", bd(34990000), bd(31990000), bd(28000000), 150, "https://placehold.co/400x400?text=IP15PM-Black", bd(221), 1,
            va(attrColor, colBlack, null), va(attrStorage, st256, null));
        addVariant(iphone, "IP15PMBLK512", bd(39990000), bd(36990000), bd(33000000), 100, "https://placehold.co/400x400?text=IP15PM-Black-512", bd(221), 2,
            va(attrColor, colBlack, null), va(attrStorage, st512, null));
        addVariant(iphone, "IP15PMGLD256", bd(34990000), bd(31990000), bd(28000000), 80,  "https://placehold.co/400x400?text=IP15PM-Gold", bd(221), 3,
            va(attrColor, colGold, null), va(attrStorage, st256, null));
        productRepo.save(iphone);

        // Samsung Galaxy S24 Ultra
        ProductJpaEntity s24ultra = buildProduct(
            "Samsung Galaxy S24 Ultra",
            "samsung-galaxy-s24-ultra",
            "Samsung Galaxy S24 Ultra với bút S Pen tích hợp, màn hình Dynamic AMOLED 2X 6.8 inch, " +
            "camera 200MP đột phá và hiệu năng AI Galaxy thế hệ mới.",
            catDienThoai.getId(), "Samsung",
            "https://placehold.co/400x400?text=SamsungS24Ultra",
            "[\"https://placehold.co/800x800?text=S24Ultra-1\"," +
             "\"https://placehold.co/800x800?text=S24Ultra-2\"," +
             "\"https://placehold.co/800x800?text=S24Ultra-3\"]",
            "Samsung Galaxy S24 Ultra - Camera 200MP | S Pen",
            "Samsung Galaxy S24 Ultra chính hãng, bút S Pen tích hợp, camera 200MP, AI Galaxy.",
            "samsung s24 ultra, galaxy s24, điện thoại samsung, s pen"
        );
        addVariant(s24ultra, "S24UBLK256", bd(31990000), bd(28990000), bd(25000000), 120, "https://placehold.co/400x400?text=S24U-Black", bd(232), 1,
            va(attrColor, colBlack, null), va(attrStorage, st256, null));
        addVariant(s24ultra, "S24UGLK512", bd(36990000), bd(33990000), bd(29000000), 80,  "https://placehold.co/400x400?text=S24U-Black-512", bd(232), 2,
            va(attrColor, colBlack, null), va(attrStorage, st512, null));
        addVariant(s24ultra, "S24UPPL256", bd(31990000), bd(28990000), bd(25000000), 60,  "https://placehold.co/400x400?text=S24U-Purple", bd(232), 3,
            va(attrColor, colPurple, null), va(attrStorage, st256, null));
        productRepo.save(s24ultra);

        // Xiaomi 14 Pro
        ProductJpaEntity xiaomi14 = buildProduct(
            "Xiaomi 14 Pro",
            "xiaomi-14-pro",
            "Xiaomi 14 Pro trang bị chip Snapdragon 8 Gen 3, màn hình OLED 6.73 inch 120Hz, " +
            "hệ thống camera Leica Summilux với cảm biến 1 inch và sạc nhanh 120W.",
            catDienThoai.getId(), "Xiaomi",
            "https://placehold.co/400x400?text=Xiaomi14Pro",
            "[\"https://placehold.co/800x800?text=Xiaomi14Pro-1\"," +
             "\"https://placehold.co/800x800?text=Xiaomi14Pro-2\"," +
             "\"https://placehold.co/800x800?text=Xiaomi14Pro-3\"]",
            "Xiaomi 14 Pro - Leica Camera | Snapdragon 8 Gen 3",
            "Xiaomi 14 Pro camera Leica, chip Snapdragon 8 Gen 3, sạc nhanh 120W.",
            "xiaomi 14 pro, leica camera, snapdragon 8 gen 3, điện thoại xiaomi"
        );
        addVariant(xiaomi14, "XM14PBLK512", bd(22990000), bd(20990000), bd(17000000), 200, "https://placehold.co/400x400?text=XM14P-Black", bd(223), 1,
            va(attrColor, colBlack, null), va(attrStorage, st512, null));
        addVariant(xiaomi14, "XM14PWHT512", bd(22990000), bd(20990000), bd(17000000), 150, "https://placehold.co/400x400?text=XM14P-White", bd(223), 2,
            va(attrColor, colWhite, null), va(attrStorage, st512, null));
        addVariant(xiaomi14, "XM14PBLK1TB", bd(26990000), bd(24990000), bd(20000000), 100, "https://placehold.co/400x400?text=XM14P-Black-1TB", bd(223), 3,
            va(attrColor, colBlack, null), va(attrStorage, st1tb, null));
        productRepo.save(xiaomi14);

        // ── LAPTOP ─────────────────────────────────────────────────────────────────

        // MacBook Pro M3
        ProductJpaEntity macbookPro = buildProduct(
            "MacBook Pro M3 14 inch",
            "macbook-pro-m3-14-inch",
            "MacBook Pro 14 inch với chip Apple M3 đột phá, màn hình Liquid Retina XDR, " +
            "thời lượng pin lên đến 18 giờ và hiệu năng máy tính để bàn trong thân máy tính xách tay.",
            catLaptop.getId(), "Apple",
            "https://placehold.co/400x400?text=MacBookProM3",
            "[\"https://placehold.co/800x800?text=MacBookPro-1\"," +
             "\"https://placehold.co/800x800?text=MacBookPro-2\"," +
             "\"https://placehold.co/800x800?text=MacBookPro-3\"," +
             "\"https://placehold.co/800x800?text=MacBookPro-4\"]",
            "MacBook Pro M3 14\" - Chip M3 | Retina XDR | Apple",
            "MacBook Pro 14 inch chip M3 chính hãng Apple, màn hình Liquid Retina XDR, pin 18h.",
            "macbook pro m3, apple m3, laptop apple, macbook 14 inch"
        );
        addVariant(macbookPro, "MBP14M316512", bd(49990000), bd(45990000), bd(39000000), 50, "https://placehold.co/400x400?text=MBP-Silver-16-512", bd(1600), 1,
            va(attrRam, ram16, null), va(attrSsd, ssd512, null));
        addVariant(macbookPro, "MBP14M3161TB", bd(56990000), bd(52990000), bd(45000000), 40, "https://placehold.co/400x400?text=MBP-Silver-16-1TB", bd(1600), 2,
            va(attrRam, ram16, null), va(attrSsd, ssd1tb, null));
        addVariant(macbookPro, "MBP14M3321TB", bd(67990000), bd(62990000), bd(54000000), 30, "https://placehold.co/400x400?text=MBP-Silver-32-1TB", bd(1600), 3,
            va(attrRam, ram32, null), va(attrSsd, ssd1tb, null));
        productRepo.save(macbookPro);

        // Dell XPS 15
        ProductJpaEntity dellXps = buildProduct(
            "Dell XPS 15 OLED",
            "dell-xps-15-oled",
            "Dell XPS 15 với màn hình OLED 3.5K đẹp mắt, Intel Core i7 Gen 13, card NVIDIA RTX 4060 " +
            "và thiết kế mỏng nhẹ sang trọng cho công việc sáng tạo.",
            catLaptop.getId(), "Dell",
            "https://placehold.co/400x400?text=DellXPS15",
            "[\"https://placehold.co/800x800?text=DellXPS15-1\"," +
             "\"https://placehold.co/800x800?text=DellXPS15-2\"," +
             "\"https://placehold.co/800x800?text=DellXPS15-3\"]",
            "Dell XPS 15 OLED - Core i7 Gen13 | RTX 4060",
            "Dell XPS 15 màn hình OLED 3.5K, Core i7 Gen 13, RTX 4060, thiết kế sang trọng.",
            "dell xps 15, laptop dell, oled laptop, rtx 4060, core i7"
        );
        addVariant(dellXps, "DXPS15321TB", bd(52990000), bd(48990000), bd(42000000), 40, "https://placehold.co/400x400?text=DellXPS-32-1TB", bd(1845), 1,
            va(attrRam, ram32, null), va(attrSsd, ssd1tb, null));
        addVariant(dellXps, "DXPS15322TB", bd(62990000), bd(57990000), bd(50000000), 25, "https://placehold.co/400x400?text=DellXPS-32-2TB", bd(1845), 2,
            va(attrRam, ram32, null), va(attrSsd, ssd2tb, null));
        productRepo.save(dellXps);

        // ASUS ROG Strix
        ProductJpaEntity rogStrix = buildProduct(
            "ASUS ROG Strix G16 Gaming",
            "asus-rog-strix-g16-gaming",
            "Laptop gaming ASUS ROG Strix G16 với màn hình 165Hz FHD, AMD Ryzen 9, " +
            "card NVIDIA RTX 4070 và hệ thống tản nhiệt ROG Intelligent Cooling.",
            catLaptop.getId(), "ASUS",
            "https://placehold.co/400x400?text=ASUSROGStrix",
            "[\"https://placehold.co/800x800?text=ROGStrix-1\"," +
             "\"https://placehold.co/800x800?text=ROGStrix-2\"," +
             "\"https://placehold.co/800x800?text=ROGStrix-3\"]",
            "ASUS ROG Strix G16 - RTX 4070 | 165Hz Gaming",
            "ASUS ROG Strix G16 laptop gaming, RTX 4070, màn hình 165Hz, AMD Ryzen 9.",
            "asus rog strix, laptop gaming, rtx 4070, ryzen 9, asus gaming"
        );
        addVariant(rogStrix, "ROGST16321TB", bd(45990000), bd(41990000), bd(36000000), 60, "https://placehold.co/400x400?text=ROG-Black-32-1TB", bd(2300), 1,
            va(attrRam, ram32, null), va(attrSsd, ssd1tb, null));
        addVariant(rogStrix, "ROGST16641TB", bd(54990000), bd(49990000), bd(43000000), 35, "https://placehold.co/400x400?text=ROG-Black-64-1TB", bd(2300), 2,
            va(attrRam, ram64, null), va(attrSsd, ssd1tb, null));
        productRepo.save(rogStrix);

        // ── QUẦN ÁO ────────────────────────────────────────────────────────────────

        // Áo thun Uniqlo
        ProductJpaEntity uniqloTshirt = buildProduct(
            "Áo Thun Uniqlo AIRism Cotton",
            "ao-thun-uniqlo-airism-cotton",
            "Áo thun Uniqlo AIRism Cotton chất liệu thoáng mát, thấm hút mồ hôi tốt, phù hợp " +
            "cho khí hậu nhiệt đới Việt Nam. Thiết kế đơn giản, dễ phối đồ.",
            catQuanAo.getId(), "Uniqlo",
            "https://placehold.co/400x400?text=UniqloAirism",
            "[\"https://placehold.co/800x800?text=Uniqlo-1\"," +
             "\"https://placehold.co/800x800?text=Uniqlo-2\"," +
             "\"https://placehold.co/800x800?text=Uniqlo-3\"]",
            "Áo Thun Uniqlo AIRism Cotton - Thoáng Mát | Đủ Size",
            "Áo thun Uniqlo AIRism Cotton chính hãng, thoáng mát, đủ màu size S M L XL.",
            "áo thun uniqlo, airism, áo phông nam, uniqlo việt nam"
        );
        addVariant(uniqloTshirt, "UNQAIR-BLK-S", bd(299000), bd(249000), bd(150000), 300, "https://placehold.co/400x400?text=Uniqlo-Black-S", bd(200), 1,
            va(attrColor, colBlack, null), va(attrSize, sizeS, null));
        addVariant(uniqloTshirt, "UNQAIR-BLK-M", bd(299000), bd(249000), bd(150000), 400, "https://placehold.co/400x400?text=Uniqlo-Black-M", bd(200), 2,
            va(attrColor, colBlack, null), va(attrSize, sizeM, null));
        addVariant(uniqloTshirt, "UNQAIR-BLK-L", bd(299000), bd(249000), bd(150000), 350, "https://placehold.co/400x400?text=Uniqlo-Black-L", bd(200), 3,
            va(attrColor, colBlack, null), va(attrSize, sizeL, null));
        addVariant(uniqloTshirt, "UNQAIR-WHT-M", bd(299000), bd(249000), bd(150000), 400, "https://placehold.co/400x400?text=Uniqlo-White-M", bd(200), 4,
            va(attrColor, colWhite, null), va(attrSize, sizeM, null));
        productRepo.save(uniqloTshirt);

        // Quần jean Levi's 501
        ProductJpaEntity levisJean = buildProduct(
            "Quần Jean Levi's 501 Original",
            "quan-jean-levis-501-original",
            "Quần jean Levi's 501 Original cắt thẳng kinh điển, chất liệu denim 100% cotton " +
            "bền đẹp, phù hợp mọi phong cách từ casual đến smart casual.",
            catQuanAo.getId(), "Levi's",
            "https://placehold.co/400x400?text=Levis501",
            "[\"https://placehold.co/800x800?text=Levis-1\"," +
             "\"https://placehold.co/800x800?text=Levis-2\"," +
             "\"https://placehold.co/800x800?text=Levis-3\"]",
            "Quần Jean Levi's 501 Original - Denim Cắt Thẳng",
            "Quần jean Levi's 501 chính hãng, denim 100% cotton, cắt thẳng kinh điển.",
            "quần jean levis 501, levis, quần jean nam, denim"
        );
        addVariant(levisJean, "LV501-BLU-30", bd(1590000), bd(1390000), bd(900000), 200, "https://placehold.co/400x400?text=Levis-Blue-30", bd(600), 1,
            va(attrColor, colBlue, null), va(attrSize, sizeM, null));
        addVariant(levisJean, "LV501-BLU-32", bd(1590000), bd(1390000), bd(900000), 200, "https://placehold.co/400x400?text=Levis-Blue-32", bd(620), 2,
            va(attrColor, colBlue, null), va(attrSize, sizeL, null));
        addVariant(levisJean, "LV501-BLK-32", bd(1690000), bd(1490000), bd(950000), 150, "https://placehold.co/400x400?text=Levis-Black-32", bd(620), 3,
            va(attrColor, colBlack, null), va(attrSize, sizeL, null));
        productRepo.save(levisJean);

        // Áo khoác Nike
        ProductJpaEntity nikeJacket = buildProduct(
            "Áo Khoác Nike Tech Fleece",
            "ao-khoac-nike-tech-fleece",
            "Áo khoác Nike Tech Fleece chất liệu vải fleece cao cấp, nhẹ nhàng nhưng ấm áp, " +
            "thiết kế hiện đại phù hợp thể thao và street style.",
            catQuanAo.getId(), "Nike",
            "https://placehold.co/400x400?text=NikeTechFleece",
            "[\"https://placehold.co/800x800?text=NikeJacket-1\"," +
             "\"https://placehold.co/800x800?text=NikeJacket-2\"," +
             "\"https://placehold.co/800x800?text=NikeJacket-3\"]",
            "Áo Khoác Nike Tech Fleece - Ấm Nhẹ | Street Style",
            "Áo khoác Nike Tech Fleece chính hãng, chất fleece cao cấp, đủ màu size.",
            "áo khoác nike, tech fleece, nike việt nam, áo khoác thể thao"
        );
        addVariant(nikeJacket, "NTF-BLK-S", bd(2990000), bd(2590000), bd(1800000), 150, "https://placehold.co/400x400?text=Nike-Black-S", bd(450), 1,
            va(attrColor, colBlack, null), va(attrSize, sizeS, null));
        addVariant(nikeJacket, "NTF-BLK-M", bd(2990000), bd(2590000), bd(1800000), 200, "https://placehold.co/400x400?text=Nike-Black-M", bd(460), 2,
            va(attrColor, colBlack, null), va(attrSize, sizeM, null));
        addVariant(nikeJacket, "NTF-NVY-M", bd(2990000), bd(2590000), bd(1800000), 180, "https://placehold.co/400x400?text=Nike-Navy-M", bd(460), 3,
            va(attrColor, colNavy, null), va(attrSize, sizeM, null));
        addVariant(nikeJacket, "NTF-NVY-L", bd(2990000), bd(2590000), bd(1800000), 160, "https://placehold.co/400x400?text=Nike-Navy-L", bd(470), 4,
            va(attrColor, colNavy, null), va(attrSize, sizeL, null));
        productRepo.save(nikeJacket);

        // ── GIÀY ───────────────────────────────────────────────────────────────────

        // Nike Air Max 90
        ProductJpaEntity nikeAirMax = buildProduct(
            "Nike Air Max 90 Classic",
            "nike-air-max-90-classic",
            "Nike Air Max 90 kinh điển với đệm Air đặc trưng, thiết kế retro bất hủ. " +
            "Đế cao su bền bỉ, phù hợp vừa đi bộ vừa làm item thời trang.",
            catGiay.getId(), "Nike",
            "https://placehold.co/400x400?text=NikeAirMax90",
            "[\"https://placehold.co/800x800?text=AirMax-1\"," +
             "\"https://placehold.co/800x800?text=AirMax-2\"," +
             "\"https://placehold.co/800x800?text=AirMax-3\"]",
            "Nike Air Max 90 Classic - Đệm Air | Retro Style",
            "Nike Air Max 90 chính hãng, đệm Air đặc trưng, thiết kế kinh điển đủ cỡ.",
            "nike air max 90, giày nike, air max, sneaker nike"
        );
        addVariant(nikeAirMax, "NAM90-WHT-39", bd(3290000), bd(2890000), bd(1800000), 80, "https://placehold.co/400x400?text=AirMax-White-39", bd(350), 1,
            va(attrColor, colWhite, null), va(attrShoe, shoe39, null));
        addVariant(nikeAirMax, "NAM90-WHT-40", bd(3290000), bd(2890000), bd(1800000), 100, "https://placehold.co/400x400?text=AirMax-White-40", bd(355), 2,
            va(attrColor, colWhite, null), va(attrShoe, shoe40, null));
        addVariant(nikeAirMax, "NAM90-WHT-41", bd(3290000), bd(2890000), bd(1800000), 120, "https://placehold.co/400x400?text=AirMax-White-41", bd(360), 3,
            va(attrColor, colWhite, null), va(attrShoe, shoe41, null));
        addVariant(nikeAirMax, "NAM90-BLK-42", bd(3290000), bd(2890000), bd(1800000), 90, "https://placehold.co/400x400?text=AirMax-Black-42", bd(365), 4,
            va(attrColor, colBlack, null), va(attrShoe, shoe42, null));
        productRepo.save(nikeAirMax);

        // Adidas Ultraboost 23
        ProductJpaEntity adidasUB = buildProduct(
            "Adidas Ultraboost 23",
            "adidas-ultraboost-23",
            "Adidas Ultraboost 23 với đế BOOST mang lại cảm giác bật lên tuyệt vời, " +
            "mặt trên Primeknit+ thích ứng với chân, lý tưởng cho chạy bộ và street.",
            catGiay.getId(), "Adidas",
            "https://placehold.co/400x400?text=AdidasUB23",
            "[\"https://placehold.co/800x800?text=UB23-1\"," +
             "\"https://placehold.co/800x800?text=UB23-2\"," +
             "\"https://placehold.co/800x800?text=UB23-3\"]",
            "Adidas Ultraboost 23 - Đế BOOST | Chạy Bộ",
            "Adidas Ultraboost 23 chính hãng, đế BOOST siêu nhẹ, Primeknit, đủ cỡ.",
            "adidas ultraboost, giày adidas, ultraboost 23, giày chạy bộ"
        );
        addVariant(adidasUB, "AUB23-WHT-40", bd(3990000), bd(3490000), bd(2200000), 100, "https://placehold.co/400x400?text=UB23-White-40", bd(330), 1,
            va(attrColor, colWhite, null), va(attrShoe, shoe40, null));
        addVariant(adidasUB, "AUB23-WHT-41", bd(3990000), bd(3490000), bd(2200000), 120, "https://placehold.co/400x400?text=UB23-White-41", bd(335), 2,
            va(attrColor, colWhite, null), va(attrShoe, shoe41, null));
        addVariant(adidasUB, "AUB23-BLK-42", bd(3990000), bd(3490000), bd(2200000), 80, "https://placehold.co/400x400?text=UB23-Black-42", bd(340), 3,
            va(attrColor, colBlack, null), va(attrShoe, shoe42, null));
        addVariant(adidasUB, "AUB23-BLU-43", bd(3990000), bd(3490000), bd(2200000), 60, "https://placehold.co/400x400?text=UB23-Blue-43", bd(345), 4,
            va(attrColor, colBlue, null), va(attrShoe, shoe43, null));
        productRepo.save(adidasUB);

        // Converse Chuck Taylor
        ProductJpaEntity converse = buildProduct(
            "Converse Chuck Taylor All Star Classic",
            "converse-chuck-taylor-all-star-classic",
            "Converse Chuck Taylor All Star kinh điển với canvas cotton bền bỉ, " +
            "đế cao su vulcanized, thiết kế unisex phù hợp mọi phong cách.",
            catGiay.getId(), "Converse",
            "https://placehold.co/400x400?text=ConverseCT",
            "[\"https://placehold.co/800x800?text=Converse-1\"," +
             "\"https://placehold.co/800x800?text=Converse-2\"," +
             "\"https://placehold.co/800x800?text=Converse-3\"]",
            "Converse Chuck Taylor All Star - Canvas | Classic",
            "Converse Chuck Taylor All Star chính hãng, canvas cotton, unisex đủ cỡ.",
            "converse chuck taylor, giày converse, all star, sneaker classic"
        );
        addVariant(converse, "CONV-BLK-39", bd(1390000), bd(1190000), bd(700000), 200, "https://placehold.co/400x400?text=Converse-Black-39", bd(290), 1,
            va(attrColor, colBlack, null), va(attrShoe, shoe39, null));
        addVariant(converse, "CONV-WHT-40", bd(1390000), bd(1190000), bd(700000), 250, "https://placehold.co/400x400?text=Converse-White-40", bd(295), 2,
            va(attrColor, colWhite, null), va(attrShoe, shoe40, null));
        addVariant(converse, "CONV-RED-41", bd(1390000), bd(1190000), bd(700000), 180, "https://placehold.co/400x400?text=Converse-Red-41", bd(300), 3,
            va(attrColor, colRed, null), va(attrShoe, shoe41, null));
        addVariant(converse, "CONV-BLU-42", bd(1390000), bd(1190000), bd(700000), 150, "https://placehold.co/400x400?text=Converse-Blue-42", bd(305), 4,
            va(attrColor, colBlue, null), va(attrShoe, shoe42, null));
        productRepo.save(converse);

        // ── PHỤ KIỆN ───────────────────────────────────────────────────────────────

        // AirPods Pro 2
        ProductJpaEntity airpodsPro = buildProduct(
            "Apple AirPods Pro Gen 2",
            "apple-airpods-pro-gen-2",
            "AirPods Pro thế hệ 2 với chip H2 mạnh mẽ, khử tiếng ồn chủ động ANC cải tiến, " +
            "Transparency Mode và âm thanh không gian Personalized Spatial Audio.",
            catPhuKien.getId(), "Apple",
            "https://placehold.co/400x400?text=AirPodsPro2",
            "[\"https://placehold.co/800x800?text=AirPods-1\"," +
             "\"https://placehold.co/800x800?text=AirPods-2\"," +
             "\"https://placehold.co/800x800?text=AirPods-3\"]",
            "AirPods Pro Gen 2 - ANC | Chip H2 | Apple",
            "AirPods Pro thế hệ 2 chính hãng, chip H2, khử ồn ANC, Spatial Audio.",
            "airpods pro, airpods pro 2, tai nghe apple, anc earbuds"
        );
        addVariant(airpodsPro, "APP2-WHT", bd(6990000), bd(6290000), bd(5000000), 200, "https://placehold.co/400x400?text=AirPods-White", bd(51), 1);
        productRepo.save(airpodsPro);

        // Samsung Galaxy Watch 6
        ProductJpaEntity galaxyWatch = buildProduct(
            "Samsung Galaxy Watch 6 Classic",
            "samsung-galaxy-watch-6-classic",
            "Samsung Galaxy Watch 6 Classic với viền xoay vật lý đặc trưng, màn hình Super AMOLED " +
            "1.5 inch, theo dõi sức khỏe toàn diện và tương thích Galaxy AI.",
            catPhuKien.getId(), "Samsung",
            "https://placehold.co/400x400?text=GalaxyWatch6",
            "[\"https://placehold.co/800x800?text=Watch6-1\"," +
             "\"https://placehold.co/800x800?text=Watch6-2\"," +
             "\"https://placehold.co/800x800?text=Watch6-3\"]",
            "Samsung Galaxy Watch 6 Classic - Viền Xoay | AMOLED",
            "Samsung Galaxy Watch 6 Classic chính hãng, viền xoay vật lý, AMOLED, theo dõi sức khỏe.",
            "samsung galaxy watch 6, đồng hồ samsung, smartwatch, galaxy watch classic"
        );
        addVariant(galaxyWatch, "GW6C-BLK-43", bd(8990000), bd(7990000), bd(6500000), 120, "https://placehold.co/400x400?text=Watch6-Black-43", bd(59), 1,
            va(attrColor, colBlack, null));
        addVariant(galaxyWatch, "GW6C-SLV-43", bd(8990000), bd(7990000), bd(6500000), 80, "https://placehold.co/400x400?text=Watch6-Silver-43", bd(59), 2,
            va(attrColor, colGray, null));
        productRepo.save(galaxyWatch);

        // Anker PowerBank
        ProductJpaEntity ankerPower = buildProduct(
            "Anker PowerCore 20000mAh PD 65W",
            "anker-powercore-20000mah-pd-65w",
            "Pin dự phòng Anker PowerCore 20000mAh với sạc nhanh PD 65W, " +
            "sạc được laptop, điện thoại và thiết bị USB-C cùng lúc.",
            catPhuKien.getId(), "Anker",
            "https://placehold.co/400x400?text=AnkerPower20K",
            "[\"https://placehold.co/800x800?text=Anker-1\"," +
             "\"https://placehold.co/800x800?text=Anker-2\"," +
             "\"https://placehold.co/800x800?text=Anker-3\"]",
            "Anker PowerCore 20000mAh PD 65W - Sạc Nhanh",
            "Pin dự phòng Anker 20000mAh PD 65W, sạc nhanh laptop và điện thoại.",
            "anker powerbank, pin dự phòng, pd 65w, powercore 20000"
        );
        addVariant(ankerPower, "ANK-PWR20K-BLK", bd(990000), bd(849000), bd(550000), 300, "https://placehold.co/400x400?text=Anker-Black", bd(360), 1,
            va(attrColor, colBlack, null));
        addVariant(ankerPower, "ANK-PWR20K-WHT", bd(990000), bd(849000), bd(550000), 200, "https://placehold.co/400x400?text=Anker-White", bd(360), 2,
            va(attrColor, colWhite, null));
        productRepo.save(ankerPower);

        // ── ĐỒ GIA DỤNG ────────────────────────────────────────────────────────────

        // Nồi chiên không dầu Philips
        ProductJpaEntity airFryer = buildProduct(
            "Nồi Chiên Không Dầu Philips HD9270 7.3L",
            "noi-chien-khong-dau-philips-hd9270",
            "Nồi chiên không dầu Philips HD9270 dung tích 7.3L, công suất 2000W, " +
            "công nghệ Rapid Air giúp thức ăn giòn rụm mà không cần dầu mỡ.",
            catGiaDung.getId(), "Philips",
            "https://placehold.co/400x400?text=PhilipsAirFryer",
            "[\"https://placehold.co/800x800?text=AirFryer-1\"," +
             "\"https://placehold.co/800x800?text=AirFryer-2\"," +
             "\"https://placehold.co/800x800?text=AirFryer-3\"]",
            "Nồi Chiên Không Dầu Philips 7.3L - Rapid Air",
            "Nồi chiên không dầu Philips HD9270 7.3L, 2000W, Rapid Air, không cần dầu.",
            "nồi chiên không dầu philips, air fryer, hd9270, chiên không dầu"
        );
        addVariant(airFryer, "PHL-AF7L-BLK", bd(3490000), bd(2990000), bd(2100000), 150, "https://placehold.co/400x400?text=AirFryer-Black", bd(4800), 1,
            va(attrColor, colBlack, null));
        productRepo.save(airFryer);

        // Robot hút bụi Xiaomi
        ProductJpaEntity robotVacuum = buildProduct(
            "Robot Hút Bụi Xiaomi Robot Vacuum X20 Plus",
            "robot-hut-bui-xiaomi-x20-plus",
            "Robot hút bụi Xiaomi X20 Plus với lực hút 4000Pa, lau nhà tự động, " +
            "trạm tự làm sạch và điều khiển thông minh qua app Mi Home.",
            catGiaDung.getId(), "Xiaomi",
            "https://placehold.co/400x400?text=XiaomiRobotX20",
            "[\"https://placehold.co/800x800?text=RobotVac-1\"," +
             "\"https://placehold.co/800x800?text=RobotVac-2\"," +
             "\"https://placehold.co/800x800?text=RobotVac-3\"]",
            "Robot Hút Bụi Xiaomi X20 Plus - 4000Pa | Tự Làm Sạch",
            "Robot hút bụi Xiaomi X20 Plus, lực hút 4000Pa, tự làm sạch, điều khiển app.",
            "robot hút bụi xiaomi, xiaomi x20 plus, robot lau nhà, mi robot vacuum"
        );
        addVariant(robotVacuum, "XM-RBX20-WHT", bd(9990000), bd(8490000), bd(7000000), 80, "https://placehold.co/400x400?text=RobotVac-White", bd(3800), 1,
            va(attrColor, colWhite, null));
        productRepo.save(robotVacuum);

        // ── MỸ PHẨM ────────────────────────────────────────────────────────────────

        // Son MAC Ruby Woo
        ProductJpaEntity macLipstick = buildProduct(
            "Son MAC Retro Matte Lipstick Ruby Woo",
            "son-mac-retro-matte-ruby-woo",
            "Son MAC Retro Matte Lipstick màu Ruby Woo đỏ tươi biểu tượng của MAC, " +
            "chất matte lì lâu trôi, che phủ hoàn hảo và không khô môi.",
            catMyPham.getId(), "MAC",
            "https://placehold.co/400x400?text=MACSonRubyWoo",
            "[\"https://placehold.co/800x800?text=MAC-1\"," +
             "\"https://placehold.co/800x800?text=MAC-2\"," +
             "\"https://placehold.co/800x800?text=MAC-3\"]",
            "Son MAC Retro Matte Ruby Woo - Đỏ Tươi | MAC Việt Nam",
            "Son MAC Retro Matte Ruby Woo chính hãng, màu đỏ tươi, matte lâu trôi.",
            "son mac, ruby woo, mac cosmetics, son matte, son đỏ"
        );
        addVariant(macLipstick, "MAC-MATTE-RUBY", bd(750000), bd(650000), bd(350000), 500, "https://placehold.co/400x400?text=MAC-RubyWoo", bd(10), 1,
            va(attrColor, colRed, null));
        addVariant(macLipstick, "MAC-MATTE-MBLK", bd(750000), bd(650000), bd(350000), 300, "https://placehold.co/400x400?text=MAC-BlackCherry", bd(10), 2,
            va(attrColor, colPurple, null));
        productRepo.save(macLipstick);

        // Kem chống nắng Anessa
        ProductJpaEntity anessa = buildProduct(
            "Kem Chống Nắng Anessa Perfect UV Sunscreen SPF50+",
            "kem-chong-nang-anessa-perfect-uv-spf50",
            "Kem chống nắng Anessa Perfect UV Sunscreen SPF50+ PA++++, " +
            "kết cấu lỏng nhẹ thấm nhanh, chống nước và mồ hôi lên đến 80 phút.",
            catMyPham.getId(), "Anessa",
            "https://placehold.co/400x400?text=AnessaSPF50",
            "[\"https://placehold.co/800x800?text=Anessa-1\"," +
             "\"https://placehold.co/800x800?text=Anessa-2\"," +
             "\"https://placehold.co/800x800?text=Anessa-3\"]",
            "Kem Chống Nắng Anessa SPF50+ PA++++ | Chống Nước",
            "Kem chống nắng Anessa Perfect UV SPF50+ PA++++, chống nước, nhẹ mát.",
            "kem chống nắng anessa, anessa spf50, chống nắng nhật, pa++++"
        );
        addVariant(anessa, "ANES-UV60ML", bd(520000), bd(469000), bd(280000), 400, "https://placehold.co/400x400?text=Anessa-60ml", bd(90), 1);
        addVariant(anessa, "ANES-UV90ML", bd(680000), bd(620000), bd(370000), 300, "https://placehold.co/400x400?text=Anessa-90ml", bd(130), 2);
        productRepo.save(anessa);

        log.info("[CatalogData] Initialization completed: {} categories, {} products saved.",
                 categoryRepo.count(), productRepo.count());
    }

    // ── Helpers ────────────────────────────────────────────────────────────────────

    private CategoryJpaEntity saveCategory(String name, String desc, Long parentId, int sortOrder) {
        return categoryRepo.findByName(name).orElseGet(() -> {
            CategoryJpaEntity e = CategoryJpaEntity.builder()
                    .name(name)
                    .description(desc)
                    .parentId(parentId)
                    .active(true)
                    .sortOrder(sortOrder)
                    .build();
            return categoryRepo.save(e);
        });
    }

    private AttrJpaEntity saveAttr(String code, String name, String type, int sortOrder) {
        return attrRepo.findByCode(code).orElseGet(() -> {
            AttrJpaEntity e = AttrJpaEntity.builder()
                    .code(code)
                    .name(name)
                    .type(type)
                    .sortOrder(sortOrder)
                    .build();
            return attrRepo.save(e);
        });
    }

    private AttrValJpaEntity saveAttrVal(AttrJpaEntity attr, String val, String code, int sortOrder) {
        // Check by listing existing values for this attr
        return attrValRepo.findByAttrId(attr.getId()).stream()
                .filter(v -> v.getVal().equals(val))
                .findFirst()
                .orElseGet(() -> {
                    AttrValJpaEntity v = AttrValJpaEntity.builder()
                            .attr(attr)
                            .val(val)
                            .code(code)
                            .sortOrder(sortOrder)
                            .build();
                    return attrValRepo.save(v);
                });
    }

    private ProductJpaEntity buildProduct(
            String name, String slug, String desc, Long catId, String brand,
            String thumb, String images,
            String metaTitle, String metaDesc, String metaKw) {
        return ProductJpaEntity.builder()
                .name(name)
                .slug(slug)
                .desc(desc)
                .catId(catId)
                .brand(brand)
                .thumb(thumb)
                .images(images)
                .metaTitle(metaTitle)
                .metaDescription(metaDesc)
                .metaKeywords(metaKw)
                .status("ACTIVE")
                .createdBy(1L)
                .build();
    }

    @SafeVarargs
    private void addVariant(ProductJpaEntity product, String sku, BigDecimal price,
                             BigDecimal salePrice, BigDecimal cost, int qty,
                             String img, BigDecimal weight, int sortOrder,
                             VariantAttrJpaEntity... attrs) {
        VariantJpaEntity v = VariantJpaEntity.builder()
                .sku(sku)
                .price(price)
                .salePrice(salePrice)
                .cost(cost)
                .qty(qty)
                .img(img)
                .weight(weight)
                .status("ACTIVE")
                .sortOrder(sortOrder)
                .build();
        for (VariantAttrJpaEntity a : attrs) {
            v.addAttr(a);
        }
        product.addVariant(v);
    }

    // Overload without attrs (for products with single variant)
    private void addVariant(ProductJpaEntity product, String sku, BigDecimal price,
                             BigDecimal salePrice, BigDecimal cost, int qty,
                             String img, BigDecimal weight, int sortOrder) {
        addVariant(product, sku, price, salePrice, cost, qty, img, weight, sortOrder,
                   new VariantAttrJpaEntity[0]);
    }

    private VariantAttrJpaEntity va(AttrJpaEntity attr, AttrValJpaEntity attrVal, String valText) {
        return VariantAttrJpaEntity.builder()
                .attr(attr)
                .attrVal(attrVal)
                .valText(valText)
                .build();
    }

    private BigDecimal bd(long value) {
        return BigDecimal.valueOf(value);
    }
}
