# Bài làm Applied AI

Họ tên: Nguyễn 
Mã sinh viên: 101068
Lớp: K24-CNNT3
Repository: https://github.com/Gaabuto/HN-K24-CNTT3-AppliedAI
Công cụ AI đã dùng (ví dụ ChatGPT, Gemini, Claude, Copilot):Copilot, Claude

## 1. Nhật ký dùng AI (Mục 4.4 – tối thiểu 5 dòng, mỗi dòng đủ 4 cột)

| # | Bạn hỏi / giao việc gì cho AI | AI trả lời / sinh ra gì (tóm tắt) | Bạn giữ, sửa hay bỏ – vì sao | Bạn kiểm chứng bằng cách nào (lệnh, test, kết quả) |
|---|-------------------------------|-----------------------------------|------------------------------|----------------------------------------------------|
| 1 |                               |                                   |                              |                                                    |
| 2 |                               |                                   |                              |                                                    |
| 3 |                               |                                   |                              |                                                    |
| 4 |                               |                                   |                              |                                                    |
| 5 |                               |                                   |                              |                                                    |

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