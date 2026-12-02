package com.example.sosoi.services;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.example.sosoi.dto.request.CreateTicketRequest;
import com.example.sosoi.dto.request.UpdateTicketRequest;
import com.example.sosoi.dto.response.TicketResponse;
import com.example.sosoi.entity.Profile;
import com.example.sosoi.entity.Ticket;
import com.example.sosoi.repository.ProfileRepository;
import com.example.sosoi.repository.TicketRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketService {

  private final TicketRepository ticketRepository;
  private final ProfileRepository profileRepository;

  private TicketResponse toTicketResponse(Ticket ticket) {
    return new TicketResponse(
        ticket.getShortDescription(),
        ticket.getEat(),
        ticket.getDrink(),
        ticket.getFeeling(),
        ticket.getDay(),
        ticket.getProfile().getId(),
        ticket.getId(),
        ticket.getCreatedAt(),
        ticket.getUpdatedAt(),
        ticket.getVersion());
  }

  public TicketResponse createTicket(CreateTicketRequest request) {

    // 1. Kiểm tra xem profile_id có tồn tại không? -> không thì không cho tạo
    Profile profile = profileRepository.findById(request.profileId())
        .orElseThrow(() -> new RuntimeException("Profile not found"));

    // 2. Kiểm tra xem day đã tồn tại trong profile_id chưa -> có rồi thì báo trùng

    // 3. Tạo mới Ticket từ request
    Ticket ticket = new Ticket();
    ticket.setDay(request.day());
    ticket.setFeeling(request.feeling());
    ticket.setShortDescription(request.shortDescription());
    ticket.setEat(request.eat());
    ticket.setDrink(request.drink());
    ticket.setProfile(profile);

    // 4. dùng ticketRepository.save() lại từ ticket mới vừa tạo ở bước 3

    Ticket savedTicket = ticketRepository.save(ticket);

    // 5. Trả về dạng TicketResponse từ object vừa save() (cần mapping cho đúng data)

    return toTicketResponse(savedTicket);
  }

  public TicketResponse getTicketById(UUID id) {
    // 1. Kiểm xem ticket_id có tồn tại không -> không return exception
    Ticket targetTicket = ticketRepository.findById(id)
        .orElseThrow(() -> new RuntimeException("Ticket not found"));

    // 2. Nếu có tồn tại ticket_id -> map data ticket trả về thành ticketReponse

    // 3. return về data mới vừa map ở step 2
    return toTicketResponse(targetTicket);
  }

  public List<TicketResponse> getTickets() {
    // 1. Lấy danh sách tickets trong database
    List<Ticket> tickets = ticketRepository.findAll();

    // 2. Mapping ticket thành ticketResponse
    List<TicketResponse> listOfTicket = tickets.stream()
        .map(this::toTicketResponse).toList(); // .map(ticket -> toTicketResponse(ticket)).toList();

    // 3. Return về list of TicketResponse

    return listOfTicket;
  }

  public TicketResponse updateTicket(UUID id, UpdateTicketRequest request) {

    Ticket ticket = ticketRepository.findById(id).orElseThrow(
      () -> new RuntimeException("Id is not found.")
    );

    if (!ticket.getVersion().equals(request.version())) {
      throw new RuntimeException("Version sai (chổ này anh muốn check version nè)");
    }

    ticket.setShortDescription(request.shortDescription());
    ticket.setEat(request.eat());
    ticket.setDrink(request.drink());
    ticket.setFeeling(request.feeling());
    ticket.setDay(request.day());

    Ticket savedTicket = ticketRepository.save(ticket);

    return toTicketResponse(savedTicket);
  }

  public void deleteTicket(UUID id) {
    Ticket ticket = ticketRepository.findById(id).orElseThrow(
      () -> new RuntimeException("Id không tồn tại")
    );

    ticketRepository.delete(ticket);
  }
}
