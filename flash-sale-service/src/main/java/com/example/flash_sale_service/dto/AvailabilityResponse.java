package com.example.flash_sale_service.dto;

public class AvailabilityResponse {

    private Long saleId;
    private int totalSlots;
    private int reservedSlots;
    private int remainingSlots;
    private boolean available;
    /** Human-readable reason when available=false (e.g. "Sale not active", "Outside time window"). */
    private String reason;

    private AvailabilityResponse() {}

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final AvailabilityResponse obj = new AvailabilityResponse();

        public Builder saleId(Long saleId) { obj.saleId = saleId; return this; }
        public Builder totalSlots(int totalSlots) { obj.totalSlots = totalSlots; return this; }
        public Builder reservedSlots(int reservedSlots) { obj.reservedSlots = reservedSlots; return this; }
        public Builder remainingSlots(int remainingSlots) { obj.remainingSlots = remainingSlots; return this; }
        public Builder available(boolean available) { obj.available = available; return this; }
        public Builder reason(String reason) { obj.reason = reason; return this; }
        public AvailabilityResponse build() { return obj; }
    }

    public Long getSaleId() { return saleId; }
    public int getTotalSlots() { return totalSlots; }
    public int getReservedSlots() { return reservedSlots; }
    public int getRemainingSlots() { return remainingSlots; }
    public boolean isAvailable() { return available; }
    public String getReason() { return reason; }
}
