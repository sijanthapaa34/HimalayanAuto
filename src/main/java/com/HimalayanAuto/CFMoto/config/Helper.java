package com.HimalayanAuto.CFMoto.config;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.Year;
import java.security.SecureRandom;

@Component
@RequiredArgsConstructor
public class Helper {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    public String convertToSlug(String name){
        return name.toLowerCase()
                .trim()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }

    public String generateJobCardNo() {
        int year = Year.now().getValue();
        String no =null;
        for (int i = 0; i < 10; i++) {
            int n = 100_000 + SECURE_RANDOM.nextInt(900000);
            no= "JC-" + year + "-" + n;
        }
        return no;
    }
}
