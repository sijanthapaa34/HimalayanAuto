package com.HimalayanAuto.CFMoto.service;

//import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.util.UUID;

public interface AdvancedService {
    MiscDtos.EmiCalculationResponse calculateEmi(MiscDtos.EmiCalculationRequest req);
    MiscDtos.WhatsAppLinkResponse generateWhatsAppLink(MiscDtos.WhatsAppLinkRequest req);
    MiscDtos.SearchResponse globalSearch(String query, UserPrincipal actor);
}
