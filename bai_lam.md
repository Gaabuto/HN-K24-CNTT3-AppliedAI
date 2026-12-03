# Bài làm Applied AI

Họ tên: Nguyễn 
Mã sinh viên: 101068
Lớp: K24-CNNT3
Repository: https://github.com/Gaabuto/HN-K24-CNTT3-AppliedAI
Công cụ AI đã dùng (ví dụ ChatGPT, Gemini, Claude, Copilot):Copilot, Claude

## 1. Nhật ký dùng AI (Mục 4.4 – tối thiểu 5 dòng, mỗi dòng đủ 4 cột)

| # | Bạn hỏi / giao việc gì cho AI                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   | AI trả lời / sinh ra gì (tóm tắt) | Bạn giữ, sửa hay bỏ – vì sao | Bạn kiểm chứng bằng cách nào (lệnh, test, kết quả) |
|---|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------|------------------------------|----------------------------------------------------|
| 1 | Read JobController, JobService, JobRepository and ApplicationService. Explain the request flow for GET /api/jobs and POST /api/jobs/{id}/applications. Do NOT change code yet. Bug B1: GET /api/jobs?skill=java returns nothing, but it must do a case-insensitive substring match on the comma-separated `skills` column. Bug B2: the list must only contain OPEN jobs.  Bug B3: applying to a CLOSED job must return 409 JOB_CLOSED (use existing ApiError/GlobalExceptionHandler).  Find the root cause of each (file + line), make the minimal fix, and write one test per bug. Do not touch TuKiemTraTest.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 | AI đã tìm ra 3 lỗi và sửa          | giữ vì em thấy hợp lý        | em đã test                                         |                                
| 2 | Implement PATCH /api/applications/{id}/status. Body {"status": "..."}.Only accept SUBMITTED, REVIEWING, REJECTED, HIRED (else 400 VALIDATION_FAILED). Allowed transitions only: SUBMITTED->REVIEWING, SUBMITTED->REJECTED, REVIEWING->REJECTED, REVIEWING->HIRED; otherwise 409 INVALID_TRANSITION.n Missing application: 404 NOT_FOUND. When moved to HIRED, set the job to CLOSED. Return 200 with the same response shape as the apply endpoint. Do not hardcode ids or sample data. Implement GET /api/jobs/{id}/applications?status=Sorted by appliedAt ascending, then id. Unknown status -> 400 BAD_REQUEST. Job not found -> 404 NOT_FOUND. No applications -> 200 with []. Implement GET /api/jobs/stats returning {"byLevel":[{level,openJobs,applications}]} Always 4 levels in order INTERN, FRESHER, JUNIOR, MIDDLE (zeros if empty). openJobs = OPEN jobs of that level; applications = all applications (any status) of jobs of that level (any job status). Write at least 3 JUnit 5 tests in a new file (not TuKiemTraTest) using @SpringBootTest + MockMvc, covering the features of section 4.2. Use @Transactional or @DirtiesContext. Tests must pass with `gradlew test`. |                  ai đã tạo 3 api                 |        giữ                      |        em đã test                                                   |
| 3 |       In package vn.rikkei.jobmatch.ai, create:
- LlmProperties bound to llm.base-url, llm.api-key, llm.model, llm.timeout-seconds
- LlmClient interface with `String complete(String system, String user)` and an
  implementation calling POST {base-url}/chat/completions with header
  Authorization: Bearer {api-key}, body {model, messages:[system,user],
  response_format:{type:"json_object"}}, reading choices[0].message.content.
  Use RestClient or WebClient with connect/read timeout = llm.timeout-seconds.
  HTTP 4xx/5xx, connection failure or timeout -> throw AiUnavailableException (-> 503 AI_UNAVAILABLE).
  Never log or return the API key.
- POST /api/ai/match {cv, limit}. cv required, 50..6000 chars, not blank-only;
  limit optional 1..5, default 3. Invalid -> 400 VALIDATION_FAILED and DO NOT call the LLM.
- Build the prompt: the system message holds role, rules and the exact JSON output format
  {"skills":[],"level":"","matches":[{"jobId":0,"score":0,"reason":""}]}.
  It must include the list of OPEN jobs from the DB (id, title, company, level, skills), never CLOSED ones.
  The user's CV text goes ONLY in the user message, never in the system message.
- Parse the LLM output: accept JSON wrapped in ```json fences or with extra text before/after
  (extract the JSON object). If parsing fails, call the LLM exactly once more;
  if it fails again -> 502 AI_BAD_OUTPUT.
  Sanitize: skills trimmed, empty removed, case-insensitive dedupe keeping first, max 20.
  level in INTERN/FRESHER/JUNIOR/MIDDLE (case-insensitive, return uppercase) else null.
  matches: keep only jobIds that are OPEN jobs in the DB, dedupe keeping first,
  round score and clamp 0..100, sort by score desc then jobId asc, cut to limit;
  title/company come from the DB. "model" = configured llm.model.
- Write tests for the AI feature using a fake LlmClient (@MockBean or test config),
  never the real network: valid response, JSON in markdown fence, invented jobId, duplicates,
  bad output twice -> 502, LLM failure -> 503, invalid input -> 400 and LLM not called.|                                   |                              |                                                    |
| 4 |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |                                   |                              |                                                    |
| 5 |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |                                   |                              |                                                    |

## 2. Lỗi đã sửa (Mục 4.1)

| Lỗi | Nguyên nhân (tệp, dòng)                                                                                                                         | Cách sửa                                                                                                          | Test chứng minh                                                          |
|-----|-------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------|
| B1  | `JobRepository.java:14` so sánh skill bằng `j.skills = :skill`, chỉ khớp chuỗi đúng tuyệt đối thay vì tìm chuỗi con không phân biệt hoa thường. | Dùng `lower(j.skills) like lower(concat('%', :skill, '%'))` trong truy vấn tìm kiếm.                              | `skillSearchIsCaseInsensitiveSubstring` trong `JobBugFixTest.java`       |
| B2  | `JobRepository.java:15` truy vấn tìm kiếm không lọc trạng thái tin tuyển dụng.                                                                  | Thêm điều kiện `j.status = 'OPEN'` vào truy vấn `search`.                                                         | `jobListContainsOnlyOpenJobs` trong `JobBugFixTest.java`                 |
| B3  | `ApplicationService.java:24-26` kiểm tra tin tồn tại rồi tiếp tục tạo hồ sơ mà không kiểm tra `job.status`.                                     | Nếu trạng thái không phải `OPEN`, ném `BusinessException(HttpStatus.CONFLICT, "JOB_CLOSED", ...)` tại dòng 27-29. | `applyingToClosedJobReturnsJobClosedConflict` trong `JobBugFixTest.java` |

## 3. Tính năng AI POST /api/ai/match (Mục 4.3)

### Prompt hệ thống bạn dùng (dán nguyên văn)

### Bạn xử lý thế nào khi mô hình trả sai định dạng, bịa dữ liệu, hoặc dịch vụ lỗi

### Một lần AI (trợ lý lập trình) gợi ý sai và bạn phát hiện ra

jobApplicationsFiltersAndSortsAndRejectsUnknownStatus():
java.lang.AssertionError: JSON path "$[0].candidateEmail"
expected: <workflow-older@example.com>
but was: <an.nguyen@example.com>
at vn.rikkei.jobmatch.ApplicationWorkflowTest.jobApplicationsFiltersAndSortsAndRejectsUnknownStatus(ApplicationWorkflowTest.java:91)

ai làm xong nhưng khi test thì báo lỗi