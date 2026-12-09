package com.tripsync.expense.service;

import com.tripsync.expense.dto.CreateExpenseRequest;
import com.tripsync.expense.dto.ExpenseResponse;
import com.tripsync.expense.dto.ExpenseSplitRequest;
import com.tripsync.expense.entity.Expense;
import com.tripsync.expense.entity.ExpenseSplit;
import com.tripsync.expense.repository.ExpenseRepository;
import com.tripsync.expense.repository.ExpenseSplitRepository;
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository splitRepository;
    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final UserRepository userRepository;

    @Transactional
    public Expense createExpense(Long tripId, Long paidByUserId, CreateExpenseRequest request){
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"Trip not found"));
        if (!tripMemberRepository.existsByTrip_IdAndUser_Id(tripId,paidByUserId)){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You are not a member of this trip");
        }
        BigDecimal splitTotal = BigDecimal.ZERO;
        Set<Long> userIds = new HashSet<>();
        for (ExpenseSplitRequest split: request.splits()){
            if (split.shareAmount().signum()<0){
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Split amount cannot be negative");
            }
            if (!userIds.add(split.userId())){
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Duplicate user in expense splits");
            }
            if (!tripMemberRepository.existsByTrip_IdAndUser_Id(tripId,split.userId())){
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Split user is not a trip member");
            }
            splitTotal = splitTotal.add(split.shareAmount());
        }
        if (splitTotal.compareTo(request.amount())!=0){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Split total must equal expense amount");
        }
        User paidBy = userRepository.findById(paidByUserId)
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));

        Expense expense = new Expense();
        expense.setTrip(trip);
        expense.setPaidBy(paidBy);
        expense.setTitle(request.title());
        expense.setDescription(request.description());
        expense.setCategory(request.category());
        expense.setAmount(request.amount());
        expense.setExpenseDate(request.expenseDate());
        Expense savedExpense = expenseRepository.save(expense);
        for (ExpenseSplitRequest split: request.splits()){
            User splitUser = userRepository.findById(split.userId())
                    .orElseThrow(()-> new ResponseStatusException(HttpStatus.BAD_REQUEST,"Split user not found"));
            ExpenseSplit expenseSplit = new ExpenseSplit();
            expenseSplit.setExpense(savedExpense);
            expenseSplit.setUser(splitUser);
            expenseSplit.setShareAmount(split.shareAmount());
            splitRepository.save(expenseSplit);
        }
        return savedExpense;
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> listExpenses(Long tripId, Long currentUserId){
        if (!tripMemberRepository.existsByTrip_IdAndUser_Id(tripId,currentUserId)){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You are not a member of this trip");
        }
        List<Expense> expenses = expenseRepository.findByTripIdOrderByExpenseDateDesc(tripId);
        Map<Long, List<ExpenseResponse.Split>> splitsByExpense = new HashMap<>();
        for (ExpenseSplit split : splitRepository.findByExpenseTripId(tripId)){
            splitsByExpense
                    .computeIfAbsent(split.getExpense().getId(), id -> new ArrayList<>())
                    .add(new ExpenseResponse.Split(
                            split.getUser().getId(),
                            split.getUser().getFullName(),
                            split.getShareAmount()));
        }
        return expenses.stream()
                .map(e -> new ExpenseResponse(
                        e.getId(),
                        e.getTitle(),
                        e.getDescription(),
                        e.getCategory(),
                        e.getAmount(),
                        e.getExpenseDate(),
                        e.getPaidBy().getId(),
                        e.getPaidBy().getFullName(),
                        splitsByExpense.getOrDefault(e.getId(), List.of())))
                .toList();
    }
}
