# Bilingual Quiz App

Android Java app for bilingual multiple-choice practice.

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
