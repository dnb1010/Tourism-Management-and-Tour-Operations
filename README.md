# Hệ thống Quản lý Du lịch và Điều hành Tour

Ứng dụng Java gồm các phân hệ quản lý tour, đặt chỗ và thanh toán, chuyến khởi hành, tài nguyên điều hành, tài khoản và báo cáo. Giao diện web sử dụng HTML, CSS và JavaScript thuần; backend dùng các service nghiệp vụ hiện có và lưu dữ liệu vào JSON trong thư mục `data/`.

## Chạy giao diện web

Yêu cầu JDK có `java` và `javac` trong `PATH`. Tại thư mục gốc dự án, mở PowerShell và chạy:

```powershell
.\run-web.ps1
```

Mở `http://127.0.0.1:8080`. Lần đầu, hệ thống sẽ yêu cầu tạo tài khoản quản trị viên. Khách hàng có thể tự đăng ký sau khi máy chủ chạy.

Để đổi cổng nghe:

```powershell
.\run-web.ps1 -WebPort 8081
```

`run-web.ps1` chỉ bind vào `127.0.0.1` mặc định. Khi chạy sau reverse proxy HTTPS, có thể bật cookie Secure bằng `run-web.ps1 -SecureCookies`.

Mặc định máy chủ chỉ nhận kết nối trên máy đang chạy ứng dụng. Không mở cổng ra mạng công cộng nếu chưa đặt HTTPS và cấu hình cookie bảo mật phù hợp.

## Dữ liệu và phiên đăng nhập

- Tour, chuyến khởi hành, đặt chỗ, giao dịch và các thực thể khác được lưu tại các tệp JSON dưới `data/`.
- Mật khẩu được băm trước khi lưu. API không trả về trường mật khẩu hoặc mật khẩu băm.
- Phiên đăng nhập dùng cookie `HttpOnly`, có thời hạn tối đa 8 giờ. Token phiên được lưu trong bộ nhớ máy chủ, vì vậy khởi động lại máy chủ sẽ yêu cầu đăng nhập lại.
- `SessionContext` giữ trạng thái riêng theo từng luồng HTTP request; dữ liệu request được xóa khỏi luồng sau khi xử lý. Các thao tác ghi được tuần tự hóa trong một tiến trình để tránh ghi đè tệp JSON khi nhiều tài khoản cùng sử dụng.
- Chạy một máy chủ Java duy nhất trên cùng thư mục `data/`. Không chạy nhiều tiến trình backend cùng lúc trên các tệp JSON này.
- Cổng thanh toán hiện dùng `MockPaymentGateway`; giao dịch trình diễn được ghi vào JSON nhưng không thu tiền thật.

## API chính

- `GET /api/health`, `GET /api/setup/status`
- `POST /api/auth/login`, `POST /api/auth/register`, `POST /api/auth/logout`, `GET /api/session`
- `GET/POST /api/tours`, `GET/POST /api/destinations`, `GET /api/departures`, `GET /api/bookings`
- `POST /api/bookings`, `POST /api/bookings/{id}/payments`, `POST /api/bookings/{id}/cancel`
- `POST /api/departures`, `POST /api/departures/{id}/workflow`
- `GET/POST /api/operation/plans`, `GET /api/operation/resources`
- `POST /api/operation/guide-assignments`, `POST /api/operation/vehicle-assignments`
- `GET/POST /api/progress`, `GET/POST /api/incidents`
- `GET/POST /api/admin/accounts`, `PATCH /api/admin/accounts/{id}/role`, `POST /api/admin/accounts/{id}/lock`, `POST /api/admin/accounts/{id}/unlock`
- `GET /api/admin/roles`, `GET /api/reports/summary`

Frontend được phục vụ cùng origin với API, nên không cần cấu hình CORS. Không mở `web/index.html` trực tiếp bằng `file://`; hãy chạy máy chủ bằng `run-web.ps1`.

## Chạy kiểm thử

```powershell
.\run-tests.ps1
```
