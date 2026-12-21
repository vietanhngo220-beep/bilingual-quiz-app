# Kiểm thử Bilingual Quiz · 21/12/2026

Các dòng **Đạt ở bản trước** tổng hợp kết quả đã ghi nhận trên Pixel 6 giả lập và bộ kiểm tra dữ liệu trong quá trình tích hợp đến commit `3dc5d59`. Đây là mốc đối chiếu khi kiểm thử hồi quy, không phải kết quả chạy lại sau khi chỉnh giao diện. Dùng kho thử riêng khi thao tác thêm, xóa, nhập hoặc thay đổi cấu hình.

**Đạt ở bản này** gồm 48 lượt chấm bằng ExamEngine trên JVM, phân tích JSON và tính tương phản theo độ chói sRGB. Bảy cặp chữ và nền được kiểm tra có tỷ lệ từ 6,12∶1 đến 11,67∶1. Chưa chạy kiểm thử giao diện sau chỉnh sửa, chưa kiểm chứng từng đáp án theo sách giáo khoa.

[CSV dành cho bảng tính](test-cases.csv) · [Về README](../README.md)

## Dữ liệu

| Mã | Ca kiểm thử | Điều kiện và thao tác | Kết quả mong đợi | Cách kiểm tra | Trạng thái |
| --- | --- | --- | --- | --- | --- |
| DL-01 | Nạp lần đầu | Mở app với kho trống, đếm theo lớp và mức độ | 300 ID riêng biệt, mỗi lớp 9 dễ, 8 trung bình, 8 khó | Tự động | Đạt ở bản trước |
| DL-02 | Nâng cấp kho cũ | Mở lại bản cũ có câu mẫu, một câu ẩn, một câu xóa và câu tự thêm | Thay câu mẫu, giữ trạng thái ẩn, không tạo lại ID bị xóa, giữ câu tự thêm | Tự động | Đạt ở bản trước |
| DL-03 | Giữ lịch sử | Cập nhật bản có một lượt luyện và một lượt cũ | Sau cập nhật vẫn còn cả hai lượt | SQLite | Đạt ở bản trước |
| DL-04 | Đổi phiên bản SQLite | Mở CSDL thử từ v3, v6, v7, v8 và các biến thể v9 | Các kiểm tra nâng cấp và đồng bộ mức độ đều đạt | Tự động | Đạt ở bản trước |
| DL-05 | Kiểm tra kiểu | Nhập ID chuỗi, lớp 1.5, lựa chọn boolean hoặc thiếu lời giải EN | Từ chối dữ liệu không hợp lệ | Tự động | Đạt ở bản trước |
| DL-06 | Nhập nguyên khối | Nhập tệp có cả bản ghi đúng và sai vào kho trống | Không thêm dòng nào | Tự động | Đạt ở bản trước |
| DL-07 | Khôi phục bản xuất | Xuất 300 câu có câu ẩn rồi nhập vào kho thử trống | Bản xuất lần hai trùng nội dung, cờ ẩn được giữ | Tự động | Đạt ở bản trước |
| DL-08 | Công thức có dấu chia | Đối chiếu các câu 155, 181, 190, 202, 204, 229 với JSON | Giữ dấu chia trong từng ngôn ngữ, đủ bốn lựa chọn | Đối chiếu | Đạt ở bản trước |
| DL-09 | Tính nhất quán của tệp | Đếm mã, lớp, mức độ, bốn phương án và trường VI/EN | 300 mã, 25 câu mỗi lớp, không trống hoặc trùng phương án | Phân tích JSON | Đạt ở bản này |

## Luyện tập

| Mã | Ca kiểm thử | Điều kiện và thao tác | Kết quả mong đợi | Cách kiểm tra | Trạng thái |
| --- | --- | --- | --- | --- | --- |
| LT-01 | Chọn lớp | Chọn Tiểu học và lớp 1 | Hiện 25 câu, câu 1 hỏi 3 + 4 | Giao diện | Đạt ở bản trước |
| LT-02 | Sai và giải thích | Chọn 6 ở câu 1 và nộp đáp án | Báo sai, giải thích 3 + 4 = 7 | Giao diện | Đạt ở bản trước |
| LT-03 | Đúng và đổi ngôn ngữ | Chọn 7 ở câu 2, nộp rồi chuyển EN | Giữ trạng thái đúng, tiêu đề, nút và giải thích chuyển EN | Giao diện | Đạt ở bản trước |
| LT-04 | Nộp sớm | Nộp lớp 1 với 1 đúng, 1 sai và 23 câu trống | 1/25, thêm 24 câu cần ôn vào lớp trống danh sách | Giao diện + SQLite | Đạt ở bản trước |

## Thi thử

| Mã | Ca kiểm thử | Điều kiện và thao tác | Kết quả mong đợi | Cách kiểm tra | Trạng thái |
| --- | --- | --- | --- | --- | --- |
| TH-01 | Giới hạn và chống trùng | Từng lớp yêu cầu 26 câu từ 25 ID và 1 dòng lặp | Sinh đúng 25 mã riêng biệt | JVM | Đạt ở bản này |
| TH-02 | Chấm điểm | 12 lớp × 2 ngôn ngữ, mỗi tổ hợp làm đúng toàn bộ rồi đổi 1 sai và 1 bỏ trống | 24 bài 10/10, 24 bài có 23 đúng và 92% | JVM | Đạt ở bản này |
| TH-03 | Danh sách đánh dấu | Đánh dấu 2 câu với 1 câu đã trả lời rồi chọn câu 1 trong danh sách | Hiện hai trạng thái, quay đúng câu và giữ lựa chọn | Giao diện | Đạt ở bản trước |
| TH-04 | Tự nộp khi ở nền | Thi 1 phút, 1 đúng và 4 bỏ trống, bấm Home và chờ hết giờ | Lưu đúng 1 lượt, 2/10, 20%, có 5 bản ghi chi tiết | Giao diện + SQLite | Đạt ở bản trước |
| TH-05 | Hết giờ khi mở danh sách | Để danh sách đánh dấu mở đến hạn | Đóng hộp thoại và chuyển sang kết quả | Giao diện | Đạt ở bản trước |
| TH-06 | Nộp lặp | Kích hoạt hết giờ rồi gọi nộp tay trên cùng phiên | Tăng đúng một lượt thi | Tự động | Đạt ở bản trước |
| TH-07 | Lịch sử | Mở Thống kê, Lịch sử, chọn bài 1/5 | Xem câu đã chọn, lời giải và trạng thái bỏ trống | Giao diện | Đạt ở bản trước |
| TH-08 | Lượt thiếu chi tiết | Đọc lịch sử có lượt không có exam_answers | Chỉ cho xem lại lượt có đáp án được lưu | Tự động | Đạt ở bản trước |

## Thống kê

| Mã | Ca kiểm thử | Điều kiện và thao tác | Kết quả mong đợi | Cách kiểm tra | Trạng thái |
| --- | --- | --- | --- | --- | --- |
| TK-01 | Kiểm tra phép tính | Nạp 1/2 và 4/5 lớp 1 cùng 1/1 lớp 12 | Tất cả đúng 6/8 = 75%, điểm trung bình 23/3, cao nhất 10 | Tự động | Đạt ở bản trước |
| TK-02 | Lọc lớp | Lọc lớp 1 với mẫu trên | Điểm trung bình 6,5 và tỷ lệ đúng 5/7 | Tự động | Đạt ở bản trước |
| TK-03 | Lớp chưa có dữ liệu | Chọn lớp không có lượt trong Dashboard | Hiện trạng thái trống và số 0, không lỗi | Giao diện | Đạt ở bản trước |
| TK-04 | Chống trùng | Lưu cùng mã câu hai lần lớp 1 và một lần lớp 12 | Một mục cho từng lớp | Tự động | Đạt ở bản trước |
| TK-05 | Làm lại | Trả lời sai, sau đó đúng và mở lại CSDL | Sai giữ nguyên, đúng xóa đúng cặp, lớp khác không đổi | Tự động | Đạt ở bản trước |
| TK-06 | Giữ điểm gốc | Làm lại đúng câu Mùa Hạ sau bài thi 1/5 | Lớp 1 giảm 24 xuống 23 câu ôn, điểm gốc vẫn 1/5 | Giao diện + SQLite | Đạt ở bản trước |

## Quản trị

| Mã | Ca kiểm thử | Điều kiện và thao tác | Kết quả mong đợi | Cách kiểm tra | Trạng thái |
| --- | --- | --- | --- | --- | --- |
| QT-01 | Đăng nhập | Người quản trị nhập PIN đã tạo | Mở Dashboard, không yêu cầu PIN lần hai khi mở quản lý | Giao diện | Đạt ở bản trước |
| QT-02 | Đối chiếu Dashboard | Kho có một lượt luyện, một legacy và không có bài thi | Hiện 1 luyện, 1 lượt cũ, 0 thi, 0 câu ôn | Giao diện + SQLite | Đạt ở bản trước |
| QT-03 | Quản lý song ngữ | Mở nhóm lớp 1 và chuyển EN | 25 câu, tiêu đề và câu hỏi bằng tiếng Anh | Giao diện | Đạt ở bản trước |
| QT-04 | Thêm và tìm | Tạo câu thử ID trống kế tiếp, tìm ID | Hiện đúng 1 câu và lớp đã chọn | Giao diện | Đạt ở bản trước |
| QT-05 | Sửa và ẩn | Đổi câu thử từ trung bình sang khó, ẩn rồi hiện lại | Mức hard, trạng thái ẩn rồi hiện | Giao diện + SQLite | Đạt ở bản trước |
| QT-06 | Xóa | Xác nhận xóa riêng câu thử | Kho trở về 300 câu, khớp JSON gốc | Giao diện + SQLite | Đạt ở bản trước |
| QT-07 | Xuất và nhập trùng | Xuất bản sao, chọn nhập lại vào kho hiện tại | Bản xuất khớp đủ 300, báo ID trùng và giữ nguyên kho | Giao diện + SQLite | Đạt ở bản trước |
| QT-08 | Khóa đề | Đặt lớp 1 thành 3 câu, 1 phút, tắt công khai | Người học thấy cấu hình, nút bắt đầu bị khóa | Giao diện | Đạt ở bản trước |
| QT-09 | Vượt kho | Nhập 26 khi có 25 câu đang hiện | Từ chối lưu, cấu hình cũ giữ nguyên | Giao diện + SQLite | Đạt ở bản trước |
| QT-10 | Đọc lại khi quay về | Đổi cấu hình 3 câu đang khóa sang 5 câu công khai khi màn thi đang ở nền | Màn thi mở lại cho bắt đầu, số câu mặc định mới có hiệu lực | Tự động | Đạt ở bản trước |
| QT-11 | Xác thực âm tính | Trên thiết bị thử, nhập PIN ngắn và PIN sai, hủy rồi vào lại | Cảnh báo phù hợp, không mở quản lý khi chưa xác thực | Giao diện | Chưa chạy lại |

## Giao diện

| Mã | Ca kiểm thử | Điều kiện và thao tác | Kết quả mong đợi | Cách kiểm tra | Trạng thái |
| --- | --- | --- | --- | --- | --- |
| UI-01 | Màn hình hẹp | Mở cấu hình lớp 1 trên khung 320 dp, tăng cỡ chữ lên 130% | Nút chọn lớp dễ đọc, không mất chữ hoặc che nhau | Giao diện | Chưa chạy lại |
| UI-02 | Biểu đồ quản trị | Dùng khung hẹp, cuộn ngang đến lớp 12 | Đọc đủ nhãn và số lượt, vẫn cuộn dọc được | Giao diện | Chưa chạy lại |
| UI-03 | Đọc màn hình | Dùng TalkBack trên bảng số câu, đánh dấu một câu rồi trả lời | Đọc đúng số câu, trạng thái trả lời và đánh dấu | Trợ năng | Chưa chạy lại |
| UI-04 | Nội dung dài | Thử công thức và câu dài nhất ở VI/EN, mở bàn phím khi sửa | Không mất nội dung, cuộn được tới nút lưu | Giao diện | Chưa chạy lại |
| UI-05 | Tương phản trạng thái | Kiểm tra màu chữ và nền trong AppUi và các màn điểm | Tỷ lệ ít nhất 4,5 trên 1 cho các cặp chữ thường đã chọn | Tính toán | Đạt ở bản này |
