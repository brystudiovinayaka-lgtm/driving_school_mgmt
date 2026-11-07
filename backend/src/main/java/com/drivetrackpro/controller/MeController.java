package com.drivetrackpro.controller;

import com.drivetrackpro.dto.PayrollDto;
import com.drivetrackpro.dto.UserDto;
import com.drivetrackpro.dto.WorkPointsSummaryDto;
import com.drivetrackpro.security.UserPrincipal;
import com.drivetrackpro.service.PayrollService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final PayrollService payrollService;

    @GetMapping
    public UserDto me(@AuthenticationPrincipal UserPrincipal principal) {
        return UserDto.from(principal.getUser());
    }

    /** Own work points summary for a given month (defaults to current month). */
    @GetMapping("/work-points")
    public WorkPointsSummaryDto myWorkPoints(@AuthenticationPrincipal UserPrincipal principal,
                                              @RequestParam(required = false) Integer month,
                                              @RequestParam(required = false) Integer year) {
        YearMonth ym = (month != null && year != null) ? YearMonth.of(year, month) : YearMonth.now();
        return payrollService.monthlySummaryFor(principal.getUser(), ym.getMonthValue(), ym.getYear());
    }

    /** Own payroll/earnings history. */
    @GetMapping("/payroll")
    public List<PayrollDto> myPayroll(@AuthenticationPrincipal UserPrincipal principal) {
        return payrollService.historyFor(principal.getUser()).stream().map(PayrollDto::from).toList();
    }
}
