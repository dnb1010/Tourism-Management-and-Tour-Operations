# Kế hoạch kiểm thử chấp nhận hệ thống Web

Tài liệu này mô tả 20 ca kiểm thử xuyên suốt giao diện Web và API backend. Đây là kiểm thử chấp nhận thủ công; không thay thế các kiểm thử model/service Java trong thư mục `tests/`.

## Chuẩn bị môi trường

- Chạy trên bản sao dữ liệu kiểm thử, không dùng thư mục dữ liệu thật. Khởi động bằng `.\run-web.ps1` và mở `http://127.0.0.1:8080`.
- Dùng một thư mục dữ liệu mới cho WEB-02 và WEB-03 để kiểm tra thiết lập quản trị lần đầu. Các ca còn lại dùng cùng môi trường kiểm thử sau khi đã tạo admin.
- Dùng tài khoản riêng cho `ADMIN`, hai `CUSTOMER`, `OPERATOR` và `GUIDE`. Mật khẩu phải đáp ứng chính sách trong cấu hình.
- WEB-20 cần có một hồ sơ hướng dẫn viên và một phương tiện đang `ACTIVE`; giao diện hiện chỉ hiển thị danh mục này, không tạo hồ sơ hướng dẫn viên/phương tiện.
- Ghi kết quả thực tế và ngày chạy vào cột cuối sau mỗi lần thực hiện. Các ca dưới đây chưa được đánh dấu là đã chạy.

## Các ca kiểm thử

### WEB-01 — Mở trang và kiểm tra máy chủ

- **Vai trò/điều kiện:** Máy chủ đã khởi động bằng `run-web.ps1`.
- **Bước:** Mở trang chủ; kiểm tra giao diện được tải; mở `/api/health`.
- **Kết quả mong đợi:** Trang TourFlow và các tài nguyên CSS/JavaScript tải thành công; API trả trạng thái `ok`.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-02 — Thiết lập quản trị viên đầu tiên

- **Vai trò/điều kiện:** Kho dữ liệu kiểm thử chưa có quản trị viên.
- **Bước:** Mở trang; nhập tên đăng nhập, email và mật khẩu hợp lệ tại biểu mẫu thiết lập; gửi biểu mẫu.
- **Kết quả mong đợi:** Tài khoản `ADMIN` được tạo, người dùng vào trang Tổng quan; trạng thái thiết lập lần đầu chuyển sang hoàn tất.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-03 — Chặn thiết lập quản trị lần thứ hai

- **Vai trò/điều kiện:** WEB-02 đã hoàn tất.
- **Bước:** Đăng xuất rồi tải lại trang; thử mở lại biểu mẫu thiết lập hoặc gửi yêu cầu tạo admin lần nữa.
- **Kết quả mong đợi:** Giao diện hiển thị đăng nhập, không cho tạo admin thứ hai; tài khoản admin hiện có vẫn hoạt động.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-04 — Từ chối đăng nhập sai

- **Vai trò/điều kiện:** Đã có tài khoản kiểm thử.
- **Bước:** Nhập đúng tên đăng nhập nhưng mật khẩu sai; gửi biểu mẫu.
- **Kết quả mong đợi:** Hiện thông báo đăng nhập không thành công; không vào được hệ thống và không tạo phiên đăng nhập.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-05 — Đăng nhập admin và tải trang tổng quan

- **Vai trò/điều kiện:** Có tài khoản admin hợp lệ.
- **Bước:** Đăng nhập; mở lần lượt Tổng quan, Tour, Điểm đến, Đặt chỗ, Chuyến khởi hành, Tài khoản và Báo cáo.
- **Kết quả mong đợi:** Các trang tải dữ liệu hoặc hiển thị trạng thái rỗng rõ ràng; menu phù hợp với vai trò admin; không xuất hiện lỗi máy chủ.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-06 — Đăng xuất và từ chối phiên không hợp lệ

- **Vai trò/điều kiện:** Đang đăng nhập.
- **Bước:** Chọn Đăng xuất; sau đó thử mở lại một trang cần xác thực hoặc gọi `/api/session` mà không có cookie phiên.
- **Kết quả mong đợi:** Giao diện trở về đăng nhập; API không trả thông tin người dùng khi thiếu phiên hợp lệ.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-07 — Đăng ký tài khoản khách hàng

- **Vai trò/điều kiện:** Có email và tên đăng nhập chưa sử dụng.
- **Bước:** Chọn Đăng ký; nhập họ tên, số điện thoại, email, tên đăng nhập và mật khẩu hợp lệ; gửi biểu mẫu.
- **Kết quả mong đợi:** Tài khoản được tạo với vai trò `CUSTOMER`; giao diện vào trang Tổng quan khách hàng.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-08 — Từ chối đăng ký dữ liệu không hợp lệ hoặc trùng

- **Vai trò/điều kiện:** WEB-07 đã tạo một khách hàng.
- **Bước:** Thử đăng ký lại cùng tên đăng nhập; thử một lần nữa với email sai định dạng hoặc mật khẩu không đạt chính sách.
- **Kết quả mong đợi:** Mỗi lần gửi không hợp lệ đều bị từ chối, thông báo lỗi được hiển thị và không tạo thêm tài khoản.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-09 — Phân quyền giao diện và dữ liệu khách hàng

- **Vai trò/điều kiện:** Đăng nhập bằng `CUSTOMER`; có ít nhất hai khách hàng và một booking thuộc khách hàng khác.
- **Bước:** Kiểm tra menu; mở Đặt chỗ của tôi; thử gọi `/api/admin/accounts` với phiên khách hàng.
- **Kết quả mong đợi:** Menu khách hàng không hiện chức năng quản trị; danh sách chỉ có booking của chính khách hàng; API quản trị từ chối quyền truy cập.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-10 — Tạo điểm đến

- **Vai trò/điều kiện:** Đăng nhập admin.
- **Bước:** Mở Điểm đến, chọn Thêm điểm đến, nhập tên, quốc gia, khu vực và mô tả; lưu; tải lại trang.
- **Kết quả mong đợi:** Điểm đến xuất hiện trong danh sách với thông tin vừa nhập và trạng thái hoạt động.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-11 — Kiểm tra trường bắt buộc của điểm đến

- **Vai trò/điều kiện:** Đăng nhập admin.
- **Bước:** Mở biểu mẫu điểm đến, để trống tên hoặc quốc gia rồi gửi.
- **Kết quả mong đợi:** Trình duyệt hoặc backend chặn dữ liệu; không có điểm đến rỗng được lưu.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-12 — Tạo tour đang mở bán

- **Vai trò/điều kiện:** Đăng nhập admin.
- **Bước:** Mở Tour du lịch, nhập mã duy nhất, tên, số ngày, giá cơ bản và sức chứa hợp lệ; lưu.
- **Kết quả mong đợi:** Tour được hiển thị trong danh sách với thông tin chính xác và trạng thái `ACTIVE`.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-13 — Từ chối tour có thông số không hợp lệ

- **Vai trò/điều kiện:** Đăng nhập admin.
- **Bước:** Thử lưu tour với số ngày, giá hoặc sức chứa bằng 0; sau đó thử mã tour trùng nếu giao diện cho phép gửi.
- **Kết quả mong đợi:** Dữ liệu bị từ chối; danh sách không có tour mới sai thông tin hoặc mã trùng.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-14 — Tạo chuyến khởi hành cho tour

- **Vai trò/điều kiện:** Admin hoặc operator; đã có tour `ACTIVE`.
- **Bước:** Mở Chuyến khởi hành, tạo chuyến có ngày bắt đầu/kết thúc hợp lệ trong tương lai, sức chứa dương và số khách tối thiểu không vượt sức chứa.
- **Kết quả mong đợi:** Chuyến được lưu, liên kết đúng tour và hiển thị sức chứa cùng số chỗ còn.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-15 — Từ chối lịch khởi hành không hợp lệ

- **Vai trò/điều kiện:** Admin hoặc operator.
- **Bước:** Gửi chuyến có ngày kết thúc trước ngày bắt đầu hoặc số khách tối thiểu lớn hơn sức chứa.
- **Kết quả mong đợi:** Hệ thống báo lỗi; chuyến sai không xuất hiện trong danh sách.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-16 — Không cho đặt tour chưa có chuyến mở

- **Vai trò/điều kiện:** Có một tour `ACTIVE` chưa có chuyến nhận đặt chỗ; đăng nhập khách hàng.
- **Bước:** Mở danh sách tour và chọn Đặt chỗ cho tour đó.
- **Kết quả mong đợi:** Giao diện thông báo tour chưa có chuyến khởi hành nhận đặt; không tạo booking.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-17 — Tạo booking với nhiều hành khách

- **Vai trò/điều kiện:** Khách hàng có một tour và chuyến tương lai đang mở, còn đủ chỗ.
- **Bước:** Chọn Đặt chỗ; chọn chuyến; nhập hai hành khách hợp lệ; gửi biểu mẫu.
- **Kết quả mong đợi:** Booking được tạo ở trạng thái `PENDING`; số hành khách và số tiền hiển thị đúng; booking xuất hiện trong danh sách của khách hàng này.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-18 — Thanh toán tiền cọc và cập nhật báo cáo

- **Vai trò/điều kiện:** WEB-17 có booking `PENDING`; cổng thanh toán mô phỏng đang hoạt động.
- **Bước:** Khách hàng chọn Đặt cọc và xác nhận; sau đó admin mở Báo cáo.
- **Kết quả mong đợi:** Giao dịch được ghi nhận; khi tổng đã trả đạt tiền cọc, booking chuyển `CONFIRMED`; số liệu đặt chỗ và tiền đã thanh toán trên báo cáo được cập nhật.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-19 — Hủy booking và kiểm tra quyền sở hữu

- **Vai trò/điều kiện:** Có booking `PENDING` hoặc `CONFIRMED` của khách hàng A; đăng nhập khách hàng A và B lần lượt.
- **Bước:** A chọn Hủy và xác nhận; B thử mở/thao tác booking của A qua API bằng phiên của B.
- **Kết quả mong đợi:** Booking của A chuyển `CANCELLED`, thông báo hoàn tiền theo chính sách; B không xem hoặc thao tác được booking của A; booking đã hủy không còn nút thanh toán/hủy.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

### WEB-20 — Kiểm thử liên thông điều hành, hướng dẫn viên và sự cố

- **Vai trò/điều kiện:** Có chuyến thử nghiệm, một hướng dẫn viên và một phương tiện `ACTIVE`; admin đã tạo tài khoản operator và guide liên kết đúng hồ sơ.
- **Bước:** Operator đăng nhập, phân công guide/phương tiện và tạo kế hoạch; guide đăng nhập, ghi tiến độ và báo cáo sự cố; operator mở danh sách sự cố và đánh dấu đã xử lý.
- **Kết quả mong đợi:** Phân công và kế hoạch xuất hiện đúng chuyến; guide chỉ thấy chuyến được phân công; tiến độ và sự cố được lưu; trạng thái sự cố chuyển sang `RESOLVED` sau thao tác operator.
- **Kết quả thực tế:** ☐ Đạt ☐ Không đạt — Ngày: ______

## Ghi chú kết quả

Các ca này là kịch bản nghiệm thu Web, chưa phải kết quả chạy tự động. Khi thực thi, ghi lại trình duyệt, phiên bản ứng dụng, dữ liệu dùng, trạng thái Đạt/Không đạt và ảnh chụp lỗi nếu có.
