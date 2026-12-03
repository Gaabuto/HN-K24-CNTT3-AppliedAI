package vn.rikkei.jobmatch;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.jobmatch.ai.AiUnavailableException;
import vn.rikkei.jobmatch.ai.LlmClient;
import vn.rikkei.jobmatch.job.Job;
import vn.rikkei.jobmatch.job.JobRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AiMatchApiTest {

    private static final String VALID_CV =
            "Experienced Java developer with Spring Boot, SQL, REST API and testing experience.";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JobRepository jobRepository;

    @MockBean
    private LlmClient llmClient;

    @Test
    void validResponseIncludesConfiguredModelAndDatabaseJobDetails() throws Exception {
        Job openJob = firstOpenJob();
        doReturn("""
                {"skills":[" Java ", "SQL"],"level":"junior",
                 "matches":[{"jobId":%d,"score":92,"reason":"Strong skill match"}]}
                """.formatted(openJob.getId())).when(llmClient).complete(anyString(), anyString());

        mvc.perform(post("/api/ai/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(VALID_CV, 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model").value("gemini-2.5-flash"))
                .andExpect(jsonPath("$.skills[0]").value("Java"))
                .andExpect(jsonPath("$.level").value("JUNIOR"))
                .andExpect(jsonPath("$.matches.length()").value(1))
                .andExpect(jsonPath("$.matches[0].jobId").value(openJob.getId().intValue()))
                .andExpect(jsonPath("$.matches[0].title").value(openJob.getTitle()))
                .andExpect(jsonPath("$.matches[0].company").value(openJob.getCompany()));

        verify(llmClient, times(1)).complete(anyString(), anyString());
    }

    @Test
    void acceptsJsonInsideMarkdownFenceAndSurroundingText() throws Exception {
        Job openJob = firstOpenJob();
        doReturn("""
                Result follows:
                ```json
                {"skills":[],"level":"FRESHER","matches":[{"jobId":%d,"score":80,"reason":"Match"}]}
                ```
                End of response.
                """.formatted(openJob.getId())).when(llmClient).complete(anyString(), anyString());

        mvc.perform(post("/api/ai/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(VALID_CV, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matches[0].jobId").value(openJob.getId().intValue()));
    }

    @Test
    void dropsInventedJobIds() throws Exception {
        Job openJob = firstOpenJob();
        long inventedId = jobRepository.findAll().stream().mapToLong(Job::getId).max().orElse(0) + 10_000;
        doReturn("""
                {"skills":[],"level":"INTERN","matches":[
                  {"jobId":%d,"score":99,"reason":"Invented"},
                  {"jobId":%d,"score":70,"reason":"Real"}
                ]}
                """.formatted(inventedId, openJob.getId())).when(llmClient).complete(anyString(), anyString());

        mvc.perform(post("/api/ai/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(VALID_CV, 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matches.length()").value(1))
                .andExpect(jsonPath("$.matches[0].jobId").value(openJob.getId().intValue()));
    }

    @Test
    void removesDuplicateJobMatchesKeepingFirst() throws Exception {
        Job openJob = firstOpenJob();
        doReturn("""
                {"skills":[],"level":"MIDDLE","matches":[
                  {"jobId":%d,"score":75,"reason":"First"},
                  {"jobId":%d,"score":100,"reason":"Duplicate"}
                ]}
                """.formatted(openJob.getId(), openJob.getId())).when(llmClient).complete(anyString(), anyString());

        mvc.perform(post("/api/ai/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(VALID_CV, 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matches.length()").value(1))
                .andExpect(jsonPath("$.matches[0].score").value(75))
                .andExpect(jsonPath("$.matches[0].reason").value("First"));
    }

    @Test
    void returnsBadGatewayWhenOutputIsInvalidTwice() throws Exception {
        doReturn("not json", "still not json").when(llmClient).complete(anyString(), anyString());

        mvc.perform(post("/api/ai/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(VALID_CV, 3)))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("AI_BAD_OUTPUT"));

        verify(llmClient, times(2)).complete(anyString(), anyString());
    }

    @Test
    void returnsServiceUnavailableWhenLlmFails() throws Exception {
        doThrow(new AiUnavailableException("LLM unavailable"))
                .when(llmClient).complete(anyString(), anyString());

        mvc.perform(post("/api/ai/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(VALID_CV, 3)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("AI_UNAVAILABLE"));

        verify(llmClient, times(1)).complete(anyString(), anyString());
    }

    @Test
    void invalidInputReturnsValidationErrorWithoutCallingLlm() throws Exception {
        mvc.perform(post("/api/ai/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request("too short", 3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));

        mvc.perform(post("/api/ai/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(" ".repeat(50), 3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));

        mvc.perform(post("/api/ai/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(VALID_CV, 6)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));

        verifyNoInteractions(llmClient);
    }

    private Job firstOpenJob() {
        return jobRepository.findByStatusOrderByIdAsc("OPEN").get(0);
    }

    private String request(String cv, Integer limit) {
        String encodedCv = cv.replace("\\", "\\\\").replace("\"", "\\\"");
        String limitJson = limit == null ? "" : ",\"limit\":" + limit;
        return "{\"cv\":\"" + encodedCv + "\"" + limitJson + "}";
    }
}
