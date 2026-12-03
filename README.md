# Bilingual Quiz App

Android Java app for bilingual multiple-choice practice.

## Thành viên C — Thống kê và quản trị cục bộ

- Mở **Quản trị** từ trang chủ. Lần đầu trên thiết bị, tạo và xác nhận PIN gồm 6–12 chữ số. Ứng dụng lưu giá trị dẫn xuất bằng PBKDF2 cùng salt ngẫu nhiên trong cấu hình riêng của app. Mỗi lần mở lại màn quản trị cần nhập PIN. Đây là cơ chế cho bản demo chạy offline.
- Dashboard lọc theo lớp và đọc SQLite. Điểm trung bình là trung bình điểm quy đổi về thang 10 của từng lượt có số câu lớn hơn 0. Tỷ lệ đúng bằng số câu đúng chia cho tổng số câu giao, bao gồm câu bỏ trống trong mẫu số. Số câu sai cần ôn đếm theo cặp lớp và mã câu.
- SQLite v7 thêm `attempts.attempt_type`. Lượt cũ có giá trị `legacy`, vẫn giữ nguyên kết quả. Luồng luyện tập dùng `savePracticeAttempt`. Khi tích hợp thi thử, B gọi `saveExamAttempt(grade, correct, total)` trong luồng nộp bài hiện có và gắn các câu trả lời chi tiết với ID trả về.

### Mô hình dữ liệu của nhánh thống kê

| Bảng | Khóa và cách sử dụng |
| --- | --- |
| `attempts` | `id` là khóa chính. Mỗi dòng ghi lớp, số câu đúng, tổng số câu, loại lượt làm và thời gian. |
| `wrong_questions` | `id` là khóa chính. `grade` và `question_id` nhận dạng câu cần ôn. Bảng giữ nội dung và giải thích hiển thị ở màn câu sai. Khi làm lại đúng, ứng dụng xóa các mục khớp với cặp lớp và mã câu. |

Ở nhánh này, `QuestionRepository` cung cấp câu mẫu. Quan hệ từ `wrong_questions.question_id` tới ngân hàng câu hỏi là tham chiếu logic. Chốt khóa ngoại và dữ liệu câu thi chi tiết sau khi ghép schema của A và B.
