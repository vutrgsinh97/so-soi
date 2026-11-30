package com.example.sosoi.services;

import org.springframework.stereotype.Service;

import com.example.sosoi.dto.request.CreateTicketRequest;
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

  
  public TicketResponse createTicket(CreateTicketRequest request) {

    // 1. Kiểm tra xem profile_id có tồn tại không? -> không thì không cho tạo
    Profile profile = profileRepository.findById(request.profileId())
        .orElseThrow(() -> new RuntimeException("Profile not found")); // TODO ngày 11: Kiểm profile thuộc account đang login

    // 2. Kiểm tra xem day đã tồn tại trong profile_id chưa -> có rồi thì báo trùng // TODO ngày 5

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
    TicketResponse ticketResponse = new  TicketResponse(
      savedTicket.getShortDescription(),
      savedTicket.getEat(),
      savedTicket.getDrink(),
      savedTicket.getFeeling(),
      savedTicket.getDay(),
      savedTicket.getProfile().getId(),
      savedTicket.getId(),
      savedTicket.getCreatedAt(),
      savedTicket.getUpdatedAt(),
      savedTicket.getVersion()
    );


    return ticketResponse;
  }
}
