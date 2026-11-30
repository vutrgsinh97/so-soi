package com.example.sosoi.dto.request;

import java.time.LocalDate;
import java.util.UUID;

public record CreateTicketRequest(
    String shortDescription,
    UUID profileId,
    String eat,
    String drink,
    Short feeling,
    LocalDate day) {
}