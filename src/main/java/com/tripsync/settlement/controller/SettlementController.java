package com.tripsync.settlement.controller;

import com.tripsync.settlement.dto.CreateSettlementRequest;
import com.tripsync.settlement.dto.SettlementResponse;
import com.tripsync.settlement.service.SettlementService;
import com.tripsync.user.entity.User;
import com.tripsync.user.repository.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/trips/{tripId}/settlements")
public class SettlementController {
    private final UserRepository userRepository;
    private final SettlementService settlementService;

    @PostMapping
    public ResponseEntity<Void> createSettlement(
            @PathVariable Long tripId,
            @Valid @RequestBody CreateSettlementRequest request,
            Authentication authentication
    ){
        settlementService.createSettlement(tripId, getCurrentUser(authentication).getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping
    public List<SettlementResponse> listSettlements(@PathVariable Long tripId, Authentication authentication){
        return settlementService.listSettlements(tripId, getCurrentUser(authentication).getId());
    }

    private User getCurrentUser(Authentication authentication){
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Authenticated user not found"));
    }
}
