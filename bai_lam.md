# Bài làm Applied AI

Họ tên: Trần Đức Anh
Mã sinh viên: N24DTCN003
Lớp: CNTT1
Repository: https://github.com/personal3103/CNTT1_AppliedAi_DanhGiaNangLuc
Công cụ AI đã dùng (ví dụ ChatGPT, Gemini, Claude, Copilot): Antigravity (Gemini)

## 1. Nhật ký dùng AI (Mục 4.4 – tối thiểu 5 dòng, mỗi dòng đủ 4 cột)

| # | Bạn hỏi / giao việc gì cho AI | AI trả lời / sinh ra gì (tóm tắt) | Bạn giữ, sửa hay bỏ – vì sao | Bạn kiểm chứng bằng cách nào (lệnh, test, kết quả) |
|---|---|---|---|---|
| 1 |  |  |  |  |
| 2 |  |  |  |  |
| 3 |  |  |  |  |
| 4 |  |  |  |  |
| 5 |  |  |  |  |

## 2. Lỗi đã sửa (Mục 4.1)

| Lỗi | Nguyên nhân (tệp, dòng) | Cách sửa | Test chứng minh |
|---|---|---|---|
| B1 | `src/main/java/vn/rikkei/jobmatch/job/JobRepository.java` (dòng 13–14): dùng `j.skills = :skill` so khớp chính xác phân biệt hoa thường thay vì chuỗi con. | Đổi thành `lower(j.skills) like lower(concat('%', :skill, '%'))` trong `JobRepository.search`. | `InternBugFixTest#b1_locSkillKhongPhanBietHoaThuongTheoChuoiCon` (`.\gradlew.bat test` pass) |
| B2 | `src/main/java/vn/rikkei/jobmatch/job/JobRepository.java` (dòng 13–14): câu JPQL `search` không lọc theo `j.status = 'OPEN'`. | Thêm điều kiện `j.status = 'OPEN'` vào `JobRepository.search`. | `InternBugFixTest#b2_danhSachTinChiGomTinOpen` (`.\gradlew.bat test` pass) |
| B3 | `src/main/java/vn/rikkei/jobmatch/application/ApplicationService.java` (dòng 24–30): hàm `apply` không kiểm tra trạng thái `Job` đã đóng (`CLOSED`). | Kiểm tra `!"OPEN".equalsIgnoreCase(job.getStatus())` và ném `BusinessException(HttpStatus.CONFLICT, "JOB_CLOSED", ...)`. | `InternBugFixTest#b3_nopHoSoVaoTinDaDongTra409JobClosed` (`.\gradlew.bat test` pass) |

## 3. Tính năng AI POST /api/ai/match (Mục 4.3)

### Prompt hệ thống bạn dùng (dán nguyên văn)

### Bạn xử lý thế nào khi mô hình trả sai định dạng, bịa dữ liệu, hoặc dịch vụ lỗi

### Một lần AI (trợ lý lập trình) gợi ý sai và bạn phát hiện ra
