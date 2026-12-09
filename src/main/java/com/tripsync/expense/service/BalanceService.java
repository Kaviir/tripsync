package com.tripsync.expense.service;

import com.tripsync.expense.dto.MemberBalanceResponse;
import com.tripsync.expense.entity.Expense;
import com.tripsync.expense.entity.ExpenseSplit;
import com.tripsync.expense.repository.ExpenseRepository;
import com.tripsync.expense.repository.ExpenseSplitRepository;
import com.tripsync.settlement.entity.Settlement;
import com.tripsync.settlement.repository.SettlementRepository;
import com.tripsync.trip.entity.TripMember;
import com.tripsync.trip.repository.TripMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BalanceService {
    private final TripMemberRepository tripMemberRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository splitRepository;
    private final SettlementRepository settlementRepository;

    /**
     * Net balance = paid - share + settlementsSent - settlementsReceived.
     * Positive  -> the group owes this member.
     * Negative  -> this member owes the group.
     * All data is loaded with 4 queries and aggregated in memory (no N+1).
     */
    @Transactional(readOnly = true)
    public List<MemberBalanceResponse> getBalances(Long tripId){
        List<TripMember> members = tripMemberRepository.findByTrip_Id(tripId);
        List<Expense> expenses = expenseRepository.findByTripIdOrderByExpenseDateDesc(tripId);
        List<ExpenseSplit> splits = splitRepository.findByExpenseTripId(tripId);
        List<Settlement> settlements = settlementRepository.findByTripIdOrderBySettleAtDesc(tripId);

        Map<Long, BigDecimal> paid = new HashMap<>();
        for (Expense e : expenses){
            paid.merge(e.getPaidBy().getId(), e.getAmount(), BigDecimal::add);
        }
        Map<Long, BigDecimal> share = new HashMap<>();
        for (ExpenseSplit s : splits){
            share.merge(s.getUser().getId(), s.getShareAmount(), BigDecimal::add);
        }
        Map<Long, BigDecimal> sent = new HashMap<>();
        Map<Long, BigDecimal> received = new HashMap<>();
        for (Settlement s : settlements){
            sent.merge(s.getPayer().getId(), s.getAmount(), BigDecimal::add);
            received.merge(s.getPayee().getId(), s.getAmount(), BigDecimal::add);
        }

        List<MemberBalanceResponse> results = new ArrayList<>();
        for (TripMember member : members){
            Long userId = member.getUser().getId();
            BigDecimal totalPaid = paid.getOrDefault(userId, BigDecimal.ZERO);
            BigDecimal totalShare = share.getOrDefault(userId, BigDecimal.ZERO);
            BigDecimal settlementsSent = sent.getOrDefault(userId, BigDecimal.ZERO);
            BigDecimal settlementsReceived = received.getOrDefault(userId, BigDecimal.ZERO);
            BigDecimal netBalance = totalPaid
                    .subtract(totalShare)
                    .add(settlementsSent)
                    .subtract(settlementsReceived);
            results.add(new MemberBalanceResponse(
                    userId,
                    member.getUser().getFullName(),
                    totalPaid,
                    totalShare,
                    settlementsSent,
                    settlementsReceived,
                    netBalance
            ));
        }
        return results;
    }
}
