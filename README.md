# Bilingual Quiz

Ứng dụng ôn tập trắc nghiệm Việt – Anh cho lớp 1–12. Người học luyện tập, thi thử và ôn câu chưa đúng ngay trên thiết bị. Quản trị viên dùng PIN để cập nhật kho câu hỏi và cấu hình đề. Dữ liệu nằm trên từng bản cài đặt, không có tài khoản trực tuyến hay máy chủ đồng bộ.

[Kiến trúc](design/01-kien-truc.svg) · [ERD](design/07-erd.svg) · [43 ca kiểm thử](design/TEST-CASES.md) · [Tải CSV](design/test-cases.csv)

## Mở dự án

1. Mở thư mục chứa `settings.gradle` trong Android Studio. Dùng Android SDK 35, JDK 25 theo `gradle/gradle-daemon-jvm.properties` và Gradle Wrapper đi kèm. Đồng bộ Gradle để tải thư viện cần thiết cho lần đầu.
2. Chọn module `app` và thiết bị Android 7.0 (API 24) trở lên. Chạy **Run** để mở ứng dụng. Màn hình đầu tiên của bản cài mới hiển thị 300 câu.
3. Chọn cấp học, lớp và một đáp án. Bấm **Nộp đáp án** để xem giải thích. Đổi VI/EN ngay trong bài để đối chiếu nội dung. Bấm **Nộp bài** để lưu lượt luyện.
4. Mở **Thi thử** để chọn lớp, thời gian, số câu và độ khó. Dùng **Đánh dấu** và **Danh sách** để quay lại câu đã chọn. Khi nộp, kiểm tra kết quả trong **Thống kê → Lịch sử làm bài**.
5. Mở **Thống kê → Xem câu cần ôn**. Làm lại đúng sẽ bỏ mục khỏi danh sách và giữ nguyên điểm đã lưu.

Để biên dịch mã chính, mã kiểm thử và phân tích tĩnh mà không yêu cầu tạo APK, chạy tại thư mục gốc trong PowerShell.

```powershell
.\gradlew.bat :app:compileDebugJavaWithJavac :app:compileDebugAndroidTestJavaWithJavac :app:lintDebug
```

Dự án dùng Android Gradle Plugin 8.6.1, Gradle Wrapper 9.6.0, compile/target SDK 35. Gói ứng dụng là `com.vietanh.bilingualquiz`, phiên bản 1.0. Giữ đường dẫn SDK cá nhân trong `local.properties` ngoài Git.

## Phân công và mã nguồn

| Thành viên | Thành phần chính | Trách nhiệm |
| --- | --- | --- |
| Minh | `QuestionRepository`, `JsonQuestionValidator`, `QuizActivity`, `AdminActivity`, `QuestionFormActivity` | Dữ liệu, chọn lớp, luyện tập, song ngữ và quản lý câu hỏi |
| An | `TestConfigActivity`, `ActiveExamSession`, `ExamEngine`, `ReviewActivity`, `AdminExamConfigActivity` | Sinh đề, tính giờ, chấm thi, lưu và xem lại kết quả, cấu hình đề |
| Việt Anh | `StatisticsRepository`, `WrongQuestionRepository`, `StatisticsChartView`, `AdminDashboardActivity` | Thống kê, lọc lịch sử, ôn tập, Dashboard và tích hợp |

[Mã Java](app/src/main/java/com/vietanh/bilingualquiz) chia thành `model` cho đối tượng dữ liệu, `ui` cho Activity và biểu đồ, `data` cho truy vấn, lưu trữ và xử lý phiên thi, `util` cho kiểm tra JSON. `MainActivity` điều hướng từ trang chủ. `LanguageSettings` lưu lựa chọn ngôn ngữ. Giao diện được dựng bằng Java với `AppUi` dùng chung, phông sans, màu nền #0A1123, thẻ #131D35, chữ #F4F7FF và màu nhấn #84B1FF. Kích thước bố cục dùng dp, chữ dùng sp.

## Thiết kế hệ thống

| STT | Xem sơ đồ SVG | Nguồn Graphviz |
| --- | --- | --- |
| 1 | [Kiến trúc ứng dụng Android](design/01-kien-truc.svg) | [DOT](design/01-kien-truc.dot) |
| 2 | [Các chức năng theo vai trò](design/02-use-case.svg) | [DOT](design/02-use-case.dot) |
| 3 | [Luyện tập và ghi nhận kết quả](design/03-luyen-tap.svg) | [DOT](design/03-luyen-tap.dot) |
| 4 | [Thi thử và tự nộp](design/04-thi-thu.svg) | [DOT](design/04-thi-thu.dot) |
| 5 | [Phiên quản trị cục bộ](design/05-quan-tri.svg) | [DOT](design/05-quan-tri.dot) |
| 6 | [Thống kê, lịch sử và ôn lại](design/06-thong-ke.svg) | [DOT](design/06-thong-ke.dot) |
| 7 | [SQLite v9 • Quan hệ logic](design/07-erd.svg) | [DOT](design/07-erd.dot) |
| 8 | [Trình tự một lượt thi thử](design/08-trinh-tu.svg) | [DOT](design/08-trinh-tu.dot) |

Có thể sửa tệp DOT và kết xuất lại bằng Graphviz. Ví dụ chạy `dot -Tsvg design/07-erd.dot -o design/07-erd.svg`. Sơ đồ trình tự minh họa một phiên thi bình thường. Nhánh hết giờ và điều kiện khóa đề nằm ở sơ đồ 4.

## Quản trị ngoại tuyến

- Lần đầu mở **Admin**, đặt và xác nhận PIN từ 6 đến 12 chữ số. Các lần mở sau nhập PIN đã tạo. Ứng dụng lưu salt ngẫu nhiên và giá trị dẫn xuất PBKDF2 trong SharedPreferences. PIN chỉ phục vụ quản trị cục bộ cho bản demo. Dùng **Khóa quản trị** khi xong.
- **Quản lý câu hỏi** cho phép tìm theo ID hoặc từ khóa, mở từng nhóm lớp, thêm, sửa, ẩn/hiện và xóa có xác nhận. Ẩn câu sẽ loại câu đó khỏi các lượt luyện và thi mới. Nên xuất bản sao trước khi xóa.
- **Cấu hình thi thử** lưu số câu mặc định, thời gian 1–180 phút và trạng thái công khai riêng cho mỗi lớp. Số câu không vượt quá số câu đang hiện của lớp. Đề mới mặc định 5 câu, 5 phút, công khai. Người học có thể điều chỉnh số câu và thời gian trước khi thi. Bộ lọc độ khó giới hạn tiếp số câu có thể lấy.
- **Dashboard** tổng hợp theo lớp hoặc toàn bộ thiết bị. Lượt cũ chưa xác định được loại hiển thị riêng.

## Ngân hàng và trao đổi JSON

[Tệp tích hợp](app/src/main/assets/questions_sample.json) có 12 lớp × 25 câu. Mỗi lớp có 9 câu dễ, 8 trung bình, 8 khó. Tổng cộng 108 dễ, 96 trung bình, 96 khó thuộc 9 môn. Khi nâng cấp lên kho phiên bản 2, ứng dụng nhận diện câu lập trình mẫu bằng ID, lớp và hai lời dẫn, bỏ qua dòng có cờ tùy chỉnh, giữ trạng thái ẩn và không tạo lại ID đã xóa.

Định dạng nên dùng cho tệp nhập là đối tượng chứa mảng `questions`. Mẫu dưới đây dùng ID minh họa. Hãy kiểm tra ID còn trống trước khi nhập.

```json
{
  "version": 1,
  "questions": [{
    "id": 301,
    "grade": 1,
    "subject": "Math",
    "questionVi": "2 + 3 bằng bao nhiêu?",
    "questionEn": "What is 2 + 3?",
    "optionsVi": ["3", "4", "5", "6"],
    "optionsEn": ["3", "4", "5", "6"],
    "correctIndex": 2,
    "explanationVi": "Đếm thêm 3 từ 2 được 5.",
    "explanationEn": "Counting up three from two gives five.",
    "difficulty": "easy",
    "is_hidden": 0
  }]
}
```

| Trường | Quy ước |
| --- | --- |
| `id`, `grade` | Số nguyên dương, ID duy nhất trong tệp và kho. Lớp từ 1 đến 12 |
| `subject`, `questionVi`, `questionEn` | Chuỗi chủ đề và hai nội dung câu hỏi, không để trống |
| `optionsVi`, `optionsEn` | Hai mảng, mỗi mảng 4 chuỗi xếp theo cùng thứ tự |
| `correctIndex` | 0, 1, 2, 3 tương ứng A, B, C, D |
| `explanationVi`, `explanationEn` | Giải thích cho từng ngôn ngữ |
| `difficulty`, `is_hidden` | Dùng `easy`, `medium`, `hard`. 0 hiện, 1 ẩn. Bỏ qua hai trường sẽ dùng trung bình và hiện |

Trong **Quản lý câu hỏi**, chọn **Xuất JSON** để lưu toàn bộ kho gồm cả câu ẩn. **Nhập JSON** chỉ thêm câu mới. Tệp có ID trùng hoặc sai định dạng bị từ chối. Dữ liệu được ghi trong một giao dịch. Tệp xuất không chứa lịch sử, cấu hình hay PIN và không thể dùng để ghi đè một kho có cùng ID.

Bộ đọc còn nhận dạng trường kiểu `question_vi`, `correct_index` và dạng cũ ghép hai ngôn ngữ bằng ` / `. Nên dùng trường tách riêng cho công thức có dấu chia. Phiên bản tệp xuất hiện là 1, mốc nâng cấp kho tích hợp là 2 và phiên bản SQLite là 9. Ba giá trị phục vụ ba mục đích riêng.

## SQLite và quy tắc tính

Cơ sở dữ liệu `bilingual_quiz.db` do [QuizDbHelper](app/src/main/java/com/vietanh/bilingualquiz/data/QuizDbHelper.java) quản lý. Các đường nối trên ERD là tham chiếu logic. SQLite không khai báo ràng buộc FOREIGN KEY ở đây.

| Bảng | Khóa và vai trò |
| --- | --- |
| `questions` | PK `id`. Câu hỏi, 8 cột lựa chọn VI/EN, chỉ số đúng, giải thích, lớp, môn, độ khó, cờ tùy chỉnh và cờ ẩn |
| `attempts` | PK `id`. Một lượt có `grade`, `score` là số đúng, `total` là số câu giao, thời gian và loại `practice`, `exam` hoặc `legacy` |
| `exam_answers` | PK `id`. Nhiều dòng cho một `attempt_id`. Lưu `question_id`, nội dung, đáp án, giải thích và cờ đúng/bỏ trống tại thời điểm thi |
| `user_answers` | PK `id`. Mỗi lần kiểm tra đáp án luyện tập lưu `question_id`, lựa chọn, kết quả và thời gian. Không có `attempt_id` |
| `wrong_questions` | PK `id`, duy nhất theo `(grade, question_id)`. Giữ nội dung song ngữ để đọc lại kể cả khi câu gốc thay đổi |
| `db_meta` | PK `key`. Lưu mốc khởi tạo, đồng bộ độ khó và nâng cấp dữ liệu |

Một lượt thi có thể có nhiều dòng chi tiết. Chỉ lượt có chi tiết mới cho xem lại từng câu. Lượt cũ có chi tiết được nhận diện là thi thử khi nâng cấp, còn lại giữ loại đã biết hoặc `legacy`. Nếu đề gốc bị sửa, xóa hoặc ẩn, danh sách ôn vẫn có thể hiện dữ liệu cũ và cho phép bỏ mục sau khi xác nhận.

- Điểm từng lượt bằng `10 × số đúng / số câu giao`. Điểm trung bình lấy trung bình các điểm thang 10 của các lượt có tổng câu dương.
- Tỷ lệ đúng bằng `100 × tổng số đúng / tổng số câu giao`. Ví dụ hai lượt 1/2 và 4/5 có điểm trung bình 6,5 và tỷ lệ đúng 71,43%.
- Kết quả tách sai và bỏ trống. Biểu đồ nhóm cả hai vào phần chưa đúng. Số câu cần ôn là số mục còn lại sau khi chống trùng và làm lại, có thể khác tổng số lần sai.
- Bộ đếm dùng thời gian thực đã trôi qua trên thiết bị. Phiên thi chặn nộp lặp và ghi lượt, chi tiết cùng câu cần ôn trong một giao dịch. Ứng dụng lưu đề, lựa chọn, dấu đánh dấu, vị trí và hạn nộp vào SQLite. Khi mở lại sau khi tiến trình bị hủy, bài còn giờ được tiếp tục, bài hết giờ được chấm ngay. Nộp bài hoặc xác nhận bỏ thi sẽ xóa bản nháp.

## Kiểm tra

[Bảng kiểm thử](design/TEST-CASES.md) tách kết quả quan sát trên bản trước, kết quả kiểm tra tĩnh hiện tại và ca cần chạy lại. [DataAndPracticeTest](app/src/androidTest/java/com/vietanh/bilingualquiz/DataAndPracticeTest.java) chứa các ca dữ liệu, nâng cấp và giao diện. [StatisticsCheck](app/src/androidTest/java/com/vietanh/bilingualquiz/data/StatisticsCheck.java) là lớp Instrumentation riêng dùng kho thử cách ly với các pha `seed`, `retry`, `verify`. Lớp này không tự chạy cùng các phương thức JUnit thông thường.

Khi kiểm thử có ghi dữ liệu, dùng bản cài thử riêng. Không đưa PIN, khóa ký, tệp cấu hình máy cá nhân hoặc cơ sở dữ liệu thực vào Git.
