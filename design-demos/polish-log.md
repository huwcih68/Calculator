# Polish log — ba hướng Calculator

Đã dùng ảnh thật render ở Edge và mở ảnh để kiểm tra, không đánh giá chỉ từ CSS. `polish.py shot` và `design_lint.py check` đã gọi nhưng tự skip do thiếu Python Playwright. Không cài browser mới; thay bằng installed Edge headless + CDP (`render_verify.py`) và kiểm tra tương tác/ảnh trực tiếp. Không báo các script skip là đã pass.

## Round 1 — quan sát từ dir-1/2/3.png

Ảnh đầu được giữ tại `verification/dir-N-round-1.png`.

- Midnight Orbit: footer bị cắt ở viewport 1140; thiết bị hero chưa đủ rõ vai chính; nút history/header có vùng chạm hẹp.
- Pearl Studio: cùng thứ tự board với Orbit làm khó nhận khác biệt; footer bị cắt; copy/delete và toggle nhìn nhỏ.
- Liquid Rail: dock có góc dưới vuông không khớp vùng app; indicator mới đổi fill nên chưa diễn đạt chuyển làn; board còn quá giống nhịp Orbit.

## Chỉnh sau khi xem

- Board chung tăng lên 1600×1240 để footer hiển thị đủ. Hero rộng hơn, ba màn phụ vẫn >=300px.
- Pearl đổi nhịp sắp màn, giữ main light, dark companion và settings gần nhau. Liquid đặt hero giữa history và light companion.
- Liquid dock bo cả bốn góc; bổ sung indicator thật ở lớp dưới icon, chuyển vị trí và biến dạng 300 ms, hủy animation cũ, tôn trọng reduced motion.
- Header icon, text actions, history row actions và toggle có vùng chạm ít nhất 48px; thumb toggle vẫn giữ tỷ lệ gọn. Đây là đơn vị preview CSS; khi native phải nghiệm thu lại 48dp.
- Màu destructive trong dark nâng độ sáng. Kết quả/biểu thức không đổi khi chọn theme.
- Kiểm tra tương tác phát hiện recall chứa khoảng trắng; chuẩn hóa khi khôi phục, không ghi đè hoặc làm thay đổi bất cứ dữ liệu native nào.

## Round 2 — kiểm tra cuối

Ảnh cuối: `dir-1.png`, `dir-2.png`, `dir-3.png`; so sánh đầu/cuối: `verification/dir-N-polish-comparison.jpg`.

- Kiểm tra font/logo offline và bốn weight.
- Kiểm tra nhập, thứ tự phép toán demo, nối phép tính, delete, lỗi chia 0, mở/recall lịch sử, đổi theme và switch state.
- Kiểm tra reduced motion, touch target và viewport 390px không tràn ngang.
- Kết quả ghi máy đọc được tại `verification/preview-tests.json`.
- Đã mở lại cả ba ảnh cuối 1600×1240: footer hiện đủ; history actions không đè số; nhịp board khác nhau; dock Liquid không còn góc vuông dưới. Đã xem thêm ảnh mobile và ảnh baseline emulator để phân biệt prototype với app thực.
- Font kiểm tra thực tế không có tabular alternate; spec đã ghi rõ cần fixed digit slots ở native implementation thay vì nhận rằng CSS tnum đã giải quyết được.

Chưa có lựa chọn thiết kế của người dùng. Không dựng file direction-approved.md giả và không tiến hành thay đổi UI production trước gate.
