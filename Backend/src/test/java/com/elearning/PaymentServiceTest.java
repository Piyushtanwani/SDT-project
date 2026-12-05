package com.elearning;

import com.elearning.models.Payment;
import com.elearning.repositories.PaymentRepository;
import com.elearning.services.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    private PaymentService paymentService;

    private final String testKeySecret = "test_razorpay_secret_12345";

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(paymentRepository, "rzp_test_12345", testKeySecret);
    }

    private String generateSignature(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }

    @Test
    @DisplayName("SEC-06: Verifies authentic Razorpay HMAC-SHA256 signature successfully")
    void testVerifyAndConfirmPayment_ValidSignature() throws Exception {
        String orderId = "order_test_98765";
        String paymentId = "pay_test_12345";
        String validSignature = generateSignature(orderId + "|" + paymentId, testKeySecret);

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setTransactionId(orderId);
        payment.setStatus("PENDING");

        when(paymentRepository.findByTransactionId(orderId)).thenReturn(payment);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        boolean verified = paymentService.verifyAndConfirmPayment(orderId, paymentId, validSignature);

        assertTrue(verified);
        assertEquals("SUCCESS", payment.getStatus());
        verify(paymentRepository).save(payment);
    }

    @Test
    @DisplayName("SEC-06: Rejects forged or invalid Razorpay signature")
    void testVerifyAndConfirmPayment_InvalidSignature() {
        String orderId = "order_test_98765";
        String paymentId = "pay_test_12345";
        String fakeSignature = "bad_signature_1234567890abcdef";

        boolean verified = paymentService.verifyAndConfirmPayment(orderId, paymentId, fakeSignature);

        assertFalse(verified);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("SEC-06: Rejects missing or blank signature")
    void testVerifyAndConfirmPayment_MissingSignature() {
        assertFalse(paymentService.verifyAndConfirmPayment("order_1", "pay_1", null));
        assertFalse(paymentService.verifyAndConfirmPayment("order_1", "pay_1", "   "));
        assertFalse(paymentService.verifyAndConfirmPayment(null, "pay_1", "sig"));
    }

    @Test
    @DisplayName("SEC-06: Without configured keys every signature is rejected")
    void testUnconfiguredServer_RejectsAllSignatures() throws Exception {
        PaymentService unconfigured = new PaymentService(paymentRepository, "", "");
        String orderId = "order_test_98765";
        String paymentId = "pay_test_12345";

        assertFalse(unconfigured.isConfigured());
        assertFalse(unconfigured.verifySignature(orderId, paymentId, "any-signature-value"));
        assertThrows(IllegalStateException.class, () ->
                unconfigured.createPayment(1L, 50.0, "UPI", "user@upi", "PhonePe"));
    }

    @Test
    @DisplayName("SEC-06: A verified SUCCESS payment cannot be downgraded or re-marked")
    void testUpdatePaymentStatus_ProtectsVerifiedPayments() {
        Payment success = new Payment();
        success.setTransactionId("order_success");
        success.setStatus("SUCCESS");
        when(paymentRepository.findByTransactionId("order_success")).thenReturn(success);

        assertEquals("Payment already verified successfully",
                paymentService.updatePaymentStatus("order_success", "FAILED"));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("SEC-06: Rejects unverified SUCCESS transition in updatePaymentStatus")
    void testUpdatePaymentStatus_RejectsUnverifiedSuccess() {
        Payment pending = new Payment();
        pending.setTransactionId("order_pending");
        pending.setStatus("PENDING");
        when(paymentRepository.findByTransactionId("order_pending")).thenReturn(pending);

        String result = paymentService.updatePaymentStatus("order_pending", "SUCCESS");

        assertTrue(result.contains("Signature verification required"));
        assertEquals("PENDING", pending.getStatus());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Fee ledger prevents repeated fee consumption across multiple certificates")
    void testCertificateFeeLedger_SpendOnce() {
        Payment paid = new Payment();
        paid.setId(42L);
        paid.setUserId(10L);
        paid.setAmount(PaymentService.CERTIFICATE_FEE_INR);
        paid.setStatus("SUCCESS");
        paid.setCertificateId(null);

        when(paymentRepository.findByUserIdAndStatusAndCertificateIdIsNull(10L, "SUCCESS"))
                .thenReturn(java.util.List.of(paid))
                .thenReturn(java.util.List.of(paid))
                .thenReturn(java.util.Collections.emptyList());

        assertTrue(paymentService.hasUnspentCertificateFee(10L));
        paymentService.spendCertificateFee(10L, 99L);

        assertEquals(99L, paid.getCertificateId());
        verify(paymentRepository).save(paid);
        assertFalse(paymentService.hasUnspentCertificateFee(10L));
        assertThrows(IllegalStateException.class, () -> paymentService.spendCertificateFee(10L, 100L));
    }
}