package com.example.flash_sale_service.dto;

public class ParticipateResponse {

    private Long saleId;
    private Long userId;
    private boolean success;
    private int remainingSlots;
    private String message;

    private ParticipateResponse() {}

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final ParticipateResponse obj = new ParticipateResponse();

        public Builder saleId(Long saleId) { obj.saleId = saleId; return this; }
        public Builder userId(Long userId) { obj.userId = userId; return this; }
        public Builder success(boolean success) { obj.success = success; return this; }
        public Builder remainingSlots(int remainingSlots) { obj.remainingSlots = remainingSlots; return this; }
        public Builder message(String message) { obj.message = message; return this; }
        public ParticipateResponse build() { return obj; }
    }

    public Long getSaleId() { return saleId; }
    public Long getUserId() { return userId; }
    public boolean isSuccess() { return success; }
    public int getRemainingSlots() { return remainingSlots; }
    public String getMessage() { return message; }
}
