package com.example.shipping_service.dto;

import jakarta.validation.constraints.NotBlank;

public class UpdateStatusRequest {

    @NotBlank
    private String status;

    private String notes;

    public UpdateStatusRequest() {}

    public String getStatus() { return status; }
    public String getNotes() { return notes; }

    public void setStatus(String status) { this.status = status; }
    public void setNotes(String notes) { this.notes = notes; }
}
