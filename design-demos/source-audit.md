# Calculator — source audit và kiểm thử baseline

Ngày: 2026-12-03. Báo cáo mô tả source thực trước khi triển khai hướng UI mới. Những thay đổi đã có sẵn trong working tree không được coi là do lượt này tạo ra.

## Kiến trúc đang có

| Thành phần | Trách nhiệm thực tế | Hướng xử lý sau khi chọn thiết kế |
|---|---|---|
| MainActivity.java | ViewBinding, điều phối input, lỗi, keyboard, render, instance state | Giữ điều phối; tách rendering/motion/settings khỏi xử lý phép tính |
| CalculatorEngine.java | Recursive descent: expression → term → signed decimal; BigDecimal DECIMAL64 | Tận dụng nguyên trạng; không đưa parser vào Custom View |
| KeyFeedback.java | .94 press + release, cancel, stop/dispose, system animator flag | Mở rộng component sẵn có cho spring/haptic/sound thay vì tạo class trùng |
| HistoryStore.java | SQLiteOpenHelper singleton; expression/result/time; một IO executor và main callbacks | Giữ schema và cơ chế lưu, không tạo kho lịch sử khác |
| HistorySheet.java | Material bottom sheet, date grouping/pinned heading, multi-select/delete, recall, animation | Bổ sung confirm xóa tất cả, copy từng dòng, font mới, item entrance |
| HistorySelectionView.java | Canvas/Paint/Path và ValueAnimator cho tick/fill | Giữ component; dùng cùng motion/theme tokens |
| layout + layout-land/activity_main.xml | ConstraintLayout + GridLayout 4×5, hai bố cục portrait/landscape | Nâng cấp cả hai XML, không đổi Activity chỉ để xoay |
| values / values-night | Theme theo hệ thống, palette tím, style MaterialButton, motion integers | Giữ vai màu; bổ sung lựa chọn theme và lưu preference |
| Tests | 3 engine test, 1 example unit; 13 instrumentation tests | Đã thêm 6 engine regression tests độc lập |

Cấu hình lấy trực tiếp từ Gradle source: Java 11, minSdk 26, compileSdk/targetSdk 37, AGP 9.5.1, Material 1.14.0, AppCompat 1.8.0, Activity 1.13.0. Đây là cấu hình dự án, không phải lời khuyên nâng lên bản mới nhất. Không sửa dependencies, wrapper hoặc SDK trong bước này. Source app là Java/XML; dependency activity-ktx không có nghĩa app chứa Kotlin source.

## Logic tính toán đã xác minh

- Có thứ tự nhân/chia trước cộng/trừ; phép cùng cấp tính từ trái sang phải.
- Hỗ trợ × ÷ − và * / -; âm ở đầu số, dấu thập phân, phép toán chuỗi.
- Chia cho 0 ném ArithmeticException; Activity đổi thành thông báo bản địa hóa.
- Dữ liệu sai không được bỏ qua phần dư: `2.3.4`, input rỗng, dấu toán tử cuối đều bị từ chối.
- Sau `=`, nhấn toán tử tiếp tục từ kết quả; nhấn số bắt đầu mới. Nhấn `=` lại hiện chỉ tính lại expression, chưa lặp toán hạng cuối theo kiểu một số máy tính vật lý.
- Parser chưa hỗ trợ %, ± như hành động UI, ngoặc, hàm khoa học, bộ nhớ. Không đưa các phím khoa học giả vào bản native.
- DECIMAL64 làm tròn **phép toán** ở 16 chữ số có nghĩa. Literal chưa qua phép toán được giữ dài. Ví dụ `99999999999999999998+1` hiện trả về `100000000000000000000`; kết quả toán học nguyên chính xác là `99999999999999999999`. Bộ test cũ đã mong đợi kết quả làm tròn này. Regression mới ghi rõ chính sách, không giả vờ rằng đây là arithmetic không giới hạn độ chính xác.
- Không đổi chính sách precision trong đợt khảo sát UI. Khi triển khai phải giữ nguyên chuỗi kết quả engine, không animate qua những giá trị trung gian khác và không tính lại bằng float/double để hiển thị.

## Những khoảng thiếu UI/UX so với yêu cầu

1. Font hiện là sans/sans-serif; Times New Roman tồn tại trong res/font nhưng không phải Be Vietnam Pro. HistorySheet còn tự tạo sans-serif nên chỉ đổi XML sẽ không đồng bộ toàn app.
2. Portrait có hint expression nhưng result trống ở idle; biểu thức cố định 32sp và ellipsize start. Landscape expression/result còn căn trái. Auto-size result có min 28sp và ellipsis nên vẫn cần phương án cho chuỗi rất dài.
3. AC và 0 hiện chiếm hai cột. Chưa có phím ±/% hoặc settings/theme action.
4. Chưa có pending operator model/indicator. Phải suy từ state tính toán ở Activity, không để Custom View tự đoán độc lập.
5. KeyFeedback dùng DecelerateInterpolator, không có spring overshoot, lựa chọn rung/âm thanh hay đổi surface có chủ đích.
6. Render đặt lại toàn chuỗi TextView; chưa có per-glyph animation, clear transition, preview hay error shake. Result animation hiện 240 ms, không có pulse riêng cho dấu bằng.
7. Không có entrance stagger. Cần chỉ chạy đầy đủ lần tạo ban đầu, vẫn nhận input và dừng đúng lifecycle.
8. Theme chỉ theo hệ thống; chưa có UI đổi manual, persistence hay circular reveal/crossfade.
9. HistoryStore đã lưu đủ expression/result/timestamp trên disk và off-main-thread. UI có recall và multi-delete nhưng chưa có copy mỗi item, chưa show giờ từng mục, chưa xác nhận trước clear-all.
10. Instance state đã giữ expression/result/evaluated/error khi xoay. Chưa có persistence bản nháp cho cold launch sau khi người dùng đóng app chủ động; nên bổ sung preferences có version và không ghi DB trên main thread.

## Kết quả chạy thật

| Lệnh | Kết quả |
|---|---|
| `gradlew.bat testDebugUnitTest assembleDebug --console=plain` | BUILD SUCCESSFUL baseline |
| `gradlew.bat testDebugUnitTest --console=plain` sau thêm regression | BUILD SUCCESSFUL; 10 tests, 0 failures, 0 errors |
| `gradlew.bat connectedDebugAndroidTest --console=plain` lần đầu | 13 tests, 11 failures: Activity chưa RESUMED khi emulator đang Asleep |
| Đánh thức bằng KEYCODE_WAKEUP, dismiss-keyguard, chạy lại connected tests | BUILD SUCCESSFUL; 13 tests, 0 failures, 0 errors trên Pixel_10_Pro_XL, Android 17 |
| Cài debug APK và mở MainActivity sau test | adb install Success; Activity COLD launch Status ok |
| Kiểm tra bản thử qua installed Edge/CDP | 3 bản load offline, font/logo tải được, nhập/precedence/recall/theme/switch pass, không tràn ngang 390px, reduced motion pass, 0 JS errors |

Đây là test baseline của app hiện hữu, **không phải** kết quả nghiệm thu native UI mới. Không có đo frame timing/120 FPS hoặc profiling memory, nên chưa khẳng định đạt các mức đó.

Artifacts: `verification/before.png` là ảnh native emulator thực; `dir-*.png` là bản thử thiết kế bằng trình duyệt. Test report native nằm trong `app/build/reports/tests/testDebugUnitTest/` và `app/build/reports/androidTests/connected/debug/`. Chi tiết preview trong `verification/preview-tests.json`.

## File do bước này thêm

- `app/src/test/java/vn/edu/course/calculator/CalculatorEngineRegressionTest.java` — 6 test method, nhiều ca assertion.
- `design-demos/` — spec, audit, brand/font assets/license, sáu direction cards, ba HTML tự chứa và ảnh render, generator, verifier, polish log.

Chưa thay Java/XML production. Chưa thêm SpringAnimation, LiquidOperatorIndicator native, AnimatedNumberDisplay native hoặc ThemeManager. Những phần này đi sau lựa chọn thiết kế theo skill được người dùng yêu cầu.
