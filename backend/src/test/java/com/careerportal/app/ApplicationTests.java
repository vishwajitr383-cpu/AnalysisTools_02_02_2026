package com.careerportal.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import org.mockito.ArgumentCaptor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JavaMailSender mailSender;

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void registrationIssuesTokensAndProtectsCurrentUserEndpoint() throws Exception {
        String email = "candidate-" + System.nanoTime() + "@example.test";
        MvcResult registration = mockMvc.perform(post("/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Test Candidate",
                                  "email": "%s",
                                  "password": "a-strong-password",
                                  "phone": "+15551234567"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.role").value("CANDIDATE"))
                .andReturn();

        JsonNode session = objectMapper.readTree(registration.getResponse().getContentAsString());
        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer " + session.get("accessToken").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void refreshTokenRotationInvalidatesThePreviousToken() throws Exception {
        String email = "refresh-" + System.nanoTime() + "@example.test";
        MvcResult registration = mockMvc.perform(post("/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Refresh Candidate",
                                  "email": "%s",
                                  "password": "a-strong-password"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();
        String oldRefreshToken = objectMapper.readTree(
                registration.getResponse().getContentAsString()
        ).get("refreshToken").asText();

        MvcResult refreshed = mockMvc.perform(post("/auth/refresh")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("refreshToken", oldRefreshToken)
                        )))
                .andExpect(status().isOk())
                .andReturn();
        String newRefreshToken = objectMapper.readTree(
                refreshed.getResponse().getContentAsString()
        ).get("refreshToken").asText();

        mockMvc.perform(post("/auth/refresh")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("refreshToken", oldRefreshToken)
                        )))
                .andExpect(status().isUnauthorized());
        org.junit.jupiter.api.Assertions.assertNotEquals(oldRefreshToken, newRefreshToken);
    }

    @Test
    void emailVerificationUsesOneTimeCodes() throws Exception {
        String email = "verify-" + System.nanoTime() + "@example.test";
        register(email, false);
        mockMvc.perform(post("/auth/verification/request")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email))))
                .andExpect(status().isAccepted());

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, atLeastOnce()).send(message.capture());
        String code = message.getValue().getText().replaceAll("(?s).*?(\\d{6}).*", "$1");
        mockMvc.perform(post("/auth/verification/confirm")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "code", code))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Email address verified."));

        mockMvc.perform(post("/auth/verification/confirm")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "code", code))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void passwordResetChangesPasswordAndInvalidatesRefreshTokens() throws Exception {
        String email = "reset-" + System.nanoTime() + "@example.test";
        JsonNode session = register(email, false);
        String refreshToken = session.get("refreshToken").asText();
        mockMvc.perform(post("/auth/password/forgot")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email))))
                .andExpect(status().isAccepted());

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        String code = message.getValue().getText().replaceAll("(?s).*?(\\d{6}).*", "$1");
        mockMvc.perform(post("/auth/password/reset")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "code", code,
                                "newPassword", "a-different-strong-password"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "a-different-strong-password"
                        ))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/auth/refresh")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void profileUpdatePersistsEducationSkillsAndCompleteness() throws Exception {
        JsonNode session = register("profile-" + System.nanoTime() + "@example.test", false);
        String accessToken = session.get("accessToken").asText();
        String profile = """
                {
                  "fullName": "Profile Candidate",
                  "phone": "+15551230000",
                  "headline": "Software Engineer",
                  "city": "Toronto",
                  "summary": "Builds reliable software",
                  "workMode": "REMOTE",
                  "targetRoles": ["Backend Engineer"],
                  "preferredCities": ["Toronto"],
                  "jobTypes": ["FULL_TIME"],
                  "skills": [{"name": "Java", "proficiency": "ADVANCED", "primary": true}],
                  "education": [{
                    "degree": "BSc",
                    "university": "Example University",
                    "fieldOfStudy": "Computer Science",
                    "startYear": 2020,
                    "graduationYear": 2024,
                    "score": "3.8 GPA"
                  }],
                  "experiences": [{
                    "title": "Engineer",
                    "company": "Example Co",
                    "employmentType": "FULL_TIME",
                    "startDate": "2024-01-01",
                    "currentRole": true,
                    "responsibilities": "Build APIs"
                  }]
                }
                """;

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/profile")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(APPLICATION_JSON)
                        .content(profile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completenessPercent").value(100))
                .andExpect(jsonPath("$.skills[0].name").value("Java"))
                .andExpect(jsonPath("$.education[0].university").value("Example University"))
                .andExpect(jsonPath("$.experiences[0].currentRole").value(true));
    }

    @Test
    void recruiterPublishingCandidateSavingAndDuplicateApplicationAreEnforced() throws Exception {
        String recruiterEmail = "recruiter-" + System.nanoTime() + "@example.test";
        JsonNode recruiter = register(recruiterEmail, true);
        verifyEmail(recruiterEmail);
        MvcResult jobResult = mockMvc.perform(post("/jobs")
                        .header("Authorization", "Bearer " + recruiter.get("accessToken").asText())
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Backend Engineer",
                                  "companyName": "Example Company",
                                  "industry": "Technology",
                                  "headquarters": "Toronto",
                                  "location": "Remote",
                                  "workMode": "REMOTE",
                                  "employmentType": "FULL_TIME",
                                  "experienceLevel": "MID",
                                  "salaryMinLpa": 12,
                                  "salaryMaxLpa": 18,
                                  "description": "Build secure APIs.",
                                  "qualifications": "Java and Spring",
                                  "requiredSkills": ["Java", "Spring"],
                                  "publish": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andReturn();
        String jobId = objectMapper.readTree(
                jobResult.getResponse().getContentAsString()
        ).get("id").asText();

        String candidateEmail = "job-candidate-" + System.nanoTime() + "@example.test";
        JsonNode candidate = register(candidateEmail, false);
        String authorization = "Bearer " + candidate.get("accessToken").asText();
        mockMvc.perform(post("/jobs/" + jobId + "/save").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isSaved").value(true));

        mockMvc.perform(post("/jobs/" + jobId + "/apply").header("Authorization", authorization))
                .andExpect(status().isForbidden());
        verifyEmail(candidateEmail);
        MvcResult application = mockMvc.perform(post("/jobs/" + jobId + "/apply")
                        .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andReturn();
        String applicationId = objectMapper.readTree(
                application.getResponse().getContentAsString()
        ).get("id").asText();

        mockMvc.perform(post("/jobs/" + jobId + "/apply").header("Authorization", authorization))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/jobs/saved").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(jobId));
        mockMvc.perform(post("/applications/" + applicationId + "/withdraw")
                        .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WITHDRAWN"));
    }

    private JsonNode register(String email, boolean recruiter) throws Exception {
        String endpoint = recruiter ? "/auth/register/recruiter" : "/auth/register";
        MvcResult result = mockMvc.perform(post(endpoint)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Test User",
                                "email", email,
                                "password", "a-strong-password"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private void verifyEmail(String email) throws Exception {
        mockMvc.perform(post("/auth/verification/request")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email))))
                .andExpect(status().isAccepted());
        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, atLeastOnce()).send(message.capture());
        String code = message.getValue().getText().replaceAll("(?s).*?(\\d{6}).*", "$1");
        mockMvc.perform(post("/auth/verification/confirm")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "code", code))))
                .andExpect(status().isOk());
    }
}
