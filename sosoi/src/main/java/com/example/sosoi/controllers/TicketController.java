package com.example.sosoi.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.sosoi.common.ApiResponse;
import com.example.sosoi.dto.request.CreateTicketRequest;
import com.example.sosoi.dto.response.TicketResponse;
import com.example.sosoi.services.TicketService;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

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
   * - type: ResponseEntity<ApiResponse<TicketResponse>>
   * - 201-Created: created ticket
   */
  @PostMapping
  public ResponseEntity<ApiResponse<TicketResponse>> createTicket(
      @RequestBody CreateTicketRequest createTicketRequest) {

    TicketResponse ticket = ticketService.createTicket(createTicketRequest);

    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(HttpStatus.CREATED, ticket));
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
  public ResponseEntity<ApiResponse<TicketResponse>> getTicketById(@PathVariable UUID id) {
    TicketResponse ticket = ticketService.getTicketById(id);
    return ResponseEntity.ok(ApiResponse.success(ticket));
  }

  @GetMapping
  public ResponseEntity<ApiResponse<List<TicketResponse>>> getTickets() {
    List<TicketResponse> tickets = ticketService.getTickets();
    return ResponseEntity.ok(ApiResponse.success(tickets));
  }
}
