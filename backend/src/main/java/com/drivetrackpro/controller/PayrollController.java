package com.drivetrackpro.controller;

import com.drivetrackpro.dto.PayrollDto;
import com.drivetrackpro.entity.Payroll;
import com.drivetrackpro.service.PayrollService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@RequiredArgsConstructor
public class PayrollController {

    private final PayrollService payrollService;

    @PostMapping("/generate")
    public List<PayrollDto> generate(@RequestParam(required = false) Integer month,
                                      @RequestParam(required = false) Integer year) {
        YearMonth ym = (month != null && year != null) ? YearMonth.of(year, month) : YearMonth.now();
        List<Payroll> generated = payrollService.generatePayroll(ym.getMonthValue(), ym.getYear());
        return generated.stream().map(PayrollDto::from).toList();
    }

    @GetMapping
    public List<PayrollDto> forMonth(@RequestParam(required = false) Integer month,
                                      @RequestParam(required = false) Integer year) {
        YearMonth ym = (month != null && year != null) ? YearMonth.of(year, month) : YearMonth.now();
        return payrollService.forMonth(ym.getMonthValue(), ym.getYear()).stream().map(PayrollDto::from).toList();
    }

    @PatchMapping("/{id}/approve")
    public PayrollDto approve(@PathVariable Long id) {
        return PayrollDto.from(payrollService.approve(id));
    }

    @PatchMapping("/{id}/mark-paid")
    public PayrollDto markPaid(@PathVariable Long id) {
        return PayrollDto.from(payrollService.markPaid(id));
    }
}
