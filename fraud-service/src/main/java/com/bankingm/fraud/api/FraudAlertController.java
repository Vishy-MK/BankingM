package com.bankingm.fraud.api;

import com.bankingm.fraud.domain.FraudAlert;
import com.bankingm.fraud.repository.FraudAlertRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/fraud-alerts")
public class FraudAlertController {

    private final FraudAlertRepository fraudAlertRepository;

    public FraudAlertController(FraudAlertRepository fraudAlertRepository) {
        this.fraudAlertRepository = fraudAlertRepository;
    }

    @GetMapping("/account/{accountNumber}")
    public List<FraudAlert> forAccount(@PathVariable String accountNumber) {
        return fraudAlertRepository.findByAccountNumberOrderByCreatedAtDesc(accountNumber);
    }
}
