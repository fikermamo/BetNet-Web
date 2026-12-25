package com.realestate.presentation.dto;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(
        boolean success,
        String message,
        List<FieldErrorItem> errors,
        Instant timestamp
) {
}
