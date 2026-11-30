package com.example.sosoi.controllers;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.sosoi.dto.request.CreateTicketRequest;
import com.example.sosoi.dto.response.TicketResponse;
import com.example.sosoi.services.TicketService;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor 
@RequestMapping("/tickets")
public class TicketController {

  private final TicketService ticketService;

  /**
   * POST /tickets
   * in:
   * - request body: ticket data
   * - use:
   * - @CreateTicketRequest DTO for request body
   * - @RequestBody annotation to bind request body to DTO
   * out:
   * - type: TicketResponse
   * - 201-Created: created ticket
   */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public TicketResponse createTicket(
      @RequestBody CreateTicketRequest createTicketRequest) {
    return ticketService.createTicket(createTicketRequest);
  }
}
