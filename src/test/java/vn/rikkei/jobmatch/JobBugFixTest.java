package vn.rikkei.jobmatch;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class JobBugFixTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void skillSearchIsCaseInsensitiveSubstring() throws Exception {
        mvc.perform(get("/api/jobs").param("skill", "java").param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Thực tập sinh Java"))
                .andExpect(jsonPath("$.content[0].skills").isArray());
    }

    @Test
    void jobListContainsOnlyOpenJobs() throws Exception {
        mvc.perform(get("/api/jobs").param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].status").value(everyItem(is("OPEN"))));
    }

    @Test
    void applyingToClosedJobReturnsJobClosedConflict() throws Exception {
        mvc.perform(post("/api/jobs/4/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"candidateEmail\":\"bugfix@example.com\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("JOB_CLOSED"))
                .andExpect(jsonPath("$.status").value(409));
    }
}
