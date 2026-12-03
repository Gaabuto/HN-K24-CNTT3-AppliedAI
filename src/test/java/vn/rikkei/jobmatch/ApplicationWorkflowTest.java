package vn.rikkei.jobmatch;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.jobmatch.application.ApplicationRepository;
import vn.rikkei.jobmatch.application.JobApplication;
import vn.rikkei.jobmatch.job.Job;
import vn.rikkei.jobmatch.job.JobRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApplicationWorkflowTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Test
    void patchStatusAllowsTransitionAndClosesJobWhenHired() throws Exception {
        Job job = jobRepository.findByStatusOrderByIdAsc("OPEN").get(0);
        JobApplication application = newApplication(job, "workflow-review@example.com",
                "SUBMITTED", LocalDateTime.now().minusHours(1));
        application = applicationRepository.saveAndFlush(application);

        mvc.perform(patch("/api/applications/" + application.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REVIEWING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVIEWING"));

        mvc.perform(patch("/api/applications/" + application.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"HIRED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIRED"))
                .andExpect(jsonPath("$.jobId").value(job.getId()));

        job = jobRepository.findById(job.getId()).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("CLOSED", job.getStatus());
    }

    @Test
    void patchStatusRejectsInvalidInputAndTransition() throws Exception {
        Job job = jobRepository.findByStatusOrderByIdAsc("OPEN").get(0);
        JobApplication application = applicationRepository.saveAndFlush(
                newApplication(job, "workflow-invalid@example.com", "REJECTED", LocalDateTime.now()));

        mvc.perform(patch("/api/applications/" + application.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNKNOWN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));

        mvc.perform(patch("/api/applications/" + application.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REVIEWING\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));
    }

    @Test
    void jobApplicationsFiltersAndSortsAndRejectsUnknownStatus() throws Exception {
        Job job = jobRepository.findByStatusOrderByIdAsc("OPEN").get(0);
        LocalDateTime newer = LocalDateTime.now().minusHours(1);
        LocalDateTime older = LocalDateTime.now().minusDays(30);
        applicationRepository.saveAndFlush(
                newApplication(job, "workflow-newer@example.com", "SUBMITTED", newer));
        applicationRepository.saveAndFlush(
                newApplication(job, "workflow-older@example.com", "SUBMITTED", older));

        mvc.perform(get("/api/jobs/" + job.getId() + "/applications").param("status", "SUBMITTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].candidateEmail").value("workflow-older@example.com"));

        mvc.perform(get("/api/jobs/" + job.getId() + "/applications").param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
    }

    @Test
    void jobStatsAlwaysContainsFourLevelsInOrder() throws Exception {
        mvc.perform(get("/api/jobs/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byLevel.length()").value(4))
                .andExpect(jsonPath("$.byLevel[0].level").value("INTERN"))
                .andExpect(jsonPath("$.byLevel[1].level").value("FRESHER"))
                .andExpect(jsonPath("$.byLevel[2].level").value("JUNIOR"))
                .andExpect(jsonPath("$.byLevel[3].level").value("MIDDLE"))
                .andExpect(jsonPath("$.byLevel[*].openJobs").isArray())
                .andExpect(jsonPath("$.byLevel[*].applications").isArray());
    }

    private JobApplication newApplication(Job job, String email, String status, LocalDateTime appliedAt) {
        JobApplication application = new JobApplication();
        application.setJob(job);
        application.setCandidateEmail(email);
        application.setStatus(status);
        application.setAppliedAt(appliedAt);
        return application;
    }
}
