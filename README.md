# ShakeLab (AccelTester) — Android Project

Ứng dụng kiểm thử thuật toán phát hiện rung/lắc (Shake Detection) trên Android chưa root, tối ưu cho **OPPO A16 (CPH2275 - Android 11 / ColorOS V11.1, RAM 4GB)**.

## Tính năng đã tích hợp sẵn (MVP + V2 + V3 cơ bản)
- **Nhóm 1 (Input Source Control):** Bật/tắt cảm biến vật lý `Sensor.TYPE_ACCELEROMETER`, hợp nhất chung pipeline với bộ phát xung giả lập.
- **Nhóm 2 (Shake Simulator Engine):** Lắc đơn 1 lần (`Single Shake`), Rung lặp liên tục (`Continuous Loop`), 3 mức cường độ (`Nhẹ`, `Vừa`, `Mạnh`).
- **Nhóm 3 (Algorithm Tuning):** Thanh trượt chỉnh `G-Force Threshold` (1.2G–5.0G), `Debounce Time` (100ms–2000ms), `Loop Frequency` (1–15 Hz).
- **Nhóm 4 (Real-time Monitor & Feedback):** Hiển thị X/Y/Z và G-Force sống, biểu đồ sóng `WaveformView` vẽ bằng Canvas (Ring Buffer 0-GC), rung phản hồi (`Vibrator` tương thích API 30), nháy màu màn hình, nhật ký chi tiết, nút Reset và xuất file `.csv` qua Storage Access Framework (không cần cấp quyền bộ nhớ).

## Hướng dẫn mở & chạy trên OPPO A16
1. Giải nén file `ShakeLab_Android_Project.zip`.
2. Mở **Android Studio** -> `Open` -> chọn thư mục `ShakeLab`.
3. Chờ Gradle Sync hoàn tất.
4. Trên điện thoại **OPPO A16**: vào `Cài đặt` -> `Giới thiệu về điện thoại` -> `Phiên bản` -> chạm 7 lần vào `Số bản dựng` -> quay lại `Cài đặt bổ sung` -> `Tùy chọn nhà phát triển` -> bật **Gỡ lỗi USB (USB Debugging)**.
5. Cắm cáp USB vào máy tính, chọn thiết bị `OPPO CPH2275` trên Android Studio và bấm **Run (Shift + F10)**.
