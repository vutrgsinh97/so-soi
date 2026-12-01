package com.example.sosoi.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.sosoi.dto.request.CreateTicketRequest;
import com.example.sosoi.dto.response.TicketResponse;
import com.example.sosoi.services.TicketService;

import java.util.UUID;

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

  /**
   * Có gì: đang có Id từ @PathVariable
   * Trả về gì: Trả về là 1 Ticket nhưng có dạng là TicketResponse
   * Thiếu gì: nếu không có tờ đó thì báo là NOT_FOUND (vì chưa tính tới việc
   * authenticate)
   * 
   * @param id
   * @return
   */
  @GetMapping("/{id}")
  public TicketResponse getTicketById(@PathVariable UUID id) {
    return ticketService.getTicketById(id);
  }
}
