package com.tripsync.expense;

import com.tripsync.expense.dto.MemberBalanceResponse;
import com.tripsync.expense.entity.Expense;
import com.tripsync.expense.entity.ExpenseSplit;
import com.tripsync.expense.repository.ExpenseRepository;
import com.tripsync.expense.repository.ExpenseSplitRepository;
import com.tripsync.expense.service.BalanceService;
import com.tripsync.settlement.entity.Settlement;
import com.tripsync.settlement.repository.SettlementRepository;
import com.tripsync.trip.entity.TripMember;
import com.tripsync.trip.repository.TripMemberRepository;
import com.tripsync.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BalanceServiceTest {

    @Mock TripMemberRepository tripMemberRepository;
    @Mock ExpenseRepository expenseRepository;
    @Mock ExpenseSplitRepository splitRepository;
    @Mock SettlementRepository settlementRepository;
    @InjectMocks BalanceService balanceService;

    private User user(long id, String name){
        User u = new User();
        u.setId(id);
        u.setFullName(name);
        return u;
    }

    private TripMember member(User u){
        TripMember m = new TripMember();
        m.setUser(u);
        return m;
    }

    private ExpenseSplit split(Expense e, User u, String amount){
        ExpenseSplit s = new ExpenseSplit();
        s.setExpense(e);
        s.setUser(u);
        s.setShareAmount(new BigDecimal(amount));
        return s;
    }

    @Test
    void balancesAccountForExpensesSplitsAndSettlements(){
        User asha = user(1, "Asha");
        User ben = user(2, "Ben");

        // Asha pays 100, split 50/50
        Expense dinner = new Expense();
        dinner.setId(10L);
        dinner.setPaidBy(asha);
        dinner.setAmount(new BigDecimal("100.00"));

        // Ben pays Asha 20 back
        Settlement settlement = new Settlement();
        settlement.setPayer(ben);
        settlement.setPayee(asha);
        settlement.setAmount(new BigDecimal("20.00"));

        when(tripMemberRepository.findByTrip_Id(1L)).thenReturn(List.of(member(asha), member(ben)));
        when(expenseRepository.findByTripIdOrderByExpenseDateDesc(1L)).thenReturn(List.of(dinner));
        when(splitRepository.findByExpenseTripId(1L))
                .thenReturn(List.of(split(dinner, asha, "50.00"), split(dinner, ben, "50.00")));
        when(settlementRepository.findByTripIdOrderBySettleAtDesc(1L)).thenReturn(List.of(settlement));

        List<MemberBalanceResponse> result = balanceService.getBalances(1L);

        MemberBalanceResponse a = result.stream().filter(r -> r.userId() == 1L).findFirst().orElseThrow();
        MemberBalanceResponse b = result.stream().filter(r -> r.userId() == 2L).findFirst().orElseThrow();

        // Asha: 100 paid - 50 share - 20 received = +30  (group still owes her 30)
        assertEquals(0, new BigDecimal("30.00").compareTo(a.netBalance()));
        // Ben: 0 paid - 50 share + 20 sent = -30  (he still owes 30)
        assertEquals(0, new BigDecimal("-30.00").compareTo(b.netBalance()));
    }

    @Test
    void netBalancesOfAllMembersSumToZero(){
        User asha = user(1, "Asha");
        User ben = user(2, "Ben");
        User cara = user(3, "Cara");

        Expense hotel = new Expense();
        hotel.setId(1L);
        hotel.setPaidBy(cara);
        hotel.setAmount(new BigDecimal("90.00"));

        when(tripMemberRepository.findByTrip_Id(1L))
                .thenReturn(List.of(member(asha), member(ben), member(cara)));
        when(expenseRepository.findByTripIdOrderByExpenseDateDesc(1L)).thenReturn(List.of(hotel));
        when(splitRepository.findByExpenseTripId(1L)).thenReturn(List.of(
                split(hotel, asha, "30.00"), split(hotel, ben, "30.00"), split(hotel, cara, "30.00")));
        when(settlementRepository.findByTripIdOrderBySettleAtDesc(1L)).thenReturn(List.of());

        BigDecimal sum = balanceService.getBalances(1L).stream()
                .map(MemberBalanceResponse::netBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(0, BigDecimal.ZERO.compareTo(sum));
    }
}
