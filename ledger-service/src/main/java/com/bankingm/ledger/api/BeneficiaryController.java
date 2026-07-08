package com.bankingm.ledger.api;

import com.bankingm.ledger.api.BeneficiaryDtos.AddBeneficiaryRequest;
import com.bankingm.ledger.api.BeneficiaryDtos.BeneficiaryView;
import com.bankingm.ledger.api.BeneficiaryDtos.VerifyBeneficiaryRequest;
import com.bankingm.ledger.service.BeneficiaryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BeneficiaryView add(@Valid @RequestBody AddBeneficiaryRequest request) {
        return beneficiaryService.add(request);
    }

    @GetMapping("/owner/{ownerAccountNumber}")
    public List<BeneficiaryView> byOwner(@PathVariable String ownerAccountNumber) {
        return beneficiaryService.byOwner(ownerAccountNumber);
    }

    @PostMapping("/{id}/verify")
    public BeneficiaryView verify(@PathVariable Long id, @Valid @RequestBody VerifyBeneficiaryRequest request) {
        return beneficiaryService.verify(id, request.otp());
    }
}
