package com.careerspring.portal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MarketplaceFlowTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void employerCanPostAndTrackCandidateApplications() throws Exception {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        String employerToken = register("employer" + unique + "@example.test", "EMPLOYER", "Northstar Labs");
        String candidateToken = register("candidate" + unique + "@example.test", "CANDIDATE", null);

        MvcResult createdJob = mockMvc.perform(post("/api/jobs")
                        .header("Authorization", bearer(employerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Senior Platform Engineer",
                                  "description":"Build thoughtful developer tools.",
                                  "location":"Remote, US",
                                  "employmentType":"FULL_TIME",
                                  "workMode":"REMOTE",
                                  "category":"Engineering",
                                  "minSalary":120000,
                                  "maxSalary":160000
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.companyName").value("Northstar Labs"))
                .andReturn();
        long jobId = objectMapper.readTree(createdJob.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(get("/api/jobs")
                        .param("q", "platform")
                        .param("category", "Engineering")
                        .param("workMode", "REMOTE")
                        .param("minSalary", "130000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        MockMultipartFile resume = new MockMultipartFile("resume", "resume.pdf",
                "application/pdf", "%PDF-1.4\nTalentBridge test resume".getBytes(StandardCharsets.UTF_8));
        MvcResult application = mockMvc.perform(multipart("/api/jobs/{jobId}/applications", jobId)
                        .file(resume)
                        .param("coverLetter", "I enjoy building reliable systems.")
                        .header("Authorization", bearer(candidateToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andReturn();
        long applicationId = objectMapper.readTree(application.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(multipart("/api/jobs/{jobId}/applications", jobId)
                        .file(new MockMultipartFile("resume", "resume.pdf", "application/pdf",
                                "%PDF-1.4\nDuplicate".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", bearer(candidateToken)))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/jobs/{jobId}/applications", jobId)
                        .header("Authorization", bearer(employerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].candidateEmail").value("candidate" + unique + "@example.test"));

        mockMvc.perform(get("/api/employer/applications/{id}/resume", applicationId)
                        .header("Authorization", bearer(employerToken)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        mockMvc.perform(patch("/api/employer/applications/{id}/status", applicationId)
                        .header("Authorization", bearer(employerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""{"status":"INTERVIEW"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INTERVIEW"));

        mockMvc.perform(get("/api/jobs/mine")
                        .header("Authorization", bearer(candidateToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/jobs/{id}", jobId)
                        .header("Authorization", bearer(employerToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/jobs/{id}", jobId))
                .andExpect(status().isNotFound());
    }

    private String register(String email, String role, String companyName) throws Exception {
        String companyField = companyName == null ? "" : ",\"companyName\":\"" + companyName + "\"";
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test %s","email":"%s","password":"SecurePassword123!","role":"%s"%s}
                                """.formatted(role, email, role, companyField)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.path("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
