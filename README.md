# Bilingual Quiz App

Android Java app for bilingual multiple-choice practice.

## Thành viên C — Thống kê và quản trị cục bộ

- Mở **Quản trị** từ trang chủ. Lần đầu trên thiết bị, tạo và xác nhận PIN gồm 6–12 chữ số. Ứng dụng lưu giá trị dẫn xuất bằng PBKDF2 cùng salt ngẫu nhiên trong cấu hình riêng của app. Mỗi lần mở lại màn quản trị cần nhập PIN. Đây là cơ chế cho bản demo chạy offline.
- Dashboard lọc theo lớp và đọc SQLite. Điểm trung bình là trung bình điểm quy đổi về thang 10 của từng lượt có số câu lớn hơn 0. Tỷ lệ đúng bằng số câu đúng chia cho tổng số câu giao, bao gồm câu bỏ trống trong mẫu số. Số câu sai cần ôn đếm theo cặp lớp và mã câu.
- **Thống kê** cho phép lọc lớp 1–12, mở Lịch sử và ôn câu sai. Chỉ các lượt có dữ liệu chi tiết mới cho phép xem lại từng câu. Luyện lại đúng sẽ xóa câu khỏi danh sách cần ôn của lớp tương ứng.
- **Admin** mở Dashboard, quản lý ngân hàng câu hỏi và cấu hình thi thử trong cùng phiên xác thực.

### ERD SQLite phiên bản 9

Các đường nối biểu diễn quan hệ logic. SQLite không áp đặt khóa ngoại cho các liên kết này. Dữ liệu chi tiết bài thi lưu cả nội dung tại thời điểm nộp.

```mermaid
erDiagram
    attempts ||--o{ exam_answers : contains
    questions |o--o{ exam_answers : source
    questions |o--o{ user_answers : source
    questions |o--o{ wrong_questions : source
    attempts {
        int id PK
        int grade
        int score
        int total
        string attempt_type
        int created_at
    }
    questions {
        int id PK
        int grade
        string subject
        string difficulty
        int difficulty_customized
        int is_hidden
        int correct_index
    }
    exam_answers {
        int id PK
        int attempt_id
        int question_id
        int is_correct
        int is_unanswered
    }
    wrong_questions {
        int id PK
        int grade
        int question_id
        int created_at
    }
    user_answers {
        int id PK
        int question_id
        int selected_index
        int is_correct
        int timestamp
    }
    db_meta {
        string key PK
        string value
    }
```

Sơ đồ lược bớt các cột văn bản song ngữ. Khi mở cơ sở dữ liệu cũ, ứng dụng kiểm tra mốc nâng cấp trong `db_meta`, bổ sung `attempt_type` nếu thiếu, nhận diện lượt thi qua `exam_answers` và giữ nhãn `legacy` cho lượt cũ chưa xác định. Chỉ mục duy nhất trên `wrong_questions(grade, question_id)` ngăn lưu trùng.

### Chạy thử trong Android Studio

Đồng bộ Gradle, chọn thiết bị và chạy cấu hình app. Làm một bài luyện tập và một bài thi thử cùng lớp, bỏ trống một câu thi. Kiểm tra số lượt, điểm và câu sai trong Thống kê. Mở Lịch sử để xem lại bài thi, làm lại câu sai rồi mở lại ứng dụng để kiểm tra dữ liệu đã lưu. Đăng nhập Admin và đối chiếu Dashboard với cùng bộ lọc lớp.

## Schema bảng `questions` & Định dạng JSON dùng chung (Admin MVP)

### 1. Cấu trúc bảng SQLite `questions`
Bảng `questions` lưu trữ toàn bộ ngân hàng câu hỏi trắc nghiệm song ngữ Anh - Việt của hệ thống:

| Tên cột | Kiểu dữ liệu | Ý nghĩa / Mô tả |
| :--- | :--- | :--- |
| `id` | `INTEGER PRIMARY KEY` | Mã định danh câu hỏi (duy nhất, tự tăng hoặc nhập tay). |
| `grade` | `INTEGER NOT NULL` | Khối lớp áp dụng (từ `1` đến `12`). |
| `subject` | `TEXT` | Chủ đề hoặc môn học (ví dụ: `Programming`, `Algorithms`, `Logic`). |
| `question_vi` | `TEXT NOT NULL` | Nội dung câu hỏi bằng tiếng Việt. |
| `question_en` | `TEXT` | Nội dung câu hỏi bằng tiếng Anh. |
| `option_0` | `TEXT` | Phương án A (định dạng song ngữ: `"Tiếng Việt / English"`). |
| `option_1` | `TEXT` | Phương án B (định dạng song ngữ: `"Tiếng Việt / English"`). |
| `option_2` | `TEXT` | Phương án C (định dạng song ngữ: `"Tiếng Việt / English"`). |
| `option_3` | `TEXT` | Phương án D (định dạng song ngữ: `"Tiếng Việt / English"`). |
| `correct_index` | `INTEGER NOT NULL` | Chỉ số đáp án đúng (từ `0` đến `3` tương ứng option 0-3). |
| `explanation` | `TEXT` | Giải thích chi tiết đáp án (định dạng song ngữ: `"Giải thích VI / Explanation EN"`). |
| `is_hidden` | `INTEGER DEFAULT 0` | Trạng thái hiển thị (`0` = Đang hiện cho người dùng ôn tập, `1` = Đã ẩn). |

> **Lưu ý nâng cấp CSDL**: Khi nâng cấp phiên bản CSDL, tuyệt đối không dùng `DROP TABLE` để tránh làm mất dữ liệu học tập của người dùng. Dùng `ALTER TABLE ... ADD COLUMN is_hidden INTEGER DEFAULT 0` kết hợp `CREATE TABLE IF NOT EXISTS`.

### 2. Định dạng chuẩn file JSON (`questions_sample.json`) và Quy tắc Validate
Mỗi file JSON import/export phải tuân thủ cấu trúc sau:

```json
{
  "version": 1,
  "questions": [
    {
      "id": 1,
      "grade": 8,
      "subject": "Programming",
      "questionVi": "Nội dung câu hỏi tiếng Việt",
      "questionEn": "English question content",
      "options": [
        "Đáp án A / Answer A",
        "Đáp án B / Answer B",
        "Đáp án C / Answer C",
        "Đáp án D / Answer D"
      ],
      "correctIndex": 0,
      "explanation": "Giải thích tiếng Việt / English explanation",
      "is_hidden": 0
    }
  ]
}
```

**Quy tắc Validate (`JsonQuestionValidator`)**:
1. **ID**: Phải là số nguyên dương (> 0), không được trùng lặp trong nội bộ file JSON và không trùng với ID đã tồn tại trong cơ sở dữ liệu SQLite.
2. **Grade (Khối lớp)**: Số nguyên từ `1` đến `12`.
3. **Subject, Question, Explanation**: Bắt buộc có, không được để trống.
4. **Options**: Phải là mảng chính xác 4 phần tử chuỗi, mỗi chuỗi bắt buộc phải chứa dấu phân cách `/` theo định dạng song ngữ `"Tiếng Việt / English"`.
5. **CorrectIndex**: Số nguyên từ `0` đến `3`.
