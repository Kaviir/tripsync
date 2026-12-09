package com.tripsync.expense.dto;

import com.tripsync.expense.entity.ExpenseCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ExpenseResponse(
        Long id,
        String title,
        String description,
        ExpenseCategory category,
        BigDecimal amount,
        LocalDate expenseDate,
        Long paidById,
        String paidByName,
        List<Split> splits
) {
    public record Split(Long userId, String fullName, BigDecimal shareAmount) {
    }
}
