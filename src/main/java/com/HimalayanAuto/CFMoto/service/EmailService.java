package com.HimalayanAuto.CFMoto.service;

/**
 * Email notification service.
 *
 * Handles transactional emails: welcome, inquiry confirmation, test ride
 * reminder, sale invoice, service appointment reminder, password reset.
 *
 * Phase 1: stub implementation (logs emails instead of sending).
 * Phase 2: integrate with Postmark / Resend / SMTP relay.
 */
public interface EmailService {

    void sendInquiryConfirmation(String toEmail, String customerName, String inquirySubject);

    void sendTestRideConfirmation(String toEmail, String customerName,
                                   java.time.Instant scheduledAt, String motorcycleName);

    void sendTestRideReminder(String toEmail, String customerName, java.time.Instant scheduledAt);

    void sendServiceAppointmentConfirmation(String toEmail, String customerName,
                                             java.time.Instant scheduledAt, String serviceType);

    void sendSaleInvoice(String toEmail, String customerName, String invoiceNo,
                         java.math.BigDecimal grandTotal, String pdfUrl);

    void sendServiceInvoice(String toEmail, String customerName, String jcNo,
                            java.math.BigDecimal grandTotal, String pdfUrl);

    void sendPasswordReset(String toEmail, String resetToken);

    void sendLowStockAlert(java.util.UUID itemId, String itemName, Integer qtyOnHand, Integer minStock);

    void sendFollowUpReminder(java.util.UUID salespersonEmail, java.util.List<String> inquirySummaries);
}
