package com.elearning;

import com.elearning.controller.AuthController;
import com.elearning.models.User;
import com.elearning.repositories.ConnectionRepository;
import com.elearning.repositories.SkillRepository;
import com.elearning.repositories.UserRepository;
import com.elearning.response_request.ApiResponse;
import com.elearning.response_request.LoginRequest;
import com.elearning.response_request.LoginResponse;
import com.elearning.response_request.OtpVerificationRequest;
import com.elearning.security.JwtService;
import com.elearning.services.CustomUserDetailsService;
import com.elearning.services.EmailService;
import com.elearning.services.OtpService;
import com.elearning.services.RegistrationService;
import com.elearning.services.RequestThrottle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerLoginTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private SkillRepository skillRepository;
    @Mock
    private ConnectionRepository connectionRepository;
    @Mock
    private CustomUserDetailsService userDetailsService;
    @Mock
    private JavaMailSender mailSender;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private RegistrationService registrationService;
    private AuthController authController;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("unit-test-secret-key-with-at-least-32-bytes!!", 60_000);
        EmailService emailService = new EmailService(mailSender, "no-reply@example.com", true);
        OtpService otpService = new OtpService();
        RequestThrottle throttle = new RequestThrottle();
        registrationService = new RegistrationService(userRepository, otpService, emailService, passwordEncoder, throttle);
        authController = new AuthController(
                registrationService, userRepository, jwtService, emailService, otpService,
                userDetailsService, skillRepository, connectionRepository, passwordEncoder, throttle);
    }

    private User user(boolean enabled, String rawPassword, String otp) {
        User u = new User();
        u.setId(1L);
        u.setEmail("learner@example.com");
        u.setUsername("learner");
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setRole("USER");
        u.setEnabled(enabled);
        u.setOtp(otp);
        u.setOtpExpiry(LocalDateTime.now().plusMinutes(5));
        return u;
    }

    @Test
    @DisplayName("Rule 1: Login before OTP activation is rejected with 403 Forbidden")
    void loginBeforeOtpActivationIsForbidden() {
        User unverified = user(false, "secret123", "654321");
        when(userRepository.findByEmailIgnoreCase("learner@example.com")).thenReturn(Optional.of(unverified));

        LoginRequest req = new LoginRequest();
        req.setEmail("learner@example.com");
        req.setPassword("secret123");

        var response = authController.login(req, new MockHttpServletRequest());

        assertEquals(HttpStatus.FORBIDDEN.value(), response.getStatusCode().value());
        ApiResponse body = assertInstanceOf(ApiResponse.class, response.getBody());
        assertFalse(body.isSuccess());
        assertTrue(body.getMessage().contains("not verified"));
    }

    @Test
    @DisplayName("Rule 1: Incorrect password returns 401 Unauthorized")
    void loginWithWrongPasswordIsUnauthorized() {
        User active = user(true, "secret123", null);
        when(userRepository.findByEmailIgnoreCase("learner@example.com")).thenReturn(Optional.of(active));

        LoginRequest req = new LoginRequest();
        req.setEmail("learner@example.com");
        req.setPassword("wrong-password");

        var response = authController.login(req, new MockHttpServletRequest());

        assertEquals(HttpStatus.UNAUTHORIZED.value(), response.getStatusCode().value());
    }

    @Test
    @DisplayName("Rule 1: Verified account with correct password receives a valid JWT")
    void loginAfterActivationReturnsJwt() {
        User active = user(true, "secret123", null);
        when(userRepository.findByEmailIgnoreCase("learner@example.com")).thenReturn(Optional.of(active));

        LoginRequest req = new LoginRequest();
        req.setEmail("learner@example.com");
        req.setPassword("secret123");

        var response = authController.login(req, new MockHttpServletRequest());

        assertEquals(HttpStatus.OK.value(), response.getStatusCode().value());
        LoginResponse body = assertInstanceOf(LoginResponse.class, response.getBody());
        assertTrue(body.isSuccess());
        assertTrue(jwtService.isTokenValid(body.getToken()));
        assertEquals("learner@example.com", jwtService.getUsernameFromToken(body.getToken()));
    }

    @Test
    @DisplayName("Rule 1: verify-otp endpoint rejects blank OTP and activates on valid OTP")
    void verifyOtpEndpointValidatesAndActivates() {
        OtpVerificationRequest blank = new OtpVerificationRequest();
        blank.setEmail("learner@example.com");
        blank.setOtp(" ");
        assertEquals(HttpStatus.BAD_REQUEST.value(), authController.verifyOtp(blank).getStatusCode().value());

        User pending = user(false, "secret123", "123456");
        when(userRepository.findByEmailIgnoreCase("learner@example.com")).thenReturn(Optional.of(pending));
        OtpVerificationRequest valid = new OtpVerificationRequest();
        valid.setEmail("learner@example.com");
        valid.setOtp("123456");

        var ok = authController.verifyOtp(valid);
        assertEquals(HttpStatus.OK.value(), ok.getStatusCode().value());
        assertTrue(pending.isEnabled());
    }
}
