package com.tripsync.expense.controller;

import com.tripsync.expense.dto.CreateExpenseRequest;
import com.tripsync.expense.dto.ExpenseResponse;
import com.tripsync.expense.dto.MemberBalanceResponse;
import com.tripsync.expense.service.BalanceService;
import com.tripsync.expense.service.ExpenseService;
import com.tripsync.trip.repository.TripMemberRepository;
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
@RequestMapping("/api/trips/{tripId}")
public class ExpenseController {
    private final ExpenseService expenseService;
    private final BalanceService balanceService;
    private final UserRepository userRepository;
    private final TripMemberRepository tripMemberRepository;

    @PostMapping("/expenses")
    public ResponseEntity<Void> createExpense(
            @PathVariable Long tripId,
            @Valid @RequestBody CreateExpenseRequest request,
            Authentication authentication
            ){
        User currentUser = getCurrentUser(authentication);
        expenseService.createExpense(tripId, currentUser.getId(),request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/expenses")
    public List<ExpenseResponse> listExpenses(@PathVariable Long tripId, Authentication authentication){
        return expenseService.listExpenses(tripId, getCurrentUser(authentication).getId());
    }

    @GetMapping("/balances")
    public ResponseEntity<List<MemberBalanceResponse>> getBalances(
            @PathVariable Long tripId,
            Authentication authentication
    ){
        User currentUser = getCurrentUser(authentication);
        if (!tripMemberRepository.existsByTrip_IdAndUser_Id(tripId,currentUser.getId())){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(balanceService.getBalances(tripId));
    }

    private User getCurrentUser(Authentication authentication){
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Authenticated user not found"));
    }
}
