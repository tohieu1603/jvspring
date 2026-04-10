package com.example.payment_service.infrastructure.sepay;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;

/**
 * Tạo QR thanh toán SePay (VietQR) cho chuyển khoản ngân hàng.
 * URL: https://qr.sepay.vn/img?acc=...&bank=...&amount=...&des=...
 */
@Service
public class SepayQrService {

    @Value("${sepay.bank-code}")
    private String bankCode;

    @Value("${sepay.bank-account}")
    private String bankAccount;

    @Value("${sepay.account-name}")
    private String accountName;

    @Value("${sepay.qr-base-url}")
    private String qrBaseUrl;

    /**
     * Tạo URL QR code SePay cho thanh toán đơn hàng.
     *
     * @param orderId mã đơn hàng (nội dung chuyển khoản)
     * @param amount  số tiền VND
     * @return URL ảnh QR code
     */
    public String generateQrUrl(String orderId, BigDecimal amount) {
        return UriComponentsBuilder.fromHttpUrl(qrBaseUrl)
                .queryParam("acc", bankAccount)
                .queryParam("bank", bankCode)
                .queryParam("amount", amount.longValue())
                .queryParam("des", orderId)
                .build()
                .toUriString();
    }

    public String getBankCode() { return bankCode; }
    public String getBankAccount() { return bankAccount; }
    public String getAccountName() { return accountName; }
}
