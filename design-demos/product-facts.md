# Nguồn sự thật

- Runtime/source hiện tại là authority cho Calculator: app/build.gradle.kts, gradle/libs.versions.toml, CalculatorEngine.java, MainActivity.java, HistoryStore.java, HistorySheet.java và resources.
- Font tải trực tiếp từ kho Google Fonts `https://raw.githubusercontent.com/google/fonts/main/ofl/bevietnampro/` ngày 2026-12-03; giữ OFL.txt bên cạnh bốn TTF. Font được kiểm tra bằng fontTools thay vì chỉ dựa tên file.
- Logo lấy trực tiếp từ mipmap xxxhdpi trong repo, đã mở để xem. Không thay bằng asset từ web.
- Lệnh web search có thử nhưng endpoint trả lỗi HTTP 400 Unknown parameter metadata. Không lấy lỗi đó làm chứng cứ cho phiên bản SDK hay chất lượng thiết kế bên ngoài.
- Calcbot/Tydlig chỉ là ứng viên tham chiếu chưa lựa chọn; không khẳng định đã xem screenshot hoặc đo thiết kế của chúng. Ba bản được dựng từ source/brand của Calculator và cơ chế thiết kế mô tả trong directions.md.
- Không viện dẫn benchmark iOS, 60/120 FPS, giải thưởng hoặc độ chính xác scientific chưa được đo/kiểm chứng.
