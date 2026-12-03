package vn.rikkei.jobmatch.job;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import vn.rikkei.jobmatch.application.ApplicationResponse;
import vn.rikkei.jobmatch.application.ApplicationService;
import vn.rikkei.jobmatch.common.PageResponse;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;
    private final ApplicationService applicationService;

    public JobController(JobService jobService, ApplicationService applicationService) {
        this.jobService = jobService;
        this.applicationService = applicationService;
    }

    /** Chỉ liệt kê tin đang mở (OPEN), mới đăng trước. */
    @GetMapping
    public PageResponse<JobResponse> search(@RequestParam(required = false) String level,
                                            @RequestParam(required = false) String skill,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return jobService.search(level, skill, page, size);
    }

    @GetMapping("/{id}")
    public JobResponse getById(@PathVariable Long id) {
        return jobService.getById(id);
    }

    @GetMapping("/{id}/applications")
    public List<ApplicationResponse> applications(@PathVariable Long id,
                                                   @RequestParam(required = false) String status) {
        return applicationService.listByJob(id, status);
    }

    @GetMapping("/stats")
    public JobStatsResponse stats() {
        return jobService.stats();
    }
}
