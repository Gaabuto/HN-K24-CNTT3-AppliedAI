package vn.rikkei.jobmatch.application;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.jobmatch.common.BusinessException;
import vn.rikkei.jobmatch.common.BadRequestException;
import vn.rikkei.jobmatch.common.ResourceNotFoundException;
import vn.rikkei.jobmatch.job.Job;
import vn.rikkei.jobmatch.job.JobRepository;

@Service
@Transactional
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;

    public ApplicationService(ApplicationRepository applicationRepository, JobRepository jobRepository) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
    }

    public ApplicationResponse apply(Long jobId, ApplyRequest req) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng id=" + jobId));
        if (!"OPEN".equalsIgnoreCase(job.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "JOB_CLOSED", "Tin tuyển dụng đã đóng");
        }
        String email = req.candidateEmail().trim().toLowerCase();
        if (applicationRepository.existsByJobIdAndCandidateEmailIgnoreCase(jobId, email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "ALREADY_APPLIED", "Ứng viên đã nộp hồ sơ cho tin này");
        }
        JobApplication a = new JobApplication();
        a.setJob(job);
        a.setCandidateEmail(email);
        a.setStatus("SUBMITTED");
        a.setAppliedAt(LocalDateTime.now().withNano(0));
        return ApplicationResponse.from(applicationRepository.save(a));
    }

    public ApplicationResponse updateStatus(Long id, String newStatus) {
        JobApplication application = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ id=" + id));
        String currentStatus = application.getStatus();
        boolean allowed = ("SUBMITTED".equals(currentStatus) && ("REVIEWING".equals(newStatus) || "REJECTED".equals(newStatus)))
                || ("REVIEWING".equals(currentStatus) && ("REJECTED".equals(newStatus) || "HIRED".equals(newStatus)));
        if (!allowed) {
            throw new BusinessException(HttpStatus.CONFLICT, "INVALID_TRANSITION",
                    "Không thể chuyển trạng thái từ " + currentStatus + " sang " + newStatus);
        }
        application.setStatus(newStatus);
        if ("HIRED".equals(newStatus)) {
            application.getJob().setStatus("CLOSED");
        }
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    public List<ApplicationResponse> listByJob(Long jobId, String status) {
        if (!jobRepository.existsById(jobId)) {
            throw new ResourceNotFoundException("Không tìm thấy tin tuyển dụng id=" + jobId);
        }
        List<JobApplication> applications;
        if (status == null || status.isBlank()) {
            applications = applicationRepository.findByJobIdOrderByAppliedAtAscIdAsc(jobId);
        } else {
            String normalized = status.trim();
            if (!List.of("SUBMITTED", "REVIEWING", "REJECTED", "HIRED").contains(normalized)) {
                throw new BadRequestException("Trạng thái không hợp lệ");
            }
            applications = applicationRepository.findByJobIdAndStatusOrderByAppliedAtAscIdAsc(jobId, normalized);
        }
        return applications.stream().map(ApplicationResponse::from).toList();
    }
}
