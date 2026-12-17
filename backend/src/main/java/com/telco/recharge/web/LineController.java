package com.telco.recharge.web;

import com.telco.recharge.domain.RechargeResult;
import com.telco.recharge.domain.UsageSimulationResult;
import com.telco.recharge.repository.RechargeOperationRepository;
import com.telco.recharge.repository.UsageTransactionRepository;
import com.telco.recharge.service.RechargeService;
import com.telco.recharge.service.UsageSimulationService;
import com.telco.recharge.web.dto.RechargeRequest;
import com.telco.recharge.web.dto.RechargeResponse;
import com.telco.recharge.web.dto.SimulateTransactionRequest;
import com.telco.recharge.web.dto.SimulationResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/lines")
public class LineController {

    private final RechargeService recharges;
    private final UsageSimulationService simulations;
    private final RechargeOperationRepository rechargeHistory;
    private final UsageTransactionRepository usageHistory;

    public LineController(RechargeService recharges,
                          UsageSimulationService simulations,
                          RechargeOperationRepository rechargeHistory,
                          UsageTransactionRepository usageHistory) {
        this.recharges = recharges;
        this.simulations = simulations;
        this.rechargeHistory = rechargeHistory;
        this.usageHistory = usageHistory;
    }

    @PostMapping("/{msisdn}/recharges")
    public ResponseEntity<RechargeResponse> recharge(@PathVariable String msisdn,
                                                     @Valid @RequestBody RechargeRequest request) {
        RechargeResult result = recharges.recharge(msisdn, request.rechargeType(), request.amountInput());
        return ResponseEntity.status(HttpStatus.CREATED).body(RechargeResponse.from(result));
    }

    @GetMapping("/{msisdn}/recharges")
    public List<RechargeOperationRepository.RechargeRow> rechargeHistory(@PathVariable String msisdn) {
        return rechargeHistory.findByMsisdn(msisdn);
    }

    @PostMapping("/{msisdn}/transactions/simulate")
    public SimulationResponse simulate(@PathVariable String msisdn,
                                       @Valid @RequestBody SimulateTransactionRequest request) {
        UsageSimulationResult result = simulations.simulate(msisdn, request.transactionType(), request.quantity());
        return SimulationResponse.from(result);
    }

    @GetMapping("/{msisdn}/transactions")
    public List<UsageTransactionRepository.UsageRow> usageHistory(@PathVariable String msisdn) {
        return usageHistory.findByMsisdn(msisdn);
    }
}
