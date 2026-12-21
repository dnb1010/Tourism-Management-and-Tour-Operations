# Frontend web TourFlow

Frontend gồm `index.html`, `styles.css` và `app.js`. Các request dùng `fetch` tới API cùng origin do `WebAppServer` phục vụ.

Từ thư mục gốc dự án, chạy PowerShell:

```powershell
.\run-web.ps1
```

Sau khi Java biên dịch và máy chủ khởi động, mở `http://127.0.0.1:8080`. Máy chủ phục vụ cả frontend và `/api`; không mở tệp HTML bằng `file://`.

## Đăng nhập và quyền

- Nếu chưa có quản trị viên đang hoạt động, trang thiết lập lần đầu cho phép tạo tài khoản ADMIN.
- Khách hàng có thể tự đăng ký. Các tài khoản khác do quản trị viên tạo và gán vai trò.
- API xác định vai trò từ tài khoản đã đăng nhập; lựa chọn vai trò không nằm trong frontend.
- Cookie phiên là `HttpOnly`, `SameSite=Strict`; JavaScript không đọc hoặc lưu token phiên.

## Lưu trữ và giới hạn hiện tại

Các thay đổi nghiệp vụ được ghi vào các tệp JSON trong `data/`. Phiên đăng nhập nằm trong RAM và hết hạn sau tối đa 8 giờ. Việc đồng bộ ghi bảo vệ một tiến trình backend duy nhất; JSON không thay thế cơ sở dữ liệu khi cần triển khai nhiều máy chủ hoặc tải lớn.

Thanh toán đang dùng cổng mô phỏng `MockPaymentGateway`. Cần tích hợp cổng thanh toán thật trước khi xử lý giao dịch thật. Khi triển khai qua HTTPS, chạy Java với `-Dtour.web.secureCookies=true` để thêm thuộc tính `Secure` cho cookie.

flowchart TD
    %% Đối tác ngoài (External Entities)
    KH["Khách hàng"]
    NCC["Nhà cung cấp"]
    NV["Người bán hàng"]
    QL["Người quản lý"]

    %% Các kho dữ liệu (Data Stores)
    D1[("D1: SanPham")]
    D2[("D2: NguoiDung")]
    D3[("D3: HoaDonBan")]
    D4[("D4: HoaDonNhap")]

    %% Các chức năng (Processes)
    P1(("1.0 Quản lý sản phẩm<br/>& người dùng"))
    P2(("2.0 Lập & quản lý<br/>hóa đơn bán"))
    P3(("3.0 Quản lý<br/>nhập hàng"))
    P4(("4.0 Tra cứu<br/>& tìm kiếm"))
    P5(("5.0 Thống kê<br/>& báo cáo"))

    %% 1.0 Quản lý sản phẩm & người dùng
    QL -->|"Thông tin SP mới, Tài khoản"| P1
    P1 -->|"Ghi dữ liệu sản phẩm"| D1
    P1 -->|"Ghi dữ liệu tài khoản"| D2

    %% 2.0 Lập & quản lý hóa đơn bán
    KH -->|"Yêu cầu mua hàng"| P2
    NV -->|"Yêu cầu lập hóa đơn"| P2
    P2 -->|"Tra cứu giá, tồn kho"| D1
    D1 -.->|"Trả kết quả tra cứu"| P2
    P2 -->|"Trừ số lượng tồn"| D1
    P2 -->|"Lưu hóa đơn bán mới"| D3
    P2 -->|"Hóa đơn bán hàng"| KH
    P2 -->|"Hóa đơn đã in"| NV

    %% 3.0 Quản lý nhập hàng
    QL -->|"Yêu cầu nhập hàng"| P3
    NCC -->|"Hóa đơn nhập"| P3
    P3 -->|"Lưu đơn nhập hàng"| D4
    P3 -->|"Tăng số lượng tồn"| D1
    P3 -->|"Đơn đặt hàng nhập"| NCC

    %% 4.0 Tra cứu & tìm kiếm
    NV -->|"Từ khóa tìm kiếm"| P4
    KH -->|"Từ khóa tìm kiếm"| P4
    P4 -->|"Truy vấn thông tin"| D1
    D1 -.->|"Trả kết quả truy vấn"| P4
    P4 -->|"Truy vấn thông tin"| D3
    D3 -.->|"Trả kết quả truy vấn"| P4
    P4 -->|"Kết quả tìm kiếm"| NV
    P4 -->|"Kết quả tìm kiếm"| KH

    %% 5.0 Thống kê & báo cáo
    QL -->|"Yêu cầu báo cáo"| P5
    P5 -->|"Tổng hợp dữ liệu"| D1
    D1 -.->|"Dữ liệu tồn kho"| P5
    P5 -->|"Tổng hợp dữ liệu"| D3
    D3 -.->|"Dữ liệu bán hàng"| P5
    P5 -->|"Tổng hợp dữ liệu"| D4
    D4 -.->|"Dữ liệu nhập hàng"| P5
    P5 -->|"Báo cáo doanh thu & tồn kho"| QL

    %% Định dạng style màu sắc phân biệt
    style P1 fill:#d5e8d4,stroke:#82b366
    style P2 fill:#d5e8d4,stroke:#82b366
    style P3 fill:#d5e8d4,stroke:#82b366
    style P4 fill:#d5e8d4,stroke:#82b366
    style P5 fill:#d5e8d4,stroke:#82b366

    style D1 fill:#fff2cc,stroke:#d6b656
    style D2 fill:#fff2cc,stroke:#d6b656
    style D3 fill:#fff2cc,stroke:#d6b656
    style D4 fill:#fff2cc,stroke:#d6b656

    style KH fill:#dae8fc,stroke:#6c8ebf
    style NCC fill:#dae8fc,stroke:#6c8ebf
    style NV fill:#dae8fc,stroke:#6c8ebf
    style QL fill:#dae8fc,stroke:#6c8ebf
