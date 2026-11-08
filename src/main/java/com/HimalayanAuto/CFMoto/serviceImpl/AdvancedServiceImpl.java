package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleRepository;
import com.HimalayanAuto.CFMoto.service.AdvancedService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdvancedServiceImpl implements AdvancedService {

    private final MotorcycleRepository motorcycleRepo;
    private final InventoryItemRepository inventoryRepo;
    private final CustomerRepository customerRepo;

    @Override
    public MiscDtos.EmiCalculationResponse calculateEmi(MiscDtos.EmiCalculationRequest req) {
        BigDecimal loanAmount = req.vehiclePrice().subtract(req.downPayment());
        if (loanAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return new MiscDtos.EmiCalculationResponse(
                    req.vehiclePrice(), req.downPayment(), BigDecimal.ZERO,
                    req.interestRateAnnual(), req.tenureMonths(),
                    BigDecimal.ZERO, req.vehiclePrice(), BigDecimal.ZERO,
                    BigDecimal.ZERO, req.vehiclePrice()
            );
        }

        // EMI = P * r * (1+r)^n / ((1+r)^n - 1)
        // r = monthly rate = annual / 12 / 100
        BigDecimal monthlyRate = req.interestRateAnnual()
                .divide(BigDecimal.valueOf(1200), 10, RoundingMode.HALF_UP);
        int n = req.tenureMonths();
        BigDecimal onePlusR = BigDecimal.ONE.add(monthlyRate);
        BigDecimal onePlusRPowN = onePlusR.pow(n);
        BigDecimal numerator = loanAmount.multiply(monthlyRate).multiply(onePlusRPowN);
        BigDecimal denominator = onePlusRPowN.subtract(BigDecimal.ONE);
        BigDecimal emi = numerator.divide(denominator, 2, RoundingMode.HALF_UP);
        BigDecimal totalPayable = emi.multiply(BigDecimal.valueOf(n));
        BigDecimal totalInterest = totalPayable.subtract(loanAmount);
        BigDecimal processingFee = loanAmount.multiply(new BigDecimal("0.01")); // 1%
        BigDecimal onRoadCost = req.vehiclePrice().add(processingFee).add(totalInterest);

        return new MiscDtos.EmiCalculationResponse(
                req.vehiclePrice(), req.downPayment(), loanAmount,
                req.interestRateAnnual(), req.tenureMonths(),
                emi, totalPayable, totalInterest, processingFee, onRoadCost
        );
    }

    @Override
    public MiscDtos.WhatsAppLinkResponse generateWhatsAppLink(MiscDtos.WhatsAppLinkRequest req) {
        // TODO: Load motorcycle to get model + price
        String phone = "9779800000000"; // TODO: Showroom WhatsApp number from config
        String message = "Hello CFMoto Pokhara, I'm interested in this motorcycle. Could you share more details?";
        String url = "https://wa.me/" + phone + "?text=" + java.net.URLEncoder.encode(message, java.nio.charset.StandardCharsets.UTF_8);
        return new MiscDtos.WhatsAppLinkResponse(url, phone, message);
    }

    @Override
    public MiscDtos.SearchResponse globalSearch(String query, UserPrincipal actor) {
        List<MiscDtos.SearchResultItem> motorcycles = new ArrayList<>();
        List<MiscDtos.SearchResultItem> inventoryItems = new ArrayList<>();
        List<MiscDtos.SearchResultItem> customers = new ArrayList<>();

        // TODO: Run actual search queries
        return new MiscDtos.SearchResponse(motorcycles, inventoryItems, customers);
    }
}
