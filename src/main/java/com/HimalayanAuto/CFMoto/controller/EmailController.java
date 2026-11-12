//package com.HimalayanAuto.CFMoto.controller;
//
//import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
//import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
//import com.HimalayanAuto.CFMoto.service.EmailService;
//import lombok.RequiredArgsConstructor;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.security.core.annotation.AuthenticationPrincipal;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.Map;
//import java.util.UUID;
//
///**
// * Email controller — transactional email notifications.
// *
// * Manually trigger emails (mostly automatic via service layer, but exposed
// * for manual re-sends + testing). Also handles email template preview +
// * notification preferences.
// *
// * Phase 1: stub implementation (logs emails).
// * Phase 2: integrate with Postmark / Resend / SMTP.
// */
//@RestController
//@RequestMapping("/api/emails")
//@RequiredArgsConstructor
//@PreAuthorize("hasAnyRole('OWNER','MANAGER','SALESPERSON','SERVICE_ADVISOR')")
//public class EmailController {
//
//    private final EmailService emailService;
//
//    /** POST /api/emails/inquiry-confirmation — re-send inquiry confirmation. */
//    @PostMapping("/inquiry-confirmation")
//    public ResponseEntity<ApiResponse<Void>> sendInquiryConfirmation(
//            @RequestParam String toEmail,
//            @RequestParam String customerName,
//            @RequestParam String inquirySubject) {
//        emailService.sendInquiryConfirmation(toEmail, customerName, inquirySubject);
//        return ResponseEntity.ok(ApiResponse.ok());
//    }
//
//    /** POST /api/emails/test-ride-reminder — send test ride reminder. */
//    @PostMapping("/test-ride-reminder")
//    public ResponseEntity<ApiResponse<Void>> sendTestRideReminder(
//            @RequestParam String toEmail,
//            @RequestParam String customerName,
//            @RequestParam java.time.Instant scheduledAt) {
//        emailService.sendTestRideReminder(toEmail, customerName, scheduledAt);
//        return ResponseEntity.ok(ApiResponse.ok());
//    }
//
//    /** POST /api/emails/service-reminder — send service appointment reminder. */
//    @PostMapping("/service-reminder")
//    public ResponseEntity<ApiResponse<Void>> sendServiceReminder(
//            @RequestParam String toEmail,
//            @RequestParam String customerName,
//            @RequestParam java.time.Instant scheduledAt,
//            @RequestParam String serviceType) {
//        emailService.sendServiceAppointmentConfirmation(toEmail, customerName, scheduledAt, serviceType);
//        return ResponseEntity.ok(ApiResponse.ok());
//    }
//
//    /** POST /api/emails/sale-invoice — send sale invoice email. */
//    @PostMapping("/sale-invoice")
//    public ResponseEntity<ApiResponse<Void>> sendSaleInvoice(
//            @RequestParam String toEmail,
//            @RequestParam String customerName,
//            @RequestParam String invoiceNo,
//            @RequestParam java.math.BigDecimal grandTotal,
//            @RequestParam(required = false) String pdfUrl) {
//        emailService.sendSaleInvoice(toEmail, customerName, invoiceNo, grandTotal, pdfUrl);
//        return ResponseEntity.ok(ApiResponse.ok());
//    }
//
//    /** POST /api/emails/low-stock-alert — send low stock alert to manager. */
//    @PostMapping("/low-stock-alert")
//    @PreAuthorize("hasAnyRole('OWNER','MANAGER','INVENTORY_MANAGER')")
//    public ResponseEntity<ApiResponse<Void>> sendLowStockAlert(
//            @RequestParam UUID itemId,
//            @RequestParam String itemName,
//            @RequestParam Integer qtyOnHand,
//            @RequestParam Integer minStock) {
//        emailService.sendLowStockAlert(itemId, itemName, qtyOnHand, minStock);
//        return ResponseEntity.ok(ApiResponse.ok());
//    }
//
//    /** POST /api/emails/follow-up-reminder — send follow-up reminder to salesperson. */
//    @PostMapping("/follow-up-reminder")
//    public ResponseEntity<ApiResponse<Void>> sendFollowUpReminder(
//            @RequestParam String salespersonEmail,
//            @RequestBody java.util.List<String> inquirySummaries) {
//        emailService.sendFollowUpReminder(UUID.randomUUID(), inquirySummaries);
//        return ResponseEntity.ok(ApiResponse.ok());
//    }
//
//    /** GET /api/emails/templates — list available email templates. */
//    @GetMapping("/templates")
//    public ResponseEntity<ApiResponse<java.util.List<Map<String, String>>>> templates() {
//        return ResponseEntity.ok(ApiResponse.ok(java.util.List.of(
//            Map.of("code", "inquiry_confirmation", "name", "Inquiry Confirmation"),
//            Map.of("code", "test_ride_confirmation", "name", "Test Ride Confirmation"),
//            Map.of("code", "test_ride_reminder", "name", "Test Ride Reminder"),
//            Map.of("code", "service_appointment_confirmation", "name", "Service Appointment Confirmation"),
//            Map.of("code", "sale_invoice", "name", "Sale Invoice"),
//            Map.of("code", "service_invoice", "name", "Service Invoice"),
//            Map.of("code", "password_reset", "name", "Password Reset"),
//            Map.of("code", "low_stock_alert", "name", "Low Stock Alert"),
//            Map.of("code", "follow_up_reminder", "name", "Follow-up Reminder")
//        )));
//    }
//}
