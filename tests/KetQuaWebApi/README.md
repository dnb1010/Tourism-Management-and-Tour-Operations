# Kiểm thử Web và API ngày 24/12/2026

**113/114 ID đạt sau sửa.** Ca API-S08 còn thiếu bước chờ máy chủ tự hết hạn phiên sau 8 giờ. Không có ca đã kết luận FAIL ở lượt hồi quy. Đây là kết quả trong phạm vi dữ liệu giả và các biến thể ghi dưới đây.

| Mốc | PASS | FAIL | BLOCKED | NOT RUN | Tổng |
|---|---:|---:|---:|---:|---:|
| Trước sửa | 98 | 15 | 1 | 0 | 114 |
| Web sau sửa | 37 | 0 | 0 | 0 | 37 |
| API sau sửa | 76 | 0 | 1 | 0 | 77 |
| Sau sửa | 113 | 0 | 1 | 0 | 114 |

- [Kế hoạch và đối chiếu tĩnh](../WebApiReviewAndTestCases.vi.md) nêu tiền điều kiện, bộ dữ liệu, bước và mong đợi trước sửa. Các dự báo R1–R6 trong kế hoạch được giữ nguyên. Bảng bên dưới phản ánh kết quả thực nghiệm. Nhãn đề xuất trong kế hoạch là tiêu chí dùng khi đánh giá những sai lệch nghiệp vụ.
- [Chương 5 trong bản PDF](../../BaoCao_OOP_Nhom202/main-kiem-thu.pdf) và [nguồn LaTeX](../../BaoCao_OOP_Nhom202/Chuong/KiemThuWebApi.tex) trình bày chi tiết 22 ca Web và 14 ca API. Ảnh Web được chụp trong Chrome. Ảnh API là ảnh chụp ngoại tuyến của trích đoạn nhật ký sau khi chạy, có rút gọn UUID trong đường dẫn thành `{id}`. Ảnh minh chứng một thời điểm, các bước khác tra theo ID trong nhật ký.
- PASS áp dụng cho tiêu chí cốt lõi trên dữ liệu đã thử. FAIL ghi nhận sai khác thực tế. BLOCKED là đã bắt đầu nhưng thiếu điều kiện để kết luận. NOT RUN là chưa thực hiện. Mỗi lượt tính một kết quả cuối cho một ID, có thể có nhiều lần thử. Các biến thể bổ sung chưa chạy không được tính đạt.
- Không chạy `run-tests.ps1`, không cài gói, không thử thanh toán thật. Chưa kiểm tra đa trình duyệt, tải lớn, ngắt điện khi đang ghi hoặc độ bền dữ liệu khi cổng thanh toán ngoài hệ thống gặp sự cố.

## Quyền tạo tour

Nhận xét về giao diện **đúng**. OPERATOR không có mục quản trị tour hay nút Thêm tour. Tạo chuyến mở danh sách tour đang bán. Khi danh mục trống, giao diện nhắc tạo tour trước. ADMIN tạo WEB-HL thành công với 201. Gửi POST /api/tours trực tiếp bằng OPERATOR nhận 403 và tra lại mã QA-OP có 0 kết quả. Đối chiếu WEB-T01, WEB-T02, WEB-T03, WEB-T04 và API-T02.

Quyền này được giữ theo [phân công ở Chương 1](../../BaoCao_OOP_Nhom202/Chuong/1_Phan_tich_yeu_cau.tex#L139), [menu](../../web/app.js#L6), [nút thêm tour](../../web/app.js#L225), [nút tạo chuyến](../../web/app.js#L259), [bộ chọn tour](../../web/app.js#L428), [POST tour](../../src/TourSystem/Presentation/WebAppServer.java#L245) và [POST chuyến](../../src/TourSystem/Presentation/WebAppServer.java#L274). Khi chưa có tour, quản trị viên phải tạo tour trước.

## Sai lệch đã tái hiện và kiểm thử lại

| ID | Trước sửa | Sau sửa và vị trí xử lý |
|---|---|---|
| API-B13 | Máy chủ trả 409 nhưng vẫn ghi thu cọc 300.000 đồng, báo cáo từ 2.400.000 lên 2.700.000 đồng. | [Chặn hết hạn trước khi thu](../../src/TourSystem/Business/ModuleA/PaymentService.java#L286). Phản hồi 409, thực thu giữ ở 2.400.000 đồng. Đơn quá hạn còn PENDING tại lúc đọc lại, không chiếm ghế. Chưa thử tiến trình dọn về sau. |
| API-B11 | Hủy và trả cọc nhưng còn dư nợ 1.000.000 đồng trên API. | [Dùng số dư của dịch vụ](../../src/TourSystem/Presentation/WebAppServer.java#L840). Dư nợ và thực thu bằng 0, trả lại ghế. |
| API-F06, API-F07, API-F08 | Hủy hoặc hoãn không hoàn đơn đã cọc. Hoàn tất chuyến vẫn để đơn CONFIRMED. | [Đăng ký bộ xử lý sự kiện sẵn có](../../src/TourSystem/Presentation/ServiceContainer.java#L224). Khi hủy hoặc hoãn, đơn CANCELLED và thực thu về 0. Khi hoàn tất, đơn COMPLETED, số xác nhận từ 8 xuống 7. |
| API-F02, WEB-O05 | Chuyến đủ điều kiện vẫn SCHEDULED, yêu cầu ready trả 500. | [Đi qua PLANNING sau khi kiểm tra](../../src/TourSystem/Business/ModuleB/ReadinessService.java#L63). Nhận 200, đọc lại READY và thấy nút Bắt đầu. |
| API-D03, API-D04 | Ngày 30/02 trả 500. ID không có, tour ngừng bán và vượt sức chứa đều tạo được 201. | [Ngày sai](../../src/TourSystem/Presentation/WebAppServer.java#L145) trả 400. [Ràng buộc tour](../../src/TourSystem/Presentation/WebAppServer.java#L282) cho 404, 409, 400. Trước và sau ba yêu cầu đều có 4 chuyến. |
| API-B04, API-O08 | Thiếu ghế hoặc trùng ngày cuối trả 500. | [Xử lý xung đột](../../src/TourSystem/Presentation/WebAppServer.java#L149) trả 409. Ghế cuối vẫn trống, cả xe và người đều có thể nhận chuyến vào ngày kế tiếp. |
| API-S05 | Tên ab vẫn tạo được tài khoản. | [Kiểm tra độ dài tên đăng nhập](../../src/TourSystem/Business/ModuleC/AuthService.java#L43) trả 400 dưới 3 ký tự. |
| WEB-O09 | Có 1 nhật ký nhưng Tổng quan hiện 0. | [Đếm theo phân công](../../src/TourSystem/Presentation/WebAppServer.java#L801) và [hiển thị số nhật ký](../../web/app.js#L194) thống nhất ở 1. |
| WEB-O10 | Vẫn hiện thao tác xử lý sự cố đã bàn giao và bấm nhận 409. | [Ẩn thao tác khi đã bàn giao](../../web/app.js#L304). Không còn nút cho sự cố đó. |
| WEB-T06 | Kiểm tra tự động ban đầu đạt phần HTTP. Xem ảnh cho thấy lỗi trùng mã bị mờ sau hộp thoại. Xếp FAIL sau rà soát. | [Hiện thông báo trong hộp thoại](../../web/app.js#L122) và [định vị thông báo](../../web/styles.css#L190). Đã kiểm tra lại lỗi hiện ở trong hộp thoại, giữ dữ liệu và sửa mã rồi lưu thành công. |

## Cách kiểm thử và đọc bằng chứng

Windows, PowerShell 7.6.9, JDK 27 với jdk.httpserver, Gson 2.10.1, Chrome 159 qua Playwright. Mỗi kho được tạo độc lập từ mã, tài nguyên web, tập lệnh và thư viện đã đối chiếu. Dữ liệu JSON, thư mục biên dịch, outbox và cấu hình được cách ly. Ngày D là 24/12/2026 theo giờ Việt Nam. Chỉ khởi động `run-web.ps1 -WebHost '127.0.0.1' -WebPort 18081` từ gốc từng bản sao. JVM của từng kho được dừng trước khi chuyển kho. Đã dừng kho cuối và kiểm tra cổng không còn lắng nghe. JDK 27 có cảnh báo Gson ghi trường final qua phản chiếu. Việc tương thích với JDK tương lai chưa được thử.

| Kho trước / sau | Dữ liệu thử và mục tiêu |
|---|---|
| A / A2 | Khởi tạo trống, chưa có tour hoặc nguồn lực. |
| B / B2 | Vai trò, tài khoản giả, tour đang bán và ngừng bán, dữ liệu hướng dẫn viên và xe. Tạo chuyến, đặt chỗ, thanh toán và điều hành bằng Web/API. |
| C / C2 | 2 chuyến, 3 đơn, 2 lần thu và 1 lần hoàn. Đối chiếu số liệu, nhật ký và sự cố. |
| C3 / C4 | 11 chuyến, 9 đơn, 8 đơn đã xác nhận. Có chuyến hôm nay, chuyến đã đầy, đơn hết hạn và sự cố bàn giao. |

Đối chiếu [8 tiến trình](evidence/jvm.jsonl) với địa chỉ, cổng, thư mục lớp Java và tham số khởi động. Trước **mỗi** POST/PATCH, kiểm tra cổng chỉ có một tiến trình lắng nghe tại 127.0.0.1, đúng PID Java của bản sao và tiến trình từ thời điểm khởi động đó vẫn sống. Trình duyệt từ chối kết nối ngoài máy chủ thử. Đã ghép 769 lần kiểm tra trước khi ghi với 769 phản hồi yêu cầu ghi trong tổng số 1.693 phản hồi HTTP được ghi lại, kể cả chuẩn bị và thử lại. Không lưu giá trị cookie, mật khẩu hay nội dung kho dữ liệu trong bộ bằng chứng.

| Loại tài liệu | Trước sửa | Sau sửa |
|---|---|---|
| Kết luận theo ID, quan sát và kết quả từng bước HTTP | [Kết quả](evidence/results-before.jsonl) | [Kết quả](evidence/results-after.jsonl) |
| Toàn bộ lần thử đã ghi kết quả tự động, kể cả lần tạm dừng | [Lần thử](evidence/attempts-before.jsonl) | [Lần thử](evidence/attempts-after.jsonl) |
| Phản hồi HTTP theo thời gian | [HTTP](evidence/http-before.jsonl) | [HTTP](evidence/http-after.jsonl) |
| Xác minh cổng và tiến trình trước khi ghi | [PID và cổng](evidence/guards-before.jsonl) | [PID và cổng](evidence/guards-after.jsonl) |

Trong JSONL, `at` là giờ UTC. `id` hoặc `cid` là mã ca, PREP chỉ phần chuẩn bị. `r` cho biết vai trò hoặc nguồn yêu cầu, A là quản trị, O là điều hành, G là hướng dẫn, K là khách, WEB là trình duyệt. `route` bỏ tiền tố /api. `automated` chỉ phản ánh phần đã kiểm tra tự động. Dùng `status` trong tệp kết quả để lấy kết luận sau rà soát. Mọi mã 4xx đều được so với kỳ vọng, kể cả khi chủ đích là kiểm tra từ chối. Ảnh không có hậu tố trước sửa trong bảng là ảnh của lần hồi quy cuối cho ID đó.

### Lần chạy lại, điều chỉnh dữ liệu và khoảng trống

- Lượt đầu có lần chờ quá hạn khi thao tác menu hoặc tài khoản ở WEB-S05, WEB-A02, WEB-A03. Đã chạy lại sau khi điều chỉnh thao tác của công cụ. Ở A2, WEB-O03 ban đầu đọc thông báo quá sớm, đã chạy lại và đợi đúng thông báo thiếu nguồn lực.
- Ở B2, lượt đầu của WEB-B04 kết thúc do quá thời gian chờ của trình duyệt sau hai POST, chưa ghi kết luận cho lượt đó. Có hai giao dịch giả 300.000 và 700.000 đồng. Đã đợi sự kiện xác nhận rồi chạy lại từ WEB-B01 bằng mã tour mới QA-WB2 và QA-RACE2. Kết quả và ảnh chốt theo lượt đã hoàn tất. Các yêu cầu trước đó vẫn nằm trong nhật ký HTTP. Ca WEB-B03 gửi nối tiếp từ hai biểu mẫu đã mở. API-B14 gửi hai yêu cầu cùng lúc và nhận một 201, một 409.
- WEB-T03 dùng WEB-HL để tránh trùng dữ liệu thử. WEB-B02 bắt đầu với 2 ghế còn lại sau WEB-B01. API-D05 xét 5 chuyến trong 11 chuyến và hướng dẫn viên được giao cả CK lẫn CR. API-O08 dịch ngày sang D+281 và D+282 để tách lịch. API-F07 hoãn tới D+320 và D+321. Đây là các biến thể cùng điều kiện nghiệp vụ.
- Một số kiểm tra dùng chung giao dịch thật trong môi trường thử. API-F03 dùng hai yêu cầu của WEB-O06, API-F04 dùng lệnh bắt đầu từ WEB-O07. API-G04 kiểm tra thay đổi trạng thái sự cố và API-F08 kiểm tra bước hoàn tất. API-O01 dùng kết quả kho C3/C4 có đủ nguồn lực. Các bước đọc lại có thể dùng API hoặc bảng tự tải sau lưu thay cho tải lại toàn bộ trình duyệt.
- API-S08 đã kiểm tra đăng xuất, mã đã thu hồi, thiếu cookie và mã lạ. **NOT RUN** đối với nhánh tự hết hạn sau 8 giờ trên máy chủ, vì vậy toàn ID là BLOCKED. WEB-S06 dùng cookie bị xóa ở lượt đầu và đặt hạn cookie về quá khứ ở lượt sau. Để kiểm thử lại API-S08 cần duy trì một JVM độc lập cùng phiên thử còn hiệu lực qua mốc 8 giờ rồi kiểm tra cùng mã phiên ở cả hai phía mốc đó.
- WEB-O02 xác nhận bản nháp không khách bị chặn khi chốt và khi lập trùng. Chưa có luồng tính lại trên web. API-G07 xác nhận bản ghi vẫn có trong kho giả, danh sách của hướng dẫn viên không còn mục này sau khi chuyến kết thúc. PASS ở đây mô tả hành vi quan sát theo kế hoạch. Cần xác nhận nhu cầu tra cứu lịch sử và cập nhật bản nháp trước khi sửa thêm.

## Đối chiếu từng mã

Chọn mã ca để mở đúng dòng trong kế hoạch. Ký hiệu × kèm số lần lặp liên tục của cùng mã HTTP. Mã phản hồi theo thứ tự thời gian ở lượt hồi quy, gồm cả các bước chuẩn bị nằm trong ca. Ảnh trước sửa là ảnh chụp phiên bản ban đầu. Dùng các tệp JSONL ở trên để tra từng đường dẫn, vai trò, trạng thái và số liệu chi tiết.

### Web · Thiết lập, phiên và điều hướng

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [WEB-S01](../WebApiReviewAndTestCases.vi.md#L154) | PASS | **PASS** | A2 | 200 · 200 · 200 · 201 · 200 × 4 · 401<br>POST /setup/admin trả 201, Tổng quan trả 200. Đăng xuất trả 200, tải lại nhận 401 ở /session và trở về đăng nhập. | [Trước setup](evidence/before/WEB-S01-setup.png) · [Trước](evidence/before/WEB-S01.png) · [Sau setup](evidence/after/WEB-S01-setup.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-S01.png) |
| [WEB-S02](../WebApiReviewAndTestCases.vi.md#L155) | PASS | **PASS** | B2 | 201 · 200 × 6<br>Tài khoản nhận vai trò CUSTOMER. Sau khi tải lại, tên qaweb3 và mục Khám phá tour vẫn hiện trên Tổng quan. | [Trước](evidence/before/WEB-S02.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-S02.png) |
| [WEB-S03](../WebApiReviewAndTestCases.vi.md#L156) | PASS | **PASS** | B2 | 400 · 409<br>Trường tên báo quá ngắn. Hai lần gửi tiếp theo lần lượt nhận 400 và 409. Người dùng vẫn ở màn hình đăng ký. | [Trước](evidence/before/WEB-S03.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-S03.png) |
| [WEB-S04](../WebApiReviewAndTestCases.vi.md#L157) | PASS | **PASS** | B2 | 401 · 200 × 5 · 401 | [Trước error](evidence/before/WEB-S04-error.png) · [Trước](evidence/before/WEB-S04.png) · [Sau error](evidence/after/WEB-S04-error.png) · [Sau](evidence/after/WEB-S04.png) |
| [WEB-S05](../WebApiReviewAndTestCases.vi.md#L158) | PASS | **PASS** | B2 | 200 × 24<br>Đối chiếu 4 menu, thử khung nhìn 390 và 1280 px. | [Trước mobile](evidence/before/WEB-S05-mobile.png) · [Sau mobile](evidence/after/WEB-S05-mobile.png) |
| [WEB-S06](../WebApiReviewAndTestCases.vi.md#L159) | PASS | **PASS** | B2 | 200 · 200 · 401 · 200 · 200 · 401<br>Nhận 401, khung ứng dụng bị ẩn và biểu mẫu đăng nhập hiện lại. Ca này chỉ mô phỏng hết hạn ở trình duyệt. | [Trước](evidence/before/WEB-S06.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-S06.png) |
| [WEB-S07](../WebApiReviewAndTestCases.vi.md#L160) | PASS | **PASS** | B2 | 200 | [Trước](evidence/before/WEB-S07.png) · [Sau](evidence/after/WEB-S07.png) |
| [WEB-S08](../WebApiReviewAndTestCases.vi.md#L161) | PASS | **PASS** | B2 | 200 | [Trước](evidence/before/WEB-S08.png) · [Trước retry](evidence/before/WEB-S08-retry.png) · [Sau](evidence/after/WEB-S08.png) · [Sau retry](evidence/after/WEB-S08-retry.png) |

### Web · Tour và danh mục

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [WEB-T01](../WebApiReviewAndTestCases.vi.md#L167) | PASS | **PASS** | B2 | 200 · 200<br>Không tìm thấy mục quản lý tour hoặc nút Thêm tour. Hộp thoại tạo chuyến có QA-HL và không hiển thị biểu mẫu tạo tour. | [Trước](evidence/before/WEB-T01.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-T01.png) |
| [WEB-T02](../WebApiReviewAndTestCases.vi.md#L168) | PASS | **PASS** | A2 | 200 · 200<br>GET /tours trả 200. Giao diện báo chưa có tour phù hợp, không gửi yêu cầu tạo mới. | [Trước](evidence/before/WEB-T02.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-T02.png) |
| [WEB-T03](../WebApiReviewAndTestCases.vi.md#L169) | PASS | **PASS** | B2 | 200 · 201 · 200 · 200<br>POST /tours trả 201, dữ liệu khớp cả sáu trường. Danh sách tải lại có đúng một dòng WEB-HL đang hoạt động. | [Trước form](evidence/before/WEB-T03-form.png) · [Trước](evidence/before/WEB-T03.png) · [Sau form](evidence/after/WEB-T03-form.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-T03.png) |
| [WEB-T04](../WebApiReviewAndTestCases.vi.md#L170) | PASS | **PASS** | B2 | 200 · 200 · 200 · 201 · 200 · 200<br>Danh sách loại QA-OLD. POST /departures trả 201, chuyến liên kết đúng WEB-HL, còn 4/4 chỗ. Tổng số tour giữ nguyên. | [Trước](evidence/before/WEB-T04.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-T04.png) |
| [WEB-T05](../WebApiReviewAndTestCases.vi.md#L171) | PASS | **PASS** | B2 | 200 · 201 · 200 | [Trước](evidence/before/WEB-T05.png) · [Sau](evidence/after/WEB-T05.png) |
| [WEB-T06](../WebApiReviewAndTestCases.vi.md#L172) | FAIL | **PASS** | B2 | 200 · 409 · 201 · 200 · 200<br>Lần đầu trả 409, hộp thoại vẫn mở và giữ tên. Thông báo hiện bên trong hộp thoại. Sau khi đổi mã, danh sách có đúng một QA-HL2. | [Trước error](evidence/before/WEB-T06-error.png) · [Trước](evidence/before/WEB-T06.png) · [Sau error](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-T06-error.png) · [Sau](evidence/after/WEB-T06.png) |
| [WEB-T07](../WebApiReviewAndTestCases.vi.md#L173) | PASS | **PASS** | B2 | 200 · 201 · 200 · 409 · 200 | [Trước duplicate](evidence/before/WEB-T07-duplicate.png) · [Trước](evidence/before/WEB-T07.png) · [Sau duplicate](evidence/after/WEB-T07-duplicate.png) · [Sau](evidence/after/WEB-T07.png) |
| [WEB-T08](../WebApiReviewAndTestCases.vi.md#L174) | PASS | **PASS** | B2 | 200 · 200 · 400 · 400 · 201 · 200<br>Hai POST /departures đều trả 400. Khi dữ liệu hợp lệ, yêu cầu tiếp theo trả 201. | [Trước error](evidence/before/WEB-T08-error.png) · [Trước](evidence/before/WEB-T08.png) · [Sau error](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-T08-error.png) · [Sau](evidence/after/WEB-T08.png) |
| [WEB-T09](../WebApiReviewAndTestCases.vi.md#L175) | PASS | **PASS** | B2 | 200 · 200 · 200 | [Trước](evidence/before/WEB-T09.png) · [Sau](evidence/after/WEB-T09.png) |

### Web · Đặt chỗ, thanh toán và hoàn tiền

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [WEB-B01](../WebApiReviewAndTestCases.vi.md#L181) | PASS | **PASS** | B2 | 200 · 200 · 200 · 201 · 200<br>Chỉ có một chuyến để chọn. Dòng cuối không bị xóa. POST /bookings trả 201 và PENDING, tổng tiền và tiền cọc đúng dự kiến. | [Trước form](evidence/before/WEB-B01-form.png) · [Trước](evidence/before/WEB-B01.png) · [Sau form](evidence/after/WEB-B01-form.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-B01.png) |
| [WEB-B02](../WebApiReviewAndTestCases.vi.md#L182) | PASS | **PASS** | B2 | 200 · 200 · 200 · 400 · 200 · 201 · 200 · 200<br>POST đầu trả 400 và còn 2 ghế. Sau khi sửa, POST trả 201 và chỉ còn 1 ghế. | [Trước error](evidence/before/WEB-B02-error.png) · [Trước](evidence/before/WEB-B02.png) · [Sau error](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-B02-error.png) · [Sau](evidence/after/WEB-B02.png) |
| [WEB-B03](../WebApiReviewAndTestCases.vi.md#L183) | PASS | **PASS** | B2 | 200 × 6 · 201 · 200 · 409 · 200 · 200 · 200<br>Lần lượt nhận 201 và 409. Không mở lại được hộp đặt chỗ cho chuyến đã kín. Có đúng một đơn của chuyến. | [Trước](evidence/before/WEB-B03.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-B03.png) |
| [WEB-B04](../WebApiReviewAndTestCases.vi.md#L184) | PASS | **PASS** | B2 | 200 × 8<br>Thử lại bằng đơn mới. Không POST khi từ chối. Hai lần đồng ý thu đúng tổng 1.000.000 đồng. | [Trước deposit](evidence/before/WEB-B04-deposit.png) · [Trước](evidence/before/WEB-B04.png) · [Sau deposit](evidence/after/WEB-B04-deposit.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-B04.png) |
| [WEB-B05](../WebApiReviewAndTestCases.vi.md#L185) | PASS | **PASS** | B2 | 201 · 200 × 6<br>Lần đầu đơn vẫn CONFIRMED. Lần sau trả 200, hoàn 300.000 đồng, đơn CANCELLED, còn 1 chỗ. Hai nút thao tác không còn. | [Trước](evidence/before/WEB-B05.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-B05.png) |
| [WEB-B06](../WebApiReviewAndTestCases.vi.md#L186) | PASS | **PASS** | B2 | 200 · 200 · 200 | [Trước K2](evidence/before/WEB-B06-K2.png) · [Trước](evidence/before/WEB-B06.png) · [Sau K2](evidence/after/WEB-B06-K2.png) · [Sau](evidence/after/WEB-B06.png) |

### Web · Điều hành, kế hoạch và nguồn lực

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [WEB-O01](../WebApiReviewAndTestCases.vi.md#L192) | PASS | **PASS** | B2 | 200 · 201 · 200 · 200 · 200<br>Tạo bản nháp trả 201, ba chỉ số lần lượt là 1, 2 và 0. Yêu cầu chốt trả 200, nhận FINAL và nút chốt không còn. | [Trước draft](evidence/before/WEB-O01-draft.png) · [Trước](evidence/before/WEB-O01.png) · [Sau draft](evidence/after/WEB-O01-draft.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-O01.png) |
| [WEB-O02](../WebApiReviewAndTestCases.vi.md#L193) | PASS | **PASS** | B2 | 201 · 201 · 200 · 201 · 200 · 409 · 200 · 409<br>Không chốt được kế hoạch 0 khách và không thể lập trùng. | [Trước](evidence/before/WEB-O02.png) · [Sau](evidence/after/WEB-O02.png) |
| [WEB-O03](../WebApiReviewAndTestCases.vi.md#L194) | PASS | **PASS** | A2 | 200 · 200 · 200 | [Trước empty](evidence/before/WEB-O03-empty.png) · [Trước](evidence/before/WEB-O03.png) · [Sau empty](evidence/after/WEB-O03-empty.png) · [Sau](evidence/after/WEB-O03.png) |
| [WEB-O04](../WebApiReviewAndTestCases.vi.md#L195) | PASS | **PASS** | B2 | 200 · 200 · 201 · 200 · 200 · 200 · 201 · 200 × 4 | [Trước guide](evidence/before/WEB-O04-guide.png) · [Trước vehicle](evidence/before/WEB-O04-vehicle.png) · [Trước](evidence/before/WEB-O04.png) · [Sau guide](evidence/after/WEB-O04-guide.png) · [Sau vehicle](evidence/after/WEB-O04-vehicle.png) · [Sau](evidence/after/WEB-O04.png) |
| [WEB-O05](../WebApiReviewAndTestCases.vi.md#L196) | FAIL | **PASS** | B2 | 200 × 4<br>Trước sửa nhận 500 và chuyến vẫn SCHEDULED. Sau sửa nhận 200, đọc lại thấy READY và nút Bắt đầu xuất hiện. | [Trước](evidence/before/WEB-O05.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-O05.png) |
| [WEB-O06](../WebApiReviewAndTestCases.vi.md#L197) | PASS | **PASS** | C4 | 200 · 200 · 200 · 409 · 200 | [Trước](evidence/before/WEB-O06.png) · [Sau](evidence/after/WEB-O06.png) |
| [WEB-O07](../WebApiReviewAndTestCases.vi.md#L198) | PASS | **PASS** | C4 | 200 × 5 · 201 · 200 | [Trước](evidence/before/WEB-O07.png) · [Sau](evidence/after/WEB-O07.png) |
| [WEB-O08](../WebApiReviewAndTestCases.vi.md#L199) | PASS | **PASS** | C2 | 200 · 200 · 201 · 200 × 4 · 409 · 200 × 6<br>Phiên thứ hai không thấy chuyến hoặc báo cáo. Lần đầu hoàn tất nhận 409. Sau khi sự cố RESOLVED, nhận 200 và COMPLETED. | [Trước open](evidence/before/WEB-O08-open.png) · [Trước blocked](evidence/before/WEB-O08-blocked.png) · [Trước resolved](evidence/before/WEB-O08-resolved.png) · [Trước](evidence/before/WEB-O08.png) · [Sau open](evidence/after/WEB-O08-open.png) · [Sau blocked](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-O08-blocked.png) · [Sau resolved](evidence/after/WEB-O08-resolved.png) · [Sau](evidence/after/WEB-O08.png) |
| [WEB-O09](../WebApiReviewAndTestCases.vi.md#L200) | FAIL | **PASS** | C2 | 200 · 200 · 201 · 200 · 200 · 200<br>Trước sửa đã ghi 1 mục nhưng Tổng quan hiện 0. Sau sửa danh sách có 1 mục và thẻ Nhật ký của tôi cũng hiện 1. | [Trước log](evidence/before/WEB-O09-log.png) · [Trước](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-O09-before.png) · [Sau log](evidence/after/WEB-O09-log.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-O09.png) |
| [WEB-O10](../WebApiReviewAndTestCases.vi.md#L201) | FAIL | **PASS** | C4 | 200<br>Trước sửa vẫn hiện nút và bấm nhận 409. Sau sửa không còn nút xử lý cho sự cố này, không phát sinh lệnh đóng. | [Trước](evidence/before/WEB-O10.png) · [Trước conflict](evidence/before/WEB-O10-conflict.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-O10.png) |

### Web · Quản trị và báo cáo

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [WEB-A01](../WebApiReviewAndTestCases.vi.md#L207) | PASS | **PASS** | B2 | 200 · 200 · 400 · 201 · 200 | [Trước](evidence/before/WEB-A01.png) · [Sau](evidence/after/WEB-A01.png) |
| [WEB-A02](../WebApiReviewAndTestCases.vi.md#L208) | PASS | **PASS** | B2 | 200 · 200 · 200 · 404 · 200 × 4 · 401 · 200 × 4 | [Trước](evidence/before/WEB-A02.png) · [Sau](evidence/after/WEB-A02.png) |
| [WEB-A03](../WebApiReviewAndTestCases.vi.md#L209) | PASS | **PASS** | B2 | 200 × 5 · 401 · 200 × 4<br>Hai nút tự thao tác bị vô hiệu. Lệnh khóa trả 200, tải kế hoạch nhận 401. Mở khóa và đăng nhập lại đều trả 200. | [Trước](evidence/before/WEB-A03.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-A03.png) |
| [WEB-A04](../WebApiReviewAndTestCases.vi.md#L210) | PASS | **PASS** | C2 | 200 · 200<br>Bốn thẻ lần lượt hiện 3, 300.000 đồng, 2 và 1. Tổng tiền ba đơn bằng số liệu của API-A08. | [Trước](evidence/before/WEB-A04.png) · [Sau](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/WEB-A04.png) |

### API · Thiết lập, phiên và điều hướng

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [API-S01](../WebApiReviewAndTestCases.vi.md#L221) | PASS | **PASS** | A2 | 200 · 200 | Xem JSONL |
| [API-S02](../WebApiReviewAndTestCases.vi.md#L222) | PASS | **PASS** | B2 | 200 · 201 · 200 · 409 | Xem JSONL |
| [API-S03](../WebApiReviewAndTestCases.vi.md#L223) | PASS | **PASS** | B2 | 201 · 200 | Xem JSONL |
| [API-S04](../WebApiReviewAndTestCases.vi.md#L224) | PASS | **PASS** | B2 | 409 · 409 · 400 · 400 · 400 | Xem JSONL |
| [API-S05](../WebApiReviewAndTestCases.vi.md#L225) | FAIL | **PASS** | B2 | 400<br>Trước sửa tạo được tài khoản với 201. Sau sửa trả 400 và nêu rõ giới hạn 3 ký tự. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-S05.png) |
| [API-S06](../WebApiReviewAndTestCases.vi.md#L226) | PASS | **PASS** | B2 | 200 · 200 | Xem JSONL |
| [API-S07](../WebApiReviewAndTestCases.vi.md#L227) | PASS | **PASS** | B2 | 401 · 401 · 401 | Xem JSONL |
| [API-S08](../WebApiReviewAndTestCases.vi.md#L228) | BLOCKED | **BLOCKED** | B2 | 200 · 401 · 401 · 401<br>Đăng xuất thành công, 3 lần đọc bị từ chối. Chưa chờ phiên hết hạn sau 8 giờ. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-S08.png) |
| [API-S09](../WebApiReviewAndTestCases.vi.md#L229) | PASS | **PASS** | B2 | 200 · 401 · 200 · 200 | Xem JSONL |
| [API-S10](../WebApiReviewAndTestCases.vi.md#L230) | PASS | **PASS** | B2 | 403 · 400 · 400 · 200 | Xem JSONL |
| [API-S11](../WebApiReviewAndTestCases.vi.md#L231) | PASS | **PASS** | B2 | 400 · 400 · 200 · 413 | Xem JSONL |
| [API-S12](../WebApiReviewAndTestCases.vi.md#L232) | PASS | **PASS** | B2 | 405 · 404 · 401 | Xem JSONL |

### API · Tour và danh mục

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [API-T01](../WebApiReviewAndTestCases.vi.md#L238) | PASS | **PASS** | B2 | 201 · 200 | Xem JSONL |
| [API-T02](../WebApiReviewAndTestCases.vi.md#L239) | PASS | **PASS** | B2 | 200 · 403 · 200<br>Phiên trả 200 và OPERATOR. POST trả 403. GET /tours?q=QA-OP trả 200 với 0 dòng ở cả hai lượt. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-T02.png) |
| [API-T03](../WebApiReviewAndTestCases.vi.md#L240) | PASS | **PASS** | B2 | 401 · 403 · 403 · 200 | Xem JSONL |
| [API-T04](../WebApiReviewAndTestCases.vi.md#L241) | PASS | **PASS** | B2 | 200 · 201 · 200 · 200 · 201 · 200 · 200 | Xem JSONL |
| [API-T05](../WebApiReviewAndTestCases.vi.md#L242) | PASS | **PASS** | B2 | 200 × 10 | Xem JSONL |
| [API-T06](../WebApiReviewAndTestCases.vi.md#L243) | PASS | **PASS** | B2 | 409 · 400 × 4 · 200 | Xem JSONL |
| [API-T07](../WebApiReviewAndTestCases.vi.md#L244) | PASS | **PASS** | B2 | 201 · 409 · 200 · 200 | Xem JSONL |
| [API-T08](../WebApiReviewAndTestCases.vi.md#L245) | PASS | **PASS** | B2 | 403 × 6 | Xem JSONL |

### API · Chuyến khởi hành

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [API-D01](../WebApiReviewAndTestCases.vi.md#L246) | PASS | **PASS** | B2 | 201 · 200 | Xem JSONL |
| [API-D02](../WebApiReviewAndTestCases.vi.md#L247) | PASS | **PASS** | B2 | 400 × 5 · 201 | Xem JSONL |
| [API-D03](../WebApiReviewAndTestCases.vi.md#L248) | FAIL | **PASS** | B2 | 400<br>Trước sửa trả 500. Sau sửa trả 400 và hướng dẫn nhập ngày theo định dạng yyyy-MM-dd. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-D03.png) |
| [API-D04](../WebApiReviewAndTestCases.vi.md#L249) | FAIL | **PASS** | B2 | 200 · 404 · 409 · 400 · 200<br>Trước sửa cả ba trả 201. Sau sửa nhận 404, 409, 400. Số chuyến trước và sau đều là 4. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-D04.png) |
| [API-D05](../WebApiReviewAndTestCases.vi.md#L250) | PASS | **PASS** | C4 | 200 × 5<br>5 chuyến đối chiếu. Khách thấy CK, CS. Hướng dẫn viên thấy CK, CR. | Xem JSONL |
| [API-D06](../WebApiReviewAndTestCases.vi.md#L251) | PASS | **PASS** | B2 | 200 · 403 · 403 · 401 · 200 | Xem JSONL |

### API · Đặt chỗ, thanh toán và hoàn tiền

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [API-B01](../WebApiReviewAndTestCases.vi.md#L259) | PASS | **PASS** | B2 | 201 · 200 · 201 · 200 × 4 | Xem JSONL |
| [API-B02](../WebApiReviewAndTestCases.vi.md#L260) | PASS | **PASS** | B2 | 201 · 400 × 5 · 200 | Xem JSONL |
| [API-B03](../WebApiReviewAndTestCases.vi.md#L261) | PASS | **PASS** | B2 | 201 · 201 · 409 · 200 · 200 | Xem JSONL |
| [API-B04](../WebApiReviewAndTestCases.vi.md#L262) | FAIL | **PASS** | B2 | 201 · 409 · 200<br>Trước sửa nhận 500. Sau sửa nhận 409 với thông báo Chỉ còn 1 chỗ, cần 2. Đọc lại vẫn còn 1 chỗ. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-B04.png) |
| [API-B05](../WebApiReviewAndTestCases.vi.md#L263) | PASS | **PASS** | C4 | 404 · 409 · 409 | Xem JSONL |
| [API-B06](../WebApiReviewAndTestCases.vi.md#L264) | PASS | **PASS** | B2 | 200 · 403 × 5 | Xem JSONL |
| [API-B07](../WebApiReviewAndTestCases.vi.md#L265) | PASS | **PASS** | B2 | 403 · 403 · 403 · 200 · 200 | Xem JSONL |
| [API-B08](../WebApiReviewAndTestCases.vi.md#L266) | PASS | **PASS** | B2 | 200 × 4 | Xem JSONL |
| [API-B09](../WebApiReviewAndTestCases.vi.md#L267) | PASS | **PASS** | B2 | 400 · 400 · 409 · 400 · 200 | Xem JSONL |
| [API-B10](../WebApiReviewAndTestCases.vi.md#L268) | PASS | **PASS** | B2 | 409 · 409 · 200 | Xem JSONL |
| [API-B11](../WebApiReviewAndTestCases.vi.md#L269) | FAIL | **PASS** | B2 | 200 · 200 · 200 · 409 · 409<br>Dư nợ trước sửa vẫn là 1.000.000 đồng. Sau sửa nhận 200, đã hoàn 300.000 đồng, dư nợ và thực thu bằng 0, còn 4 ghế. Hai lần sau trả 409. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-B11.png) |
| [API-B12](../WebApiReviewAndTestCases.vi.md#L270) | PASS | **PASS** | B2 | 201 · 201 · 200 · 200 | Xem JSONL |
| [API-B13](../WebApiReviewAndTestCases.vi.md#L271) | FAIL | **PASS** | C4 | 200 · 200 · 200 · 409 · 200 · 200<br>Cả hai lượt trả 409. Trước sửa thực thu tăng 300.000 đồng. Sau sửa đơn không ghi thu và báo cáo giữ nguyên 2.400.000 đồng. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-B13.png) |
| [API-B14](../WebApiReviewAndTestCases.vi.md#L272) | PASS | **PASS** | B2 | 201 · 201 · 409 · 200 · 200<br>Một đơn thành công, còn 0 ghế, chỉ có 1 đơn cho chuyến. | Xem JSONL |

### API · Điều hành, kế hoạch và nguồn lực

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [API-O01](../WebApiReviewAndTestCases.vi.md#L278) | PASS | **PASS** | C4 | 200 · 200 · 403 · 403 | Xem JSONL |
| [API-O02](../WebApiReviewAndTestCases.vi.md#L279) | PASS | **PASS** | B2 | 201 · 200 · 409 | Xem JSONL |
| [API-O03](../WebApiReviewAndTestCases.vi.md#L280) | PASS | **PASS** | B2 | 201 · 201 · 200 · 201 · 201 · 201 · 200 · 201 · 201 · 201 · 200 · 201 · 201 · 201 · 200 · 201<br>15=1/1 16=2/1 40=3/1 41=3/2 | Xem JSONL |
| [API-O04](../WebApiReviewAndTestCases.vi.md#L281) | PASS | **PASS** | B2 | 200 · 409 · 200 | Xem JSONL |
| [API-O05](../WebApiReviewAndTestCases.vi.md#L282) | PASS | **PASS** | B2 | 201 · 201 · 201 · 409 · 200 · 200 · 409 | Xem JSONL |
| [API-O06](../WebApiReviewAndTestCases.vi.md#L283) | PASS | **PASS** | B2 | 201 · 201 · 200 | Xem JSONL |
| [API-O07](../WebApiReviewAndTestCases.vi.md#L284) | PASS | **PASS** | B2 | 201 · 409 · 409 · 404 | Xem JSONL |
| [API-O08](../WebApiReviewAndTestCases.vi.md#L285) | FAIL | **PASS** | B2 | 201 · 201 · 409 · 409 · 201 · 201<br>Trước sửa hai xung đột trả 500. Sau sửa cùng ngày nhận hai mã 409, ngày kế tiếp nhận hai mã 201. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-O08.png) |
| [API-O09](../WebApiReviewAndTestCases.vi.md#L286) | PASS | **PASS** | B2 | 403 × 10 | Xem JSONL |

### API · Vòng đời chuyến

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [API-F01](../WebApiReviewAndTestCases.vi.md#L294) | PASS | **PASS** | B2 | 201 · 409 · 200 | Xem JSONL |
| [API-F02](../WebApiReviewAndTestCases.vi.md#L295) | FAIL | **PASS** | B2 | 201 · 201 · 200 · 201 · 200 · 201 · 201 · 200 · 200 · 200<br>Trước sửa trả 500. Sau sửa trạng thái ban đầu vẫn là SCHEDULED, lệnh trả 200 và đọc lại được READY. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-F02.png) |
| [API-F03](../WebApiReviewAndTestCases.vi.md#L296) | PASS | **PASS** | C4 | 409 · 200<br>Kèm 200, 409 ở WEB-O06. Đọc lại CK là READY. | Xem JSONL |
| [API-F04](../WebApiReviewAndTestCases.vi.md#L297) | PASS | **PASS** | C4 | 409 · 200<br>Bước đầu ở WEB-O07. Lặp lại start bị từ chối. | Xem JSONL |
| [API-F05](../WebApiReviewAndTestCases.vi.md#L298) | PASS | **PASS** | C4 | 409 · 200 | Xem JSONL |
| [API-F06](../WebApiReviewAndTestCases.vi.md#L299) | FAIL | **PASS** | B2 | 201 · 201 · 200 · 201 · 200 · 201 · 201 · 200 × 4<br>Trước sửa đơn vẫn CONFIRMED và đã thu 300.000 đồng. Sau sửa lệnh trả 200, chuyến rời lịch, đơn CANCELLED và thực thu bằng 0. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-F06.png) |
| [API-F07](../WebApiReviewAndTestCases.vi.md#L300) | FAIL | **PASS** | B2 | 201 · 201 · 200 · 201 · 200 · 201 · 201 · 200 · 200 · 200 · 409<br>Trước sửa đơn vẫn CONFIRMED. Sau sửa trả 200, ngày đi đổi, chuyến rời lịch cũ, đơn CANCELLED và thực thu bằng 0. Lệnh tiếp theo trả 409. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-F07.png) |
| [API-F08](../WebApiReviewAndTestCases.vi.md#L301) | FAIL | **PASS** | C4 | 200 × 5<br>Trước sửa đơn vẫn xác nhận và chỉ số vẫn là 8. Sau sửa trả 200, chuyến rời lịch, đơn COMPLETED và số đơn xác nhận giảm từ 8 còn 7. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-F08.png) |
| [API-F09](../WebApiReviewAndTestCases.vi.md#L302) | PASS | **PASS** | C4 | 200 · 200 | Xem JSONL |
| [API-F10](../WebApiReviewAndTestCases.vi.md#L303) | PASS | **PASS** | B2 | 201 · 400 · 409 · 400 · 400 · 200 | Xem JSONL |
| [API-F11](../WebApiReviewAndTestCases.vi.md#L304) | PASS | **PASS** | B2 | 201 · 403 · 403 · 200 | Xem JSONL |
| [API-F12](../WebApiReviewAndTestCases.vi.md#L305) | PASS | **PASS** | C4 | 409 · 200 · 409 · 200 · 409 · 200 | Xem JSONL |

### API · Hướng dẫn viên và sự cố

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [API-G01](../WebApiReviewAndTestCases.vi.md#L311) | PASS | **PASS** | C4 | 201 · 200 · 200 | Xem JSONL |
| [API-G02](../WebApiReviewAndTestCases.vi.md#L312) | PASS | **PASS** | C4 | 409 × 4 | Xem JSONL |
| [API-G03](../WebApiReviewAndTestCases.vi.md#L313) | PASS | **PASS** | C4 | 201 · 200 × 4 · 403 | Xem JSONL |
| [API-G04](../WebApiReviewAndTestCases.vi.md#L314) | PASS | **PASS** | C4 | 200 × 4 · 409 · 201 · 200 × 4 · 409 | Xem JSONL |
| [API-G05](../WebApiReviewAndTestCases.vi.md#L315) | PASS | **PASS** | C4 | 400 · 400 · 400 | Xem JSONL |
| [API-G06](../WebApiReviewAndTestCases.vi.md#L316) | PASS | **PASS** | C4 | 403 × 10 | Xem JSONL |
| [API-G07](../WebApiReviewAndTestCases.vi.md#L317) | PASS | **PASS** | C2 | 200<br>Hết phân công, GET trả 0 mục, tệp thử còn bản ghi. | Xem JSONL |

### API · Quản trị và báo cáo

| ID | Trước | Sau | Kho | HTTP sau sửa và ghi chú | Ảnh minh chứng |
|---|---|---|---|---|---|
| [API-A01](../WebApiReviewAndTestCases.vi.md#L323) | PASS | **PASS** | B2 | 200 · 200 | Xem JSONL |
| [API-A02](../WebApiReviewAndTestCases.vi.md#L324) | PASS | **PASS** | B2 | 201 · 409 | Xem JSONL |
| [API-A03](../WebApiReviewAndTestCases.vi.md#L325) | PASS | **PASS** | B2 | 400 · 400 · 404 · 400 · 400 · 200 | Xem JSONL |
| [API-A04](../WebApiReviewAndTestCases.vi.md#L326) | PASS | **PASS** | B2 | 201 · 200 · 200 · 200 · 403 · 200 | Xem JSONL |
| [API-A05](../WebApiReviewAndTestCases.vi.md#L327) | PASS | **PASS** | B2 | 409 · 409 · 200 | Xem JSONL |
| [API-A06](../WebApiReviewAndTestCases.vi.md#L328) | PASS | **PASS** | B2 | 200 · 409 · 401 · 200 · 409 · 401 · 200 | Xem JSONL |
| [API-A07](../WebApiReviewAndTestCases.vi.md#L329) | PASS | **PASS** | B2 | 403 × 18 · 200 | Xem JSONL |
| [API-A08](../WebApiReviewAndTestCases.vi.md#L330) | PASS | **PASS** | C2 | 200 · 403 · 403 · 403 · 401<br>Báo cáo quản trị có 3 đơn, 300.000 đồng, 1 đơn xác nhận và 2 chuyến. Bốn yêu cầu còn lại lần lượt trả 403, 403, 403 và 401. | [Trích HTTP](../../BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/API-A08.png) |
| [API-A09](../WebApiReviewAndTestCases.vi.md#L331) | PASS | **PASS** | C2 | 200 × 5 | Xem JSONL |
