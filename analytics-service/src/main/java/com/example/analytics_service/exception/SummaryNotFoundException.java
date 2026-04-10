package com.example.analytics_service.exception;

import java.time.LocalDate;

public class SummaryNotFoundException extends RuntimeException {

    public SummaryNotFoundException(LocalDate date) {
        super("No daily summary found for date: " + date);
    }
}
