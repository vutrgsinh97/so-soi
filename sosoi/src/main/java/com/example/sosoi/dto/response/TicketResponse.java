package com.example.sosoi.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record TicketResponse(

    // Group A: có sẵn trong CreateTicketRequest
    String shortDescription,
    String eat,
    String drink,
    Short feeling,
    LocalDate day,
    UUID profileId,

    // Group B: khôngc có trong request
    UUID id,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Integer version) {
}
