package com.telco.recharge.web;

import com.telco.recharge.repository.RateTariffRepository;
import com.telco.recharge.web.dto.RateTariffResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tariffs")
public class RateTariffController {

    private final RateTariffRepository tariffs;

    public RateTariffController(RateTariffRepository tariffs) {
        this.tariffs = tariffs;
    }

    @GetMapping
    public List<RateTariffResponse> list() {
        return tariffs.findAll().stream().map(RateTariffResponse::from).toList();
    }
}
