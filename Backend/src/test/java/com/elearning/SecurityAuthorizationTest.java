package com.elearning;

import com.elearning.models.User;
import com.elearning.repositories.UserRepository;
import com.elearning.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User learner;
    private User otherLearner;
    private User admin;
    private String learnerToken;
    private String adminToken;

    @BeforeEach
    void setUpUsers() {
        learner = ensureUser("auth-test-learner@example.com", "authtestlearner", "USER");
        otherLearner = ensureUser("auth-test-other@example.com", "authtestother", "USER");
        admin = ensureUser("auth-test-admin@example.com", "authtestadmin", "ADMIN");
        learnerToken = jwtService.generateToken(learner.getEmail(), learner.getId());
        adminToken = jwtService.generateToken(admin.getEmail(), admin.getId());
    }

    private User ensureUser(String email, String username, String role) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setUsername(username);
            u.setName(username);
            u.setPassword(passwordEncoder.encode("TestPass123!"));
            u.setRole(role);
            u.setEnabled(true);
            return userRepository.save(u);
        });
    }

    @Test
    @DisplayName("Rule 2: Anonymous callers receive 401 on protected and admin endpoints")
    void anonymousCallerIsRejected() throws Exception {
        mockMvc.perform(get("/api/attempts/user/" + learner.getId()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/questions/course/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/exam-integrity/overview"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Rule 2: Learner receives 403 on Admin-only endpoints")
    void learnerCannotAccessAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/questions/course/1")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + learnerToken)
                        .contentType("application/json")
                        .content("{\"questions\":[]}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/auth/getallusers")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/exam-integrity/overview")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Rule 2: Admin can access Admin-only endpoints")
    void adminCanAccessAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/questions/course/1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/auth/getallusers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/exam-integrity/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Rule 2: Learner cannot read another Learner's certificates or exam attempts")
    void learnerCannotAccessAnotherLearnersPrivateResources() throws Exception {
        mockMvc.perform(get("/api/certificates/user/" + otherLearner.getId())
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/attempts/user/" + otherLearner.getId())
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Rule 2: Public catalog, leaderboard, and credential verification stay accessible without auth")
    void publicReadEndpointsWorkWithoutAuth() throws Exception {
        mockMvc.perform(get("/course/getCourses"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/certificates/leaderboard"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/certificates/credential/BCUNKNOWN0"))
                .andExpect(status().isNotFound());
    }
}
