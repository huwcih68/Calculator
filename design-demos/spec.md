# Calculator — đầu vào chung cho ba hướng

Ngày khảo sát: 2026-12-03. Phạm vi bước này: kiểm tra source, kiểm thử baseline và bản thử thị giác để chọn hướng theo huashu-design. Chưa đổi giao diện production.

- Ứng dụng thực: Java 11 + XML + ViewBinding, minSdk 26, compile/target SDK 37, AGP 9.5.1 theo source. Không nâng SDK hay đổi kiến trúc.
- Giữ logo mipmap hiện có, dấu hiệu thương hiệu tím và CalculatorEngine/HistoryStore.
- Font Be Vietnam Pro Regular 400, Medium 500, SemiBold 600, Bold 700; chữ số tabular nếu font hỗ trợ, kết quả căn phải và co chữ.
- Đã kiểm tra bốn TTF bằng fontTools: không có GSUB tnum và độ rộng mặc định của 0–9 khác nhau. Khi triển khai AnimatedNumberDisplay native, cần bố trí digit vào slot có độ rộng cố định theo chữ số rộng nhất; chỉ đặt fontFeatureSettings="tnum" sẽ không giải quyết được việc rung số. Không sửa font gốc hoặc đổi sang font khác.
- Cùng nội dung: `1250 × 3 + 480 = 4230`. Lịch sử trong bản thử là dữ liệu minh họa; không đọc dữ liệu cá nhân.
- Định dạng so sánh chung: board 1600 × 1240, bốn màn Android gồm main, history, theme còn lại, settings. Bản thử tự chứa font/logo và mở offline; không React/CDN/WebView.
- Sản phẩm cuối phải triển khai Java/XML native. HTML chỉ là tài liệu chọn thiết kế, không thuộc APK.
- Các phím: AC, ±, %, xóa riêng, số, dấu thập phân, bốn toán tử, =. ± và % cần triển khai semantics ở lớp điều phối, không nhét vào Custom View.
- Không thêm khoa học trong đợt này: parser chưa hỗ trợ ngoặc/hàm, chỉ bổ sung nếu được kiểm chứng đầy đủ ở giai đoạn sau.
- Motion native dự kiến: press 90 ms / .92; release spring khoảng 180 ms; operator 300 ms; digit 150 ms; result 320 ms; sheet 350 ms; theme 420 ms; entrance 520 ms.
- Input phải phản hồi trong cùng lượt sự kiện; xử lý CANCEL, không callback trễ làm ghi đè chữ mới; reduced motion, TalkBack, system insets và landscape là điều kiện nghiệm thu.

Form bắt nguồn từ công việc: vùng trên đọc phép tính và kết quả; vùng dưới là bộ điều khiển bằng ngón tay. Ba hướng khác nhau ở sự tách phím, cấu trúc bề mặt và cách nhóm toán tử.
