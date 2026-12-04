# Calculator UI system

## Phạm vi và luồng hiện có

Calculator là ứng dụng Android native dùng Java, XML ViewBinding và Material 3.
Màn chính hỗ trợ biểu thức số học `+`, `−`, `×`, `÷`, số thập phân, xóa từng ký tự,
xóa toàn bộ, tính lặp, sao chép kết quả và giữ trạng thái khi xoay màn hình. Lịch sử
được lưu cục bộ, có nhóm theo ngày, chọn/xóa nhiều mục và khôi phục biểu thức. Không
có bộ nhớ hay chế độ khoa học trong codebase hiện tại.

## Quyết định giao diện

- Bộ mặt: flat, tối giản, nền trung tính và bề mặt phẳng; không dùng glass, glow hoặc
  gradient trang trí.
- Màu nhấn: violet dùng chung cho toán tử, kết quả, nút bằng, trạng thái chọn và
  hành động chính trong lịch sử. Màu lỗi chỉ dùng cho lỗi phép tính và xóa lịch sử.
- Nút số dùng bề mặt sáng/tối riêng; phím chức năng dùng tông trung tính; toán tử dùng
  vùng màu nhấn nhạt; phím `=` dùng màu nhấn đặc để tạo điểm kết thúc rõ ràng.
- Bo góc, khoảng cách, cỡ chữ và thời lượng chuyển động được tập trung trong
  `res/values/colors.xml`, `styles.xml`, `dimens.xml` và `integers.xml`.
- Màn dọc ưu tiên vùng hiển thị phía trên và keypad 4 cột ở dưới. Màn ngang chia
  vùng hiển thị bên trái và keypad bên phải để không làm phím quá nhỏ.
- Theme sáng/tối dùng cùng vai màu và tự theo cấu hình hệ thống.

## Motion và accessibility

Phím nén 92% và nhả bằng lò xo; cột toán tử có indicator metaball, chữ số cuộn độc lập.
Sau khi bấm `=`, AnimatorSet phối hợp ripple, expression lift và result bounce trong
380 ms; khi hệ thống tắt animation, trạng thái được hiển thị ngay. Chi tiết component,
vòng đời và kiểm thử được ghi trong `MOTION.md`. Khay lịch sử dùng transition của
bottom sheet và ripple/focus rõ ràng.
Kết quả có live region và hành động long-press để sao chép. Bàn phím phần cứng hỗ
trợ chữ số, toán tử, Enter, `=`, Delete và Escape.

## Màn đã cập nhật

- `activity_main.xml` và `layout-land/activity_main.xml`: vùng hiển thị, keypad,
  phân vai phím, khả năng co chữ cho biểu thức dài.
- `MainActivity.java`: keyboard input, theme insets, animation kết quả và màu lỗi.
- `HistorySheet.java` và `HistorySelectionView.java`: token theme, ripple và motion
  dùng chung.
- `KeyFeedback.java`, `LiquidOperatorIndicator.java`, `AnimatedNumberDisplay.java`,
  `ResultMotion.java`: hiệu ứng tương tác, hủy an toàn và tôn trọng reduced motion.

