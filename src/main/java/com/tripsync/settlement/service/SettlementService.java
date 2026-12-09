package com.tripsync.settlement.service;

import com.tripsync.settlement.dto.CreateSettlementRequest;
import com.tripsync.settlement.dto.SettlementResponse;
import com.tripsync.settlement.entity.Settlement;
import com.tripsync.settlement.repository.SettlementRepository;
import com.tripsync.trip.entity.Trip;
import com.tripsync.trip.repository.TripMemberRepository;
import com.tripsync.trip.repository.TripRepository;
import com.tripsync.user.entity.User;
import com.tripsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SettlementService {
    private final SettlementRepository settlementRepository;
    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final UserRepository userRepository;

    @Transactional
    public Settlement createSettlement(
            Long tripId,
            Long payerId,
            CreateSettlementRequest request
    ){
        if (payerId.equals(request.payeeId())){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Payer and payee cannot be same user");
        }
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"Trip not found"));

        if (!tripMemberRepository.existsByTrip_IdAndUser_Id(tripId,payerId)){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You are not a member of this trip");
        }
        if (!tripMemberRepository.existsByTrip_IdAndUser_Id(tripId,request.payeeId())){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Payee is not a member of this trip");
        }
        User payer = userRepository.findById(payerId)
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"Payer not found"));
        User payee = userRepository.findById(request.payeeId())
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"Payee not found"));

        Settlement settlement = new Settlement();
        settlement.setTrip(trip);
        settlement.setPayer(payer);
        settlement.setPayee(payee);
        settlement.setAmount(request.amount());
        settlement.setNote(request.note());
        settlement.setSettleAt(LocalDateTime.now());
        return settlementRepository.save(settlement);
    }

    @Transactional(readOnly = true)
    public List<SettlementResponse> listSettlements(Long tripId, Long currentUserId){
        if (!tripMemberRepository.existsByTrip_IdAndUser_Id(tripId,currentUserId)){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You are not a member of this trip");
        }
        return settlementRepository.findByTripIdOrderBySettleAtDesc(tripId).stream()
                .map(s -> new SettlementResponse(
                        s.getId(),
                        s.getPayer().getId(),
                        s.getPayer().getFullName(),
                        s.getPayee().getId(),
                        s.getPayee().getFullName(),
                        s.getAmount(),
                        s.getNote(),
                        s.getSettleAt()))
                .toList();
    }
}
