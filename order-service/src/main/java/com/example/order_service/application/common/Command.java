package com.example.order_service.application.common;

/**
 * Marker interface cho Commands (write operations).
 * Command = ý định thay đổi state của hệ thống.
 *
 * @param <R> kết quả trả về sau khi command thực thi xong
 */
public interface Command<R> {
}
