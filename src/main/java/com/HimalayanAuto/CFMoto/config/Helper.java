package com.HimalayanAuto.CFMoto.config;

import org.springframework.stereotype.Component;

@Component
public class Helper {
    public String convertToSlug(String name){
        return name.toLowerCase()
                .trim()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}
