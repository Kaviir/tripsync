package com.tripsync.expense;

import com.tripsync.expense.dto.CreateExpenseRequest;
import com.tripsync.expense.dto.ExpenseSplitRequest;
import com.tripsync.expense.entity.ExpenseCategory;
import com.tripsync.expense.repository.ExpenseRepository;
import com.tripsync.expense.repository.ExpenseSplitRepository;
import com.tripsync.expense.service.ExpenseService;
import com.tripsync.trip.entity.Trip;
import com.tripsync.trip.repository.TripMemberRepository;
import com.tripsync.trip.repository.TripRepository;
import com.tripsync.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock ExpenseRepository expenseRepository;
    @Mock ExpenseSplitRepository splitRepository;
    @Mock TripRepository tripRepository;
    @Mock TripMemberRepository tripMemberRepository;
    @Mock UserRepository userRepository;
    @InjectMocks ExpenseService expenseService;

    private CreateExpenseRequest request(String amount, ExpenseSplitRequest... splits){
        return new CreateExpenseRequest("Dinner", null, ExpenseCategory.FOOD,
                new BigDecimal(amount), LocalDate.of(2026, 1, 10), List.of(splits));
    }

    @Test
    void rejectsWhenSplitsDoNotAddUpToAmount(){
        when(tripRepository.findById(1L)).thenReturn(Optional.of(new Trip()));
        when(tripMemberRepository.existsByTrip_IdAndUser_Id(anyLong(), anyLong())).thenReturn(true);

        CreateExpenseRequest bad = request("100.00",
                new ExpenseSplitRequest(1L, new BigDecimal("40.00")),
                new ExpenseSplitRequest(2L, new BigDecimal("40.00")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> expenseService.createExpense(1L, 1L, bad));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void rejectsDuplicateUsersInSplits(){
        when(tripRepository.findById(1L)).thenReturn(Optional.of(new Trip()));
        when(tripMemberRepository.existsByTrip_IdAndUser_Id(anyLong(), anyLong())).thenReturn(true);

        CreateExpenseRequest bad = request("100.00",
                new ExpenseSplitRequest(1L, new BigDecimal("50.00")),
                new ExpenseSplitRequest(1L, new BigDecimal("50.00")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> expenseService.createExpense(1L, 1L, bad));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void rejectsNonMemberPayer(){
        when(tripRepository.findById(1L)).thenReturn(Optional.of(new Trip()));
        when(tripMemberRepository.existsByTrip_IdAndUser_Id(1L, 9L)).thenReturn(false);

        CreateExpenseRequest req = request("10.00",
                new ExpenseSplitRequest(9L, new BigDecimal("10.00")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> expenseService.createExpense(1L, 9L, req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}
