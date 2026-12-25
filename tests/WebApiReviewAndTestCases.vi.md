# TourFlow · Đối chiếu web, API và ca kiểm thử

**Repo** Tourism Management and Tour Operations · **Nhánh** `feature/bao-modulec` · **HEAD** `308dbe7`. Đối chiếu trên bản mã trong thư mục làm việc, kể cả nội dung chưa commit. Số dòng tính từ 1.

> **Đã kiểm tra tĩnh** bằng cách đọc HTML, CSS, JavaScript, bộ định tuyến HTTP, lớp ghép nối dịch vụ, nghiệp vụ, mô hình và mã kiểm thử liên quan. **Chưa chạy ca nào trong 37 ca web và 77 ca API**. Chưa khởi động server, mở web, gửi HTTP, biên dịch, chạy script hay chạy bộ test. Các mã HTTP và thay đổi dữ liệu bên dưới là dự đoán từ mã hoặc tiêu chí nghiệm thu được ghi rõ. Chưa có kết quả Đạt/Không đạt.

[Quyền tạo tour](#tour) · [Đối chiếu theo chức năng](#matrix) · [Phần chưa nối](#gaps) · [Rủi ro](#risks) · [Dữ liệu mẫu](#data) · [Ca web](#web) · [Ca API](#api) · [Ghi kết quả](#results) · [Cách ly khi chạy thử](#isolation)

<a id="tour"></a>
## 1. Người điều hành có tạo được tour không?

**Nhận xét được xác nhận qua mã.** Người điều hành (`OPERATOR`) chưa có chức năng tạo tour trên web. API cũng từ chối thao tác này. Quyền hiện tại của họ là tạo **chuyến khởi hành** cho một tour có sẵn. Mã cho thấy sự phân quyền nhất quán giữa hai lớp. Chưa có căn cứ để kết luận nghiệp vụ bắt buộc cấp thêm quyền cho người điều hành.

| Điểm kiểm tra | Tạo tour trong danh mục | Tạo chuyến khởi hành |
|---|---|---|
| Menu và nút | `ADMIN` có “Tour du lịch”, `CUSTOMER` có “Khám phá tour”, `OPERATOR` không có mục `tours`. Chỉ `ADMIN` nhận nhãn “Thêm tour”. Nhãn rỗng thì không dựng nút. [J 5–27](../web/app.js#L5-L27), [J 151–154](../web/app.js#L151-L154), [J 218–227](../web/app.js#L218-L227) | `ADMIN` và `OPERATOR` có “Chuyến khởi hành” và nút “Tạo chuyến”. [J 8–16](../web/app.js#L8-L16), [J 253–257](../web/app.js#L253-L257) |
| Thao tác và biểu mẫu | `create-tour` mở `tourDialog`. Dù HTML có sẵn `tourForm`, menu và nút quyết định đường vào. [J 367–370](../web/app.js#L367-L370), [J 383–392](../web/app.js#L383-L392), [H 128–138](../web/index.html#L128-L138) | `create-departure` gọi `GET /api/tours`, chỉ giữ `ACTIVE`, rồi mở `departureDialog`. Nếu không có, hiện “Hãy tạo tour trước khi lập chuyến khởi hành.” và dừng. [J 422–428](../web/app.js#L422-L428), [H 107–115](../web/index.html#L107-L115) |
| Khi lưu | `POST /api/tours` gửi `code, name, description, durationDays, basePrice, maxCapacity`. [J 661–665](../web/app.js#L661-L665) | `POST /api/departures` gửi `tourId, startDate, endDate, capacity, minParticipants`. [J 653–659](../web/app.js#L653-L659) |
| Kiểm soát phía máy chủ | `requireRole(principal, RoleType.ADMIN)` trước khi đọc body và gọi `AddTour`. Phiên `OPERATOR` hợp lệ dự kiến nhận **403**, thiếu phiên nhận **401**. Thành công trả **201** và tour `ACTIVE`. [W 203–205](../src/TourSystem/Presentation/WebAppServer.java#L203-L205), [W 238–246](../src/TourSystem/Presentation/WebAppServer.java#L238-L246), [W 1079–1087](../src/TourSystem/Presentation/WebAppServer.java#L1079-L1087), [Tour 28–37](../src/TourSystem/Domain/ModuleA/Tour.java#L28-L37), [TourService 29–34](../src/TourSystem/Business/ModuleA/TourService.java#L29-L34) | `requireAnyRole(ADMIN, OPERATOR)` và `DEPARTURE_MANAGE` trong service. Thành công trả **201** và chuyến `SCHEDULED`. [W 267–278](../src/TourSystem/Presentation/WebAppServer.java#L267-L278), [DepartureService 27–31](../src/TourSystem/Business/ModuleB/DepartureService.java#L27-L31), [TourDeparture 17–28](../src/TourSystem/Domain/ModuleB/TourDeparture.java#L17-L28), [S 260–269](../src/TourSystem/Presentation/ServiceContainer.java#L260-L269) |

**Khi chưa có tour hoạt động, quản trị viên cần thêm tour trước.** Lời nhắc trên web chưa nói rõ ai làm được việc đó. Để kiểm chứng, ưu tiên `WEB-T01` đến `WEB-T04` và `API-T01` đến `API-T04`. Nếu sau này thống nhất cho người điều hành tạo tour, cần thay đổi cả đường vào trên web lẫn quy tắc ở máy chủ, rồi đổi kỳ vọng phân quyền tương ứng.

<a id="matrix"></a>
## 2. Đối chiếu web với API đang khai báo

Các liên kết **J** trỏ tới [web/app.js](../web/app.js), **H** tới [web/index.html](../web/index.html), **W** tới [WebAppServer.java](../src/TourSystem/Presentation/WebAppServer.java), **S** tới [ServiceContainer.java](../src/TourSystem/Presentation/ServiceContainer.java). Liên kết khác ghi tên lớp. Mọi đường dẫn API trong tài liệu có tiền tố **`/api`**, trừ khi đã ghi đủ. `{id}` là ID tài nguyên, không phải mã hiển thị.

`api()` thêm tiền tố, dùng `fetch` cùng origin, gửi JSON và xử lý 401. `submitForm()` luôn dùng POST, đóng hộp thoại và tải lại trang khi thành công. Menu lấy từ `navigationByRole`, còn `navigate()` chỉ đặt trang. Vì vậy cần kiểm tra riêng cả đường vào lẫn quyền HTTP. Xem [J 52–70](../web/app.js#L52-L70), [J 131–149](../web/app.js#L131-L149), [J 340–356](../web/app.js#L340-L356), [J 516–529](../web/app.js#L516-L529), [W 134–147](../src/TourSystem/Presentation/WebAppServer.java#L134-L147). Các quyền mặc định chỉ được tạo khi thiếu vai trò, không ghi đè vai trò đã tồn tại ([S 243–270](../src/TourSystem/Presentation/ServiceContainer.java#L243-L270)).

**Ký hiệu vai trò** dùng A cho `ADMIN`, O cho `OPERATOR`, G cho `GUIDE`, K cho `CUSTOMER`, Ø cho người chưa đăng nhập. **Đã nối** nghĩa là tìm thấy thao tác, lời gọi và nhánh xử lý tương ứng trong mã. **Một phần** nghĩa là có giới hạn về màn hình, dữ liệu hoặc logic liên thông. **Chỉ API** nghĩa là chưa tìm thấy lời gọi trên web.

### 2.1. Phiên, danh mục và đặt chỗ

| Chức năng | Vai trò và HTTP | Đối chiếu tĩnh | Dẫn chứng |
|---|---|---|---|
| Khởi tạo | Ø · `GET /health`, `GET /setup/status`, `POST /setup/admin` | Đã nối. Web kiểm tra khi tải, hiện thiết lập nếu không còn admin chưa khóa. Tạo xong đăng nhập luôn. | [H 35–41](../web/index.html#L35-L41), [J 629–641](../web/app.js#L629-L641), [J 718–734](../web/app.js#L718-L734), [W 165–178](../src/TourSystem/Presentation/WebAppServer.java#L165-L178), [W 490–513](../src/TourSystem/Presentation/WebAppServer.java#L490-L513) |
| Đăng ký, đăng nhập | Ø · `POST /auth/register`, `POST /auth/login` | Đã nối. Đăng ký tạo hồ sơ và tài khoản K. API nhận thêm `identityNo`, web không có ô này. Cả hai trả `{user}` và cookie. | [H 20–34](../web/index.html#L20-L34), [J 598–627](../web/app.js#L598-L627), [W 463–488](../src/TourSystem/Presentation/WebAppServer.java#L463-L488), [AuthService 38–73](../src/TourSystem/Business/ModuleC/AuthService.java#L38-L73) |
| Khôi phục phiên, đăng xuất | A/O/G/K · `GET /session`, `POST /auth/logout` | Đã nối. Lấy người dùng trực tiếp từ phiên, kiểm tra lại khóa và vai trò. Khi logout lỗi mạng, JS vẫn báo đã đăng xuất cục bộ. | [J 725–744](../web/app.js#L725-L744), [W 213–223](../src/TourSystem/Presentation/WebAppServer.java#L213-L223), [W 575–608](../src/TourSystem/Presentation/WebAppServer.java#L575-L608), [W 1030–1037](../src/TourSystem/Presentation/WebAppServer.java#L1030-L1037) |
| Đổi mật khẩu | A/O/G/K · `POST /auth/change-password` | Chỉ API. Cần `oldPassword`, `newPassword`. Khác quy trình quên mật khẩu. | [W 224–229](../src/TourSystem/Presentation/WebAppServer.java#L224-L229), [AuthService 110–123](../src/TourSystem/Business/ModuleC/AuthService.java#L110-L123), [UserAccount 76–90](../src/TourSystem/Domain/ModuleC/UserAccount.java#L76-L90), [J 595–716](../web/app.js#L595-L716) |
| Tổng quan | A/O/G/K · `GET /dashboard` | Đã nối. A xem toàn bộ, K xem booking cá nhân, G theo lịch phân công, O xem tổng hợp. Tối đa 4 chuyến từ hôm nay, 6 booking gần đây cho A/K. Có nhãn sai ở mục 4. | [J 178–215](../web/app.js#L178-L215), [W 770–806](../src/TourSystem/Presentation/WebAppServer.java#L770-L806) |
| Tour | Ø và bốn vai trò · `GET /tours?q=`. A · `POST /tours` | Đã nối như mục 1. Chỉ A thấy cả tour ngừng bán. Trả cả `destinationIds` và `itinerary` nhưng bảng không hiện hai trường này. | [J 218–227](../web/app.js#L218-L227), [W 187–192](../src/TourSystem/Presentation/WebAppServer.java#L187-L192), [W 610–616](../src/TourSystem/Presentation/WebAppServer.java#L610-L616), [W 831–835](../src/TourSystem/Presentation/WebAppServer.java#L831-L835), [Tour 164–166](../src/TourSystem/Domain/ModuleA/Tour.java#L164-L166) |
| Điểm đến | A · `GET /destinations?q=`, `POST /destinations` | Đã nối. Danh mục riêng, trùng tên và quốc gia không phân biệt hoa thường bị từ chối. Không có bước gắn vào tour. | [H 140–148](../web/index.html#L140-L148), [J 230–235](../web/app.js#L230-L235), [J 667–670](../web/app.js#L667-L670), [W 248–261](../src/TourSystem/Presentation/WebAppServer.java#L248-L261), [DestinationService 59–65](../src/TourSystem/Business/ModuleA/DestinationService.java#L59-L65) |
| Tìm kiếm | Web lọc bảng, API hỗ trợ `q` riêng cho tour, điểm đến, tài khoản | Một phần. `applySearch` ẩn dòng theo chữ đã hiển thị. Tìm từ chỉ có trong mô tả tour có thể cho kết quả khác truy vấn API. | [J 360–365](../web/app.js#L360-L365), [J 737](../web/app.js#L737), [W 250](../src/TourSystem/Presentation/WebAppServer.java#L250), [W 297](../src/TourSystem/Presentation/WebAppServer.java#L297), [W 611–613](../src/TourSystem/Presentation/WebAppServer.java#L611-L613), [TourService 54–60](../src/TourSystem/Business/ModuleA/TourService.java#L54-L60) |
| Lịch khởi hành | Ø/K xem chuyến mở, A/O xem tất cả, G theo lịch · `GET /departures`. A/O tạo · `POST /departures` | Đã nối. K cũng có đường vào từ “Xem danh sách” trên Tổng quan. Chuyến mở nếu `SCHEDULED` hoặc `PLANNING`, ngày bắt đầu sau hôm nay và còn ghế. API đọc công khai dù web khởi động ở màn hình xác thực. | [J 203–204](../web/app.js#L203-L204), [J 253–269](../web/app.js#L253-L269), [J 408–428](../web/app.js#L408-L428), [W 193–201](../src/TourSystem/Presentation/WebAppServer.java#L193-L201), [W 618–630](../src/TourSystem/Presentation/WebAppServer.java#L618-L630), [DepartureService 50–68](../src/TourSystem/Business/ModuleB/DepartureService.java#L50-L68) |
| Danh sách và tạo đặt chỗ | A có `REPORT_VIEW` xem tất cả, K xem của mình · `GET /bookings`. Chỉ K · `POST /bookings` | Đã nối. Chọn chuyến theo tour và `openForBooking`, gửi mảng hành khách. ID khách lấy từ phiên. API nhận thêm `identityNo`, `specialRequest`. | [H 97–105](../web/index.html#L97-L105), [J 237–250](../web/app.js#L237-L250), [J 394–419](../web/app.js#L394-L419), [J 643–651](../web/app.js#L643-L651), [W 280–293](../src/TourSystem/Presentation/WebAppServer.java#L280-L293), [W 632–661](../src/TourSystem/Presentation/WebAppServer.java#L632-L661), [BookingService 54–78](../src/TourSystem/Business/ModuleA/BookingService.java#L54-L78) |
| Cọc và trả tiếp | K sở hữu · `POST /bookings/{id}/payments` hoặc `POST /bookings/{id}/deposit` | Một phần. Web chỉ gọi `payments` với `CARD`, số còn thiếu của cọc hoặc toàn bộ dư nợ. Máy chủ cũng nhận cọc từng phần, tự xác nhận khi đủ, hỗ trợ `BANK_TRANSFER` và `E_WALLET`. Đường `deposit` chỉ xử lý cọc. | [J 531–547](../web/app.js#L531-L547), [W 663–695](../src/TourSystem/Presentation/WebAppServer.java#L663-L695), [PaymentService 66–88](../src/TourSystem/Business/ModuleA/PaymentService.java#L66-L88), [PaymentMethod 3–7](../src/TourSystem/Domain/Enums/PaymentMethod.java#L3-L7) |
| Hủy đặt chỗ | K sở hữu · `POST /bookings/{id}/cancel` | Đã nối. Chỉ `PENDING` hoặc `CONFIRMED`. Tính hoàn trước khi hủy, trả `booking` và `refundedAmount`. Web dùng lý do cố định. | [J 244–246](../web/app.js#L244-L246), [J 549–557](../web/app.js#L549-L557), [W 696–709](../src/TourSystem/Presentation/WebAppServer.java#L696-L709), [PaymentService 142–176](../src/TourSystem/Business/ModuleA/PaymentService.java#L142-L176) |

### 2.2. Điều hành, hướng dẫn viên và quản trị

| Chức năng | Vai trò và HTTP | Đối chiếu tĩnh | Dẫn chứng |
|---|---|---|---|
| Kế hoạch | A/O · `GET /operation/plans`, `POST /operation/plans`, `POST /operation/plans/{id}/finalize` | Đã nối tạo, xem, chốt. Chỉ O có menu riêng. A đến trang kế hoạch qua `navigate('plans')` sau khi tạo thành công, không có lối tương đương để trở lại trực tiếp. Mỗi chuyến chỉ có một kế hoạch. | [J 5–17](../web/app.js#L5-L17), [J 272–278](../web/app.js#L272-L278), [J 570–585](../web/app.js#L570-L585), [W 356–379](../src/TourSystem/Presentation/WebAppServer.java#L356-L379), [OperationPlanService 77–84](../src/TourSystem/Business/ModuleB/OperationPlanService.java#L77-L84) |
| Nguồn lực | A/O · `GET /operation/resources` | Đã nối đọc bốn danh mục. O có trang riêng. Cả A/O gọi khi phân công, chỉ đưa hướng dẫn viên và xe `ACTIVE` vào lựa chọn. | [J 280–293](../web/app.js#L280-L293), [J 496–513](../web/app.js#L496-L513), [W 380–384](../src/TourSystem/Presentation/WebAppServer.java#L380-L384), [W 722–728](../src/TourSystem/Presentation/WebAppServer.java#L722-L728) |
| Phân công | A/O · `POST /operation/guide-assignments`, `POST /operation/vehicle-assignments` | Một phần. Gửi `departureId` cùng `guideId` hoặc `vehicleId`. Web chưa gửi `requiredSpecialty`, chưa có trang xem đầy đủ phân công theo chuyến. | [H 117–126](../web/index.html#L117-L126), [J 705–715](../web/app.js#L705-L715), [W 385–408](../src/TourSystem/Presentation/WebAppServer.java#L385-L408), [GuideAssignmentService 21–34](../src/TourSystem/Business/ModuleB/GuideAssignmentService.java#L21-L34), [VehicleAssignmentService 24–33](../src/TourSystem/Business/ModuleB/VehicleAssignmentService.java#L24-L33) |
| Sẵn sàng, bắt đầu, hoàn tất | A/O · `POST /departures/{id}/workflow` | Một phần. Web gửi `ready`, `start`, `complete`. “Kiểm tra sẵn sàng” có thể thay đổi trạng thái. Đường đi từ chuyến mới bị thiếu một bước, xem R1. | [J 260–266](../web/app.js#L260-L266), [J 560–567](../web/app.js#L560-L567), [W 449–453](../src/TourSystem/Presentation/WebAppServer.java#L449-L453), [W 748–768](../src/TourSystem/Presentation/WebAppServer.java#L748-L768), [DepartureWorkflowService 50–72](../src/TourSystem/Business/ModuleB/DepartureWorkflowService.java#L50-L72) |
| Hủy, hoãn, xếp lại lịch chuyến | A/O · cùng `workflow` | Chỉ API với `cancel`, `postpone`, `reschedule`. Hoãn thành công đã tự về `SCHEDULED`. `reschedule` chỉ dành cho chuyến còn `POSTPONED`. | [J 253–269](../web/app.js#L253-L269), [W 758–764](../src/TourSystem/Presentation/WebAppServer.java#L758-L764), [DepartureWorkflowService 21–49](../src/TourSystem/Business/ModuleB/DepartureWorkflowService.java#L21-L49) |
| Tiến độ | G · `GET /progress`, `POST /progress` | Đã nối. Ghi khi có phân công đang hiệu lực và chuyến `IN_PROGRESS`. Đọc theo lịch rồi lọc tác giả là người hiện tại. | [H 172–179](../web/index.html#L172-L179), [J 304–309](../web/app.js#L304-L309), [J 431–438](../web/app.js#L431-L438), [J 695–698](../web/app.js#L695-L698), [W 433–448](../src/TourSystem/Presentation/WebAppServer.java#L433-L448), [W 741–746](../src/TourSystem/Presentation/WebAppServer.java#L741-L746), [TourProgressService 20–34](../src/TourSystem/Business/ModuleB/TourProgressService.java#L20-L34) |
| Sự cố | G xem của mình và tạo, A/O xem tất cả và xử lý · `GET /incidents`, `POST /incidents`, `PATCH /incidents/{id}` | Một phần. G chọn mức độ. O có menu xử lý, A có quyền HTTP nhưng thiếu mục sự cố. Nút chỉ gửi `RESOLVED`, API còn nhận `IN_PROGRESS`, `HANDED_OVER`. | [J 5–22](../web/app.js#L5-L22), [J 295–302](../web/app.js#L295-L302), [J 440–446](../web/app.js#L440-L446), [J 587–593](../web/app.js#L587-L593), [J 700–703](../web/app.js#L700-L703), [W 409–432](../src/TourSystem/Presentation/WebAppServer.java#L409-L432), [W 730–739](../src/TourSystem/Presentation/WebAppServer.java#L730-L739), [TourIncident 30–39](../src/TourSystem/Domain/ModuleB/TourIncident.java#L30-L39) |
| Tài khoản và vai trò | A · `GET /admin/accounts?q=`, `GET /admin/roles`, `POST /admin/accounts` | Đã nối. Cần `ACCOUNT_VIEW` để liệt kê, `ACCOUNT_MANAGE` để lấy vai trò hoặc tạo. Loại K khỏi danh sách vai trò. Mã O phải có, mã G phải tra được hồ sơ. Form tạo chưa bắt buộc nhập mã theo vai trò như form sửa. | [H 150–170](../web/index.html#L150-L170), [J 311–322](../web/app.js#L311-L322), [J 449–483](../web/app.js#L449-L483), [J 672–675](../web/app.js#L672-L675), [W 294–338](../src/TourSystem/Presentation/WebAppServer.java#L294-L338) |
| Gán quyền, khóa và mở | A · `PATCH /admin/accounts/{id}/role`, `POST /admin/accounts/{id}/lock`, `POST /admin/accounts/{id}/unlock` | Đã nối. Nút của chính mình bị vô hiệu hóa. Server kiểm tra tự sửa và admin hoạt động khác. Route gán vai trò dùng `ACCOUNT_MANAGE` và `AccountService.assignRole`, không gọi `AuthorizationService.AssignRole` kiểm `ACCOUNT_ASSIGN_ROLE`. | [J 316–320](../web/app.js#L316-L320), [J 485–493](../web/app.js#L485-L493), [J 677–693](../web/app.js#L677-L693), [W 339–355](../src/TourSystem/Presentation/WebAppServer.java#L339-L355), [W 515–573](../src/TourSystem/Presentation/WebAppServer.java#L515-L573), [AccountService 75–81](../src/TourSystem/Business/ModuleC/AccountService.java#L75-L81), [AuthorizationService 23–31](../src/TourSystem/Business/ModuleC/AuthorizationService.java#L23-L31) |
| Báo cáo | A có `REPORT_VIEW` · `GET /reports/summary` | Đã nối bốn số tổng hợp gồm tổng booking, thực thu sau hoàn, số chuyến và số booking `CONFIRMED`. Tính trực tiếp, không gọi ba bộ lập báo cáo chi tiết. | [J 324–331](../web/app.js#L324-L331), [W 454–458](../src/TourSystem/Presentation/WebAppServer.java#L454-L458), [W 808–815](../src/TourSystem/Presentation/WebAppServer.java#L808-L815), [PaymentService 180–187](../src/TourSystem/Business/ModuleA/PaymentService.java#L180-L187), [PaymentTransaction 89–92](../src/TourSystem/Domain/ModuleA/PaymentTransaction.java#L89-L92) |

Khi đối chiếu các đường dẫn và phương thức do `web/app.js` tạo, kể cả đường dẫn động, đều tìm thấy nhánh HTTP tương ứng. Sự tồn tại của nhánh xử lý chưa chứng minh toàn bộ quy trình chạy được.

<a id="gaps"></a>
## 3. Có nghiệp vụ Java nhưng chưa có đường thao tác tương ứng

Đối chiếu các phương thức sau với danh sách route tại [W 165–211](../src/TourSystem/Presentation/WebAppServer.java#L165-L211), [W 213–461](../src/TourSystem/Presentation/WebAppServer.java#L213-L461), [W 663–713](../src/TourSystem/Presentation/WebAppServer.java#L663-L713), [W 748–768](../src/TourSystem/Presentation/WebAppServer.java#L748-L768) và các hàm dựng trang, gắn sự kiện tại [J 334–390](../web/app.js#L334-L390), [J 595–716](../web/app.js#L595-L716). “Chưa nối” ở đây giới hạn trong web và HTTP của repo, không hàm ý mọi phương thức nội bộ đều phải công khai.

| Phần còn thiếu trên web/API | Đã có trong mã | Tác động |
|---|---|---|
| Sửa, ngừng tour, gắn điểm đến, thay đổi lịch trình từng ngày, giá và sức chứa | [TourService 37–51](../src/TourSystem/Business/ModuleA/TourService.java#L37-L51), [TourService 63–114](../src/TourSystem/Business/ModuleA/TourService.java#L63-L114) | Thêm điểm đến không tự gắn vào tour. Không có route ghi các trường lịch trình trả về trong `TourView`. |
| Sửa hoặc ngừng điểm đến, quản lý hồ sơ khách hàng riêng | [DestinationService 27–41](../src/TourSystem/Business/ModuleA/DestinationService.java#L27-L41), [CustomerService 24–56](../src/TourSystem/Business/ModuleA/CustomerService.java#L24-L56) | Web có đăng ký và đặt chỗ cá nhân, thiếu trang quản lý khách và cập nhật hồ sơ qua service này. |
| Chốt danh sách khách, xem lịch sử giao dịch, cập nhật giao dịch riêng | [BookingService 96–104](../src/TourSystem/Business/ModuleA/BookingService.java#L96-L104), [PaymentService 90–130](../src/TourSystem/Business/ModuleA/PaymentService.java#L90-L130) | Hiện chỉ thấy số tổng theo booking. Xác nhận booking và hoàn tiền được gọi gián tiếp khi trả tiền hoặc hủy. |
| Sửa ngày và sức chứa trực tiếp, cập nhật kế hoạch, thêm nhu cầu phòng và bữa ăn | [DepartureService 32–45](../src/TourSystem/Business/ModuleB/DepartureService.java#L32-L45), [OperationPlanService 54–76](../src/TourSystem/Business/ModuleB/OperationPlanService.java#L54-L76), [OperationPlanService 86–123](../src/TourSystem/Business/ModuleB/OperationPlanService.java#L86-L123) | Chưa có cách tính lại bản nháp khi số khách đổi. Kế hoạch tạo khi chưa có khách có thể mắc kẹt vì không thể chốt kế hoạch rỗng hay tạo lại. Xem [OperationPlan 46–52](../src/TourSystem/Domain/ModuleB/OperationPlan.java#L46-L52). |
| Tạo/sửa hướng dẫn viên, xe, đối tác, dịch vụ | [GuideService 13–21](../src/TourSystem/Business/ModuleB/GuideService.java#L13-L21), [VehicleService 13–17](../src/TourSystem/Business/ModuleB/VehicleService.java#L13-L17), [PartnerService 13–30](../src/TourSystem/Business/ModuleB/PartnerService.java#L13-L30), [ServiceCatalogService 21–40](../src/TourSystem/Business/ModuleB/ServiceCatalogService.java#L21-L40) | Tạo tài khoản G cần hồ sơ có sẵn. Kho mới trống không tự cung cấp người hoặc xe để phân công. |
| Đổi/hủy phân công riêng, đặt/xác nhận/hủy dịch vụ và ghi chi phí | [GuideAssignmentService 35–60](../src/TourSystem/Business/ModuleB/GuideAssignmentService.java#L35-L60), [VehicleAssignmentService 34–37](../src/TourSystem/Business/ModuleB/VehicleAssignmentService.java#L34-L37), [ServiceReservationService 20–65](../src/TourSystem/Business/ModuleB/ServiceReservationService.java#L20-L65) | Chưa có màn hình sửa phân công hoặc quản lý đặt dịch vụ bắt buộc. Việc giải phóng tự động là luồng riêng. |
| Quên mật khẩu bằng mã, tra nhật ký truy cập, cập nhật email tài khoản | [S 231–240](../src/TourSystem/Presentation/ServiceContainer.java#L231-L240), [PasswordResetService 45–109](../src/TourSystem/Business/ModuleC/PasswordResetService.java#L45-L109), [AccessLogService 20–34](../src/TourSystem/Business/ModuleC/AccessLogService.java#L20-L34), [AccountService 59–71](../src/TourSystem/Business/ModuleC/AccountService.java#L59-L71) | Đã có service, thiếu form và route tương ứng. Ghi nhật ký từ xác thực vẫn có tại [AuthService 135–141](../src/TourSystem/Business/ModuleC/AuthService.java#L135-L141). |
| Báo cáo doanh thu theo tour, thống kê trạng thái và lợi nhuận chuyến | [S 225–229](../src/TourSystem/Presentation/ServiceContainer.java#L225-L229), [RevenueReportService 22–48](../src/TourSystem/Business/ModuleD/RevenueReportService.java#L22-L48), [BookingStatisticsService 17–32](../src/TourSystem/Business/ModuleD/BookingStatisticsService.java#L17-L32), [ProfitReportService 21–41](../src/TourSystem/Business/ModuleD/ProfitReportService.java#L21-L41) | Chưa có API hay bộ lọc web truyền `ReportCriteria` vào các service này. |

**Chiều ngược lại**. Nút thông báo chỉ hiện câu “Không có thông báo mới.” ở [J 739](../web/app.js#L739). Khối trợ giúp là nội dung tĩnh tại [H 58–63](../web/index.html#L58-L63). Chưa thấy lời gọi tải dữ liệu cho hai mục này.

<a id="risks"></a>
## 4. Rủi ro cần xác minh khi chạy

Các dự đoán dưới đây dựa trên đường đi của mã. Ưu tiên R1–R3 khi có môi trường thử riêng.

### R1 · Chuyến mới có thể không bao giờ tới bước bắt đầu

1. Chuyến mới ở `SCHEDULED`. Lập, chốt kế hoạch chỉ ghi đối tượng `OperationPlan`, không đổi trạng thái chuyến. [TourDeparture 17–28](../src/TourSystem/Domain/ModuleB/TourDeparture.java#L17-L28), [OperationPlanService 77–84](../src/TourSystem/Business/ModuleB/OperationPlanService.java#L77-L84), [OperationPlanService 124–127](../src/TourSystem/Business/ModuleB/OperationPlanService.java#L124-L127).
2. Trạng thái `SCHEDULED` chỉ đi tới `PLANNING`, `POSTPONED` hoặc `CANCELLED`. Chỉ `PLANNING` cho đi tới `READY` trong hai trạng thái web hiện nút. [ScheduledState 5–8](../src/TourSystem/Domain/ModuleB/ScheduledState.java#L5-L8), [PlanningState 5–8](../src/TourSystem/Domain/ModuleB/PlanningState.java#L5-L8), [J 264](../web/app.js#L264).
3. Không thấy hành động chuyển sang `PLANNING` trong [W 748–768](../src/TourSystem/Presentation/WebAppServer.java#L748-L768). Nếu thiếu điều kiện, `ready` ném `IllegalStateException` và dự kiến trả 409. Nếu đủ điều kiện, service gọi thẳng `transitionTo(READY)`. Từ `SCHEDULED` sẽ ném `InvalidStateTransitionException`, dự kiến vào nhánh 500 theo R4. [ReadinessService 30–66](../src/TourSystem/Business/ModuleB/ReadinessService.java#L30-L66), [TourDeparture 50–57](../src/TourSystem/Domain/ModuleB/TourDeparture.java#L50-L57).
4. Mã test Java tự chuyển sang `PLANNING` trước khi gọi `markDepartureReady` ([TuanModuleTests 266–280](TuanModuleTests.java#L266-L280)). Ca WEB-20 trong [kế hoạch sẵn có](WebAcceptanceTestPlan.md#L148-L153) còn cần chuyến `IN_PROGRESS` để G ghi nhận tiến độ và sự cố. Dùng `WEB-O05`, `API-F02` với chuyến mới và `API-F03` với dữ liệu đã ở `PLANNING` để phân biệt hai tình huống.

### R2 · Hủy, hoãn hoặc hoàn tất chuyến có thể để lại booking sai trạng thái

`ServiceContainer` chỉ đăng ký `ResourceReleaseListener` cho bộ phát sự kiện dùng trên web ([S 191–196](../src/TourSystem/Presentation/ServiceContainer.java#L191-L196), [ResourceReleaseListener 14–31](../src/TourSystem/Business/ModuleB/ResourceReleaseListener.java#L14-L31)). Có `BookingDepartureListener` với logic hủy và hoàn toàn bộ khi hủy/hoãn, hoàn tất booking khi kết thúc chuyến ([BookingDepartureListener 27–60](../src/TourSystem/Business/ModuleA/BookingDepartureListener.java#L27-L60)), nhưng không thấy đăng ký listener này trong cấu hình trên. Vì vậy cần đọc lại **cả chuyến, đặt chỗ và số tiền** sau thao tác. Mã 200 của chuyến chưa đủ chứng minh đồng bộ. Xem `API-F06` đến `API-F08`.

### R3 · Đặt cọc khi hết hạn và công nợ sau hủy

- `getPayableBooking` chặn `CANCELLED` nhưng không kiểm tra thời hạn giữ ghế. Luồng HTTP ghi tiền trước rồi mới gọi `ConfirmBooking`, nơi dọn chỗ quá hạn. Nếu booking vẫn `PENDING` khi gửi đủ cọc sau hạn, có khả năng **ghi tiền thành công rồi hủy booking và trả 409**, chưa thấy hoàn bù trong nhánh đó. Đếm ghế đã loại phiếu hết hạn dù trạng thái chưa được dọn. [PaymentService 286–293](../src/TourSystem/Business/ModuleA/PaymentService.java#L286-L293), [W 679–693](../src/TourSystem/Presentation/WebAppServer.java#L679-L693), [BookingService 83–93](../src/TourSystem/Business/ModuleA/BookingService.java#L83-L93), [BookingService 124–133](../src/TourSystem/Business/ModuleA/BookingService.java#L124-L133), [Booking 120–126](../src/TourSystem/Domain/ModuleA/Booking.java#L120-L126), [Booking 153–163](../src/TourSystem/Domain/ModuleA/Booking.java#L153-L163), [BookingQueryService 34–40](../src/TourSystem/Business/ModuleA/BookingQueryService.java#L34-L40).
- `GetAmountDue` trả 0 khi booking đã hủy. `bookingView` tự tính `max(totalAmount − amountPaid, 0)` kể cả sau hoàn toàn bộ, nên có thể trả dư nợ bằng cả giá tour. Web ẩn nút thanh toán sau hủy. [PaymentService 133–139](../src/TourSystem/Business/ModuleA/PaymentService.java#L133-L139), [W 817–828](../src/TourSystem/Presentation/WebAppServer.java#L817-L828), [J 243–249](../web/app.js#L243-L249). Kiểm bằng `API-B11` và `API-B13`.

### R4 · Phân biệt lỗi dữ liệu với lỗi máy chủ

[W 134–147](../src/TourSystem/Presentation/WebAppServer.java#L134-L147) ánh xạ `AuthorizationException` sang 403, `NotFoundException` sang 404, `ValidationException`, `IllegalArgumentException` và lỗi phân tích JSON sang 400, `BusinessRuleException` và `IllegalStateException` sang 409. `ApiFailure` có mã riêng. Phần còn lại trả 500.

| Trường hợp | Nguồn phát sinh | Dự đoán tĩnh và tiêu chí đề xuất |
|---|---|---|
| Còn ít nhất một ghế nhưng nhóm vượt số ghế, phân công trùng lịch, chuyển trạng thái không hợp lệ | [BookingService 180–184](../src/TourSystem/Business/ModuleA/BookingService.java#L180-L184), [GuideAssignmentService 29–31](../src/TourSystem/Business/ModuleB/GuideAssignmentService.java#L29-L31), [VehicleAssignmentService 30](../src/TourSystem/Business/ModuleB/VehicleAssignmentService.java#L30), [TourDeparture 50–54](../src/TourSystem/Domain/ModuleB/TourDeparture.java#L50-L54) | Các lớp [InsufficientCapacityException 3](../src/TourSystem/Exceptions/InsufficientCapacityException.java#L3), [ScheduleConflictException 3](../src/TourSystem/Exceptions/ScheduleConflictException.java#L3), [InvalidStateTransitionException 3](../src/TourSystem/Exceptions/InvalidStateTransitionException.java#L3) kế thừa trực tiếp `TourSystemException`, dự kiến 500. Đề xuất 409 và thông báo nghiệp vụ. Riêng chuyến hết sạch chỗ bị từ chối sớm với 409. |
| Chuỗi ngày không hợp lệ | `LocalDate.parse` tại [W 270–273](../src/TourSystem/Presentation/WebAppServer.java#L270-L273), [W 652–656](../src/TourSystem/Presentation/WebAppServer.java#L652-L656), [W 1012–1016](../src/TourSystem/Presentation/WebAppServer.java#L1012-L1016) | `DateTimeParseException` không có nhánh riêng, dự kiến 500. Đề xuất 400. Khác với hai ngày hợp lệ bị đảo thứ tự, đã có kiểm tra 400. |

### R5 · Kiểm tra đầu vào chưa đồng nhất

- Form chọn tour `ACTIVE` nhưng máy chủ tạo chuyến chỉ kiểm tra ID không trống, thứ tự ngày, sức chứa dương và số khách tối thiểu. Chưa thấy tra tour tồn tại, đang bán hoặc so sánh `capacity` với `maxCapacity` trước khi lưu. `departureView` thay tên không tra được bằng “Tour đã lưu trữ”. [J 422–428](../web/app.js#L422-L428), [W 267–278](../src/TourSystem/Presentation/WebAppServer.java#L267-L278), [TourDeparture 21–28](../src/TourSystem/Domain/ModuleB/TourDeparture.java#L21-L28), [DepartureService 27–31](../src/TourSystem/Business/ModuleB/DepartureService.java#L27-L31), [W 837–845](../src/TourSystem/Presentation/WebAppServer.java#L837-L845). Đối chiếu `API-D04`.
- Đăng ký khách có `minlength=3` trên web, trong khi `Register` và hàm tạo `UserAccount` chỉ kiểm tra tên khác rỗng. `CreateAccount` cho nhân viên kiểm tra tối thiểu 3. Ghi chú tiến độ và mô tả sự cố cũng có ngưỡng 3 trên web, lớp nghiệp vụ chỉ yêu cầu khác rỗng. [H 29](../web/index.html#L29), [H 176](../web/index.html#L176), [H 186](../web/index.html#L186), [AuthService 42–46](../src/TourSystem/Business/ModuleC/AuthService.java#L42-L46), [UserAccount 20–25](../src/TourSystem/Domain/ModuleC/UserAccount.java#L20-L25), [AccountService 22–27](../src/TourSystem/Business/ModuleC/AccountService.java#L22-L27), [TourProgressLog 15–19](../src/TourSystem/Domain/ModuleB/TourProgressLog.java#L15-L19), [TourIncident 17–21](../src/TourSystem/Domain/ModuleB/TourIncident.java#L17-L21).

### R6 · Số liệu và thao tác trên giao diện dễ gây hiểu nhầm

- G thấy “Nhật ký gần đây” lấy từ `recentBookings.length` dù server gán danh sách này rỗng cho G. O thấy “Đặt chỗ đang giữ” nhưng số đếm bao gồm mọi trạng thái. [J 188–197](../web/app.js#L188-L197), [W 781–805](../src/TourSystem/Presentation/WebAppServer.java#L781-L805).
- `HANDED_OVER` là trạng thái kết thúc, web vẫn hiện nút xử lý vì chỉ loại `RESOLVED`. Lần PATCH tiếp theo dự kiến trả 409. [J 295–302](../web/app.js#L295-L302), [TourIncident 30–38](../src/TourSystem/Domain/ModuleB/TourIncident.java#L30-L38).
- Lịch G loại `CANCELLED` nhưng vẫn có thể gồm phân công `REPLACED`. Khi kết thúc chuyến, giải phóng phân công bằng cách hủy nó. `GET /progress` duyệt theo lịch nên nhật ký cũ có thể biến mất khỏi danh sách G mặc dù service đã lưu. [GuideAssignmentService 65–76](../src/TourSystem/Business/ModuleB/GuideAssignmentService.java#L65-L76), [ResourceReleaseListener 26–30](../src/TourSystem/Business/ModuleB/ResourceReleaseListener.java#L26-L30), [W 741–746](../src/TourSystem/Presentation/WebAppServer.java#L741-L746), [TourProgressService 27–33](../src/TourSystem/Business/ModuleB/TourProgressService.java#L27-L33).

<a id="data"></a>
## 5. Dữ liệu giả và quy ước cho lần chạy sau

**Tất cả các ca dưới đây đều chưa chạy.** Mỗi hàng có tiền điều kiện riêng. Các biến thể trong một hàng dùng cùng bước và chạy độc lập trên dữ liệu sạch, trừ khi ghi rõ chuỗi liên tiếp. Dùng mã duy nhất cho ca tạo mới. Không dùng tài khoản hay ID thật. Quan sát Network khi thử web, kiểm tra trạng thái trước và sau bằng GET. Không ghi lại cookie hoặc mật khẩu trong bằng chứng.

- **Kết quả mong đợi** mặc định là hợp đồng suy ra từ mã. Nhãn **[Đề xuất]** chỉ tiêu chí nghiệm thu khi mã có dấu hiệu thiếu hoặc mâu thuẫn. “Dự kiến” đi cùng nhãn này mô tả hành vi có thể khác của bản hiện tại. **[Mẫu]** cần trạng thái chuẩn bị sẵn riêng, không giả định tạo được qua web. Thiếu dữ liệu thì ghi “Bị chặn”, không ghi “Đạt”.
- Gửi JSON với `Content-Type: application/json`. Mỗi người có một phiên riêng, giữ cookie `TOUR_SESSION` của chính mình. `Ø` không gửi cookie. Lỗi API mong có `message` khác rỗng và không thay đổi đối tượng nghiệp vụ ngoài dự kiến. Với thao tác ghi bị từ chối, đọc lại bằng vai trò được phép. Xem [W 76–79](../src/TourSystem/Presentation/WebAppServer.java#L76-L79), [W 957–965](../src/TourSystem/Presentation/WebAppServer.java#L957-L965), [W 1046–1055](../src/TourSystem/Presentation/WebAppServer.java#L1046-L1055), [W 1094–1102](../src/TourSystem/Presentation/WebAppServer.java#L1094-L1102).
- `D` là ngày trên máy chủ. Thay `D+n` bằng ngày ISO `yyyy-MM-dd`. Thay ký hiệu ID bằng `id` trả về. `roleId` lấy từ `GET /admin/roles`, `personId` của G dùng ID hồ sơ hướng dẫn viên trong `GET /operation/resources`. Không dùng ID tài khoản thay ID hồ sơ.
- Giả định cấu hình mặc định, cọc 30% làm tròn `HALF_UP` đến đồng, giữ ghế 30 phút, mật khẩu từ 8 ký tự có chữ và số. Cổng giả `MockPaymentGateway(1.0)`, hoàn toàn bộ khi không có bậc hoàn. Giá chuẩn nhân số người, kể cả trẻ em. Định mức kế hoạch thực tế truyền vào là 15 khách/hướng dẫn viên và 40 khách/xe, khác giá trị cấu hình `guidePerPassengers=20`. [AppConfig 26–47](../src/TourSystem/Data/AppConfig.java#L26-L47), [S 186–187](../src/TourSystem/Presentation/ServiceContainer.java#L186-L187), [S 210–222](../src/TourSystem/Presentation/ServiceContainer.java#L210-L222), [PasswordPolicy 15–29](../src/TourSystem/Business/ModuleC/PasswordPolicy.java#L15-L29), [StandardPricingStrategy 11–17](../src/TourSystem/Business/ModuleA/StandardPricingStrategy.java#L11-L17), [Booking 104–112](../src/TourSystem/Domain/ModuleA/Booking.java#L104-L112), [FullRefundPolicy 10–15](../src/TourSystem/Business/ModuleA/FullRefundPolicy.java#L10-L15).

| Mẫu | Nội dung dùng trong ca |
|---|---|
| A, O, G1, G2, K1, K2 | Tên `qaadmin`, `qaops`, `qaguide1`, `qaguide2`, `qakh1`, `qakh2` theo vai trò mục 2. Email bằng tên đăng nhập thêm `@example.test`. Mật khẩu giả `Tour1234`. O liên kết `NV-QA-01`. G1/G2 có hai hồ sơ khác nhau. |
| U | `{"username":"qakh3","password":"Tour1234","email":"qakh3@example.test","fullName":"Nguyễn An","phone":"0900000003"}`. Khi tạo admin chỉ lấy ba trường đầu và thay bằng thông tin A. |
| T, X | T là `{"code":"QA-HL","name":"Hạ Long","description":"Vịnh xanh","durationDays":2,"basePrice":1000000,"maxCapacity":20}`. X là `{"name":"Hạ Long","country":"Việt Nam","region":"Quảng Ninh"}`. T− là tour khác đã `DISCONTINUED` trong bộ mẫu. |
| C | `{"tourId":"<T.id>","startDate":"<D+10>","endDate":"<D+11>","capacity":4,"minParticipants":1}`. Mặc định `SCHEDULED`, còn 4 ghế, chưa có kế hoạch. |
| P, Q | P là `{"fullName":"Trần An","dateOfBirth":"1995-05-20","type":"ADULT"}`. Q là `{"fullName":"Trần Bình","dateOfBirth":"<D trừ 7 năm>","type":"CHILD"}`. |
| B, B+ | B tạo bởi K1 với `{"departureId":"<C.id>","passengers":[P]}` sau khi thay P bằng object. Tổng 1.000.000 đ, cọc 300.000 đ. B đang `PENDING` chưa trả, B+ là biến thể đã cọc đủ `CONFIRMED`. |
| G1, V, L | Hồ sơ G1 `ACTIVE`, chuyên môn “Biển”. V là xe `ACTIVE` 16 ghế. L là kế hoạch của C. Mặc định không trùng lịch. |
| Cđủ, Ck, Cr, Ci | Cđủ là C có B+, L `FINAL`, G1 và V đã phân công, không có dịch vụ bắt buộc khác. Ck giống Cđủ nhưng có sẵn `PLANNING`. Cr là chuyến `READY` ngày D. Ci là chuyến `IN_PROGRESS` ngày D có B+, G1 được phân công, G2 không được phân công. Mỗi biến thể dùng môi trường độc lập. |
| R | Bộ đối soát có đúng 2 chuyến và 3 booking gồm B+ của K1, một booking của K2 đã thu rồi hoàn đủ 300.000 đ và một booking `PENDING` chưa thu của K2. Mọi số tiền đều tính bằng đồng. |

<a id="web"></a>
## 6. Ca kiểm thử web

### 6.1. Khởi tạo, xác thực và điều hướng

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| WEB-S01 | Ø, kho thử mới | A | Mở trang gốc, xem hướng dẫn mật khẩu, nhập A và gửi. Đăng xuất rồi tải lại. | Hiện thiết lập lần đầu, POST trả 201, vào Tổng quan quản trị. Lần sau chỉ hiện đăng nhập. |
| WEB-S02 | Đã có A, Ø | U mới, bỏ trống ngày sinh | Chọn Đăng ký, điền U, gửi rồi tải lại. | Tự vào Tổng quan K, thấy đúng tên, có Khám phá tour và Đặt chỗ của tôi. Phiên còn hiệu lực sau tải lại. |
| WEB-S03 | Ø, đã có K1 | U với tên 2 ký tự, mật khẩu `Tour123`, email trùng K1, từng lần riêng | Gửi mỗi biến thể, theo dõi Network và thông báo. | Tên ngắn bị chặn ở trình duyệt. Mật khẩu 7 ký tự nhận 400, trùng email nhận 409. Không vào ứng dụng. |
| WEB-S04 | Ø, A đã thiết lập | O với mật khẩu sai, rồi đúng | Đăng nhập sai, nhập lại đúng, đăng xuất và tải lại. | Thấy lỗi sau 401, lần đúng vào Tổng quan O. Sau đăng xuất thành công trở về đăng nhập, không khôi phục phiên cũ. |
| WEB-S05 | Có phiên của từng vai trò | A, O, G1, K1 | Lần lượt mở menu trên màn hình rộng và hẹp, chọn từng mục. | A có tài khoản, báo cáo và danh mục. O có kế hoạch, nguồn lực và sự cố. G1 có lịch, tiến độ, báo cáo sự cố. K1 có tour và đặt chỗ. Vai trò ngoài A không thấy menu tài khoản. |
| WEB-S06 | K1 đang ở Tổng quan, phiên hết hạn | Trang đặt chỗ | Mở Đặt chỗ của tôi, kiểm tra phản hồi và trang đang hiện. | GET được bảo vệ trả 401, web hiện đăng nhập, ẩn nội dung cá nhân. |
| WEB-S07 | A, trang tour có T | `QA-HL`, `Vịnh xanh`, chuỗi rỗng | Lần lượt nhập vào ô tìm kiếm rồi xóa, theo dõi yêu cầu mới. | Mã tìm thấy T. Từ chỉ có trong mô tả không khớp dòng T. Xóa lọc khôi phục bảng. Không gọi `?q=`. |
| WEB-S08 | A, phiên còn hạn | Một lần lỗi mạng khi tải tour | Trong trình duyệt thử, ngắt kết nối, mở Tour du lịch, khôi phục kết nối và chọn Thử lại. | Có khung lỗi thay vì bảng cũ. Lần thử lại tải danh sách, các nút vẫn dùng được. |

### 6.2. Tạo tour và tạo chuyến

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| WEB-T01 | O, có T | Menu và Tổng quan | Tìm mục Tour du lịch và nút Thêm tour, mở Chuyến khởi hành, bấm Tạo chuyến. | Không có mục quản lý tour hay nút Thêm tour. Có danh sách chọn T, không có ô tạo mã/giá tour mới. Chỉ đọc tour, không POST tour. |
| WEB-T02 | O, không có tour `ACTIVE` | Danh mục rỗng hoặc chỉ có T− | Bấm Tạo chuyến, quan sát thông báo và Network. | GET tour xong hiện “Hãy tạo tour trước khi lập chuyến khởi hành.” Không mở form tạo tour hay chuyến, không có POST. |
| WEB-T03 | A, mã T chưa dùng | T | Tour du lịch → Thêm tour → điền T → Lưu tour. Tải lại bảng. | POST `/tours` có đủ trường, ba trường số là số. Trả 201, đóng form, đúng một dòng T `ACTIVE`. Không tạo chuyến. |
| WEB-T04 | O, có T và T− | C | Chuyến khởi hành → Tạo chuyến → chọn T → nhập ngày và số ghế → Lưu chuyến. | Chỉ T chọn được. POST `/departures` mang ID của T, trả 201. Dòng mới `SCHEDULED`, còn 4/4. Số tour giữ nguyên. |
| WEB-T05 | A, mã mới | T với số ngày, giá, sức chứa đều 1. Thử riêng 0 ở mỗi trường | Điền ba biến thể không hợp lệ trước, sau đó lưu bộ giá trị 1. | Mỗi giá trị 0 bị kiểm tra `min` chặn trước POST. Bộ 1 được lưu một lần. |
| WEB-T06 | A, đã có T | Mã `qa-hl`, sau đó `QA-HL2` | Lưu bản trùng rồi sửa mã và gửi lại. | Lần đầu 409, form giữ dữ liệu và cho thử lại. Lần sau 201, không thêm dòng trùng. Kiểm tra lỗi có đọc được khi hộp thoại mở. |
| WEB-T07 | A, chưa có X | X, sau đó đổi hoa thường tên và quốc gia | Vào Điểm đến, thêm hai lần, xem lại T. | Lần đầu có điểm đến hoạt động, lần sau báo trùng. Form tour không có mục gán X. |
| WEB-T08 | A hoặc O, T đang bán | C với kết thúc D+9 hoặc tối thiểu 5 | Lần lượt lưu từng biến thể, sửa lại C rồi lưu. | Hai lần sai bị từ chối 400, không thêm dòng. C hợp lệ lưu được. |
| WEB-T09 | K1, T chưa có chuyến mở | T | Vào Khám phá tour, bấm Đặt chỗ. | Không thấy Thêm tour. Web báo chưa có chuyến nhận đặt, không mở form hay POST booking. |

### 6.3. Đặt chỗ, thanh toán và hủy

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| WEB-B01 | K1, C và một chuyến của tour khác | P, Q | Từ T bấm Đặt chỗ. Thử xóa dòng cuối, thêm Q, điền P và gửi. | Chỉ có chuyến mở của T. Không xóa được hành khách cuối. Tạo booking 2 người `PENDING`, tổng 2.000.000 đ, nút cọc 600.000 đ. |
| WEB-B02 | K1, C mở | P có ngày sinh D+1 | Lưu, xem lỗi, sửa ngày rồi gửi lại. | Lần đầu 400, chỗ không giảm, form cho sửa. Lần sau có B, còn 3 ghế. |
| WEB-B03 | Hai phiên K1 và K2, chỉ còn một ghế | Mỗi người một P riêng | Cả hai mở form trước. K1 lưu trước, K2 lưu sau. | K1 thành công. K2 bị từ chối vì chuyến đã đóng, không phát sinh booking thứ hai. Tải lại không còn lựa chọn này. |
| WEB-B04 | K1 có B còn hạn | 300.000 đ và 700.000 đ | Bấm Đặt cọc, từ chối xác nhận. Bấm lại và đồng ý. Sau đó thanh toán hết. | Khi từ chối không POST. Hai lần đồng ý đều gửi `payments` với `CARD`. Sau cọc là `CONFIRMED`, sau trả đủ hiện 1.000.000 đ đã trả và hết nút thanh toán. |
| WEB-B05 | K1 có B+ còn trước ngày đi | Hủy, hoàn toàn bộ | Bấm Hủy, quay lại, kiểm tra dòng. Bấm lại và đồng ý, tải lại. | Quay lại không đổi dữ liệu. Đồng ý hiện đã hoàn 300.000 đ, dòng `CANCELLED`, không còn nút thanh toán/hủy, trả lại một ghế. |
| WEB-B06 | K1 có B, K2 chưa đặt | K2 rồi A | Đăng nhập riêng, xem Tổng quan và Đặt chỗ của từng người. | K2 không thấy B. A thấy mã khách và B nhưng không có nút trả tiền hay hủy thay K1. |

### 6.4. Điều hành và hướng dẫn viên

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| WEB-O01 | O, có C với B+ | C | Bấm Lập kế hoạch, xem bản nháp rồi chốt và tải lại. | Chuyển sang Kế hoạch vận hành, 1 khách, 2 yêu cầu, chi phí 0. Sau chốt là `FINAL`, không còn nút chốt. |
| WEB-O02 | O, C chưa có khách xác nhận | C có duy nhất B | Lập kế hoạch, thử chốt rồi quay lại thử lập lần hai. | Bản nháp 0 khách và 0 yêu cầu. Chốt và tạo trùng đều 409. Không có nút tính lại bản nháp. |
| WEB-O03 | O, kho chưa có người và xe hoạt động | C | Mở Hướng dẫn & phương tiện rồi bấm Phân công tại C. | Có trạng thái rỗng, không có nút thêm hồ sơ. Báo thiếu nguồn lực, không gửi lệnh phân công. |
| WEB-O04 | [Mẫu] O, G1 và V rảnh, thêm một xe không hoạt động | C, G1, V | Bấm Phân công, lưu G1. Mở lại, đổi loại sang xe và lưu V. G1 xem Lịch phân công. | Chỉ chọn được nguồn lực hoạt động. Hai POST đúng loại ID, mỗi lần 201. G1 thấy C, chưa thể ghi tiến độ khi chưa khởi hành. |
| WEB-O05 | [Mẫu] O có G1, V và tour T | Tạo C từ web, K1 tạo B và cọc đủ | O lập và chốt kế hoạch, phân công G1 và V, bấm Kiểm tra sẵn sàng, xác nhận và tải lại. | **[Đề xuất]** Chuyến đủ điều kiện đạt `READY`, hiện Bắt đầu. R1 dự kiến 500 và vẫn `SCHEDULED`. Ghi trạng thái từng bước, không thay bằng Ck. |
| WEB-O06 | [Mẫu] O có Ck đủ điều kiện, ngày đi còn ở tương lai | `ready` rồi `start` | Kiểm tra sẵn sàng, xác nhận, thử Bắt đầu ngay. | `READY` được lưu. Lần bắt đầu sớm báo chưa đến ngày, vẫn `READY`. |
| WEB-O07 | [Mẫu] O có Cr, G1 có phân công | Ghi chú “Đã tới bến” | O bắt đầu. G1 mở Tiến độ tour, thử nhập 2 ký tự rồi nhập ghi chú và lưu. | Chuyến `IN_PROGRESS`. Nội dung ngắn bị trình duyệt chặn. Nội dung hợp lệ có trong nhật ký G1 với đúng chuyến. |
| WEB-O08 | [Mẫu] G1 có Ci, G2 không được phân công | `CRITICAL`, “Xe gặp sự cố” | G1 báo sự cố. G2 mở lịch và danh sách sự cố. O thử hoàn tất, đánh dấu sự cố đã xử lý rồi hoàn tất lại. | G2 không thấy Ci hoặc báo cáo. O bị chặn lúc sự cố mở, sau xử lý thấy `RESOLVED` và chuyến `COMPLETED`. Đối chiếu booking riêng ở API-F08. |
| WEB-O09 | [Mẫu] G1 vừa ghi 1 tiến độ cho Ci | Không có chuyến hay log khác | So sánh Tiến độ tour, Tổng quan và phản hồi `dashboard`. | **[Đề xuất]** Chỉ số nhật ký là 1. R6 dự kiến hiển thị 0 vì `recentBookings` rỗng. |
| WEB-O10 | [Mẫu] O, sự cố đã `HANDED_OVER` | ID sự cố | Mở Sự cố tour, quan sát và thử nút xử lý nếu có. | **[Đề xuất]** Không còn thao tác đóng sự cố. R6 dự kiến nút vẫn hiện, PATCH 409 và trạng thái không đổi. |

### 6.5. Quản trị và báo cáo

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| WEB-A01 | A, chưa có O | O, mã nhân sự trống rồi `NV-QA-01` | Tạo tài khoản, chọn Điều hành viên, gửi hai biến thể. | Không có lựa chọn K. Mã trống bị server từ chối 400, mã hợp lệ tạo O. Bảng không có mật khẩu. |
| WEB-A02 | [Mẫu] A, một nhân viên khác, hồ sơ G1 chưa liên kết | Vai trò G, mã thiếu, mã không tồn tại, ID đúng | Gán vai trò, thử lần lượt ba mã, đăng nhập lại bằng tài khoản vừa đổi. | Form chặn mã thiếu, 404 với mã sai. Mã đúng lưu được, menu G thay menu cũ. |
| WEB-A03 | A và O có hai phiên | Dòng A và O | Xem nút của A. Khóa O, ở phiên O tải trang được bảo vệ. Mở khóa và đăng nhập lại O. | Nút tự sửa và tự khóa bị vô hiệu. O bị đẩy về đăng nhập sau 401, đăng nhập lại thành công sau mở khóa. |
| WEB-A04 | [Mẫu] A có bộ R | 3 booking trên 2 chuyến | Mở Báo cáo, so các thẻ với phản hồi `summary` và danh sách booking. | Tổng 3, đã thanh toán 300.000 đ, 2 chuyến, 1 đặt chỗ xác nhận. Không cộng khoản đã hoàn. |

<a id="api"></a>
## 7. Ca kiểm thử API

Các bước bên dưới lược tiền tố `/api`. Khi ghi nhiều biến thể, mã phản hồi liệt kê theo thứ tự dữ liệu. Mỗi phiên phải được xác nhận đúng `role` bằng `GET /session` trước ca phân quyền. Dùng cùng payload hợp lệ khi đổi vai trò để tách lỗi quyền khỏi lỗi dữ liệu.

### 7.1. Khởi tạo, xác thực, phiên và hợp đồng HTTP

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| API-S01 | Ø, chưa có A | Không body | GET `/health`, GET `/setup/status`. | 200 với `{"status":"ok"}`, sau đó 200 với `requiresAdminSetup=true`, `passwordMinLength=8`. |
| API-S02 | Ø, chưa có A | A rồi tài khoản admin khác | POST `/setup/admin`, kiểm tra cookie và GET `/setup/status`. POST lại bằng phiên trống. | Lần đầu 201, `user.role=ADMIN`, có cookie. Trạng thái thiết lập thành false. Lần hai 409, không sinh thêm admin. |
| API-S03 | Ø, đã có A | U, thêm trường `role:"ADMIN"` | POST `/auth/register`, GET `/session` bằng cookie vừa nhận. | 201 rồi 200, vai trò luôn K, có `personId`, ID phiên khớp `user.id`. Không trả mật khẩu hoặc giá trị băm. |
| API-S04 | Ø, đã có K1 | U với username trùng khác hoa thường, email trùng, email `abc`, mật khẩu `Tour123`, `abcdefgh` | POST `/auth/register` từng biến thể với các trường còn lại hợp lệ. | Lần lượt 409, 409, 400, 400, 400. Không cấp phiên mới. |
| API-S05 | Ø, chưa có tên `ab` | U với `username="ab"` | POST `/auth/register`, nếu tạo được thì đọc `/session`. | **[Đề xuất]** 400 theo ngưỡng 3 ký tự trên form. R5 dự kiến 201 với tên 2 ký tự. |
| API-S06 | Ø, O hoạt động | `{"username":"qaops","password":"Tour1234"}` | POST `/auth/login`, kiểm tra Set-Cookie, GET `/session`. | Hai lần 200. `TOUR_SESSION` có Path=/, HttpOnly, SameSite=Strict, Max-Age=28800. `Secure` tùy cấu hình. Phiên trả `role=OPERATOR` và `DEPARTURE_MANAGE`. |
| API-S07 | Ø | O sai mật khẩu, tên không tồn tại, O đã khóa | POST `/auth/login` từng biến thể. | Đều 401 với thông báo đăng nhập chung, không có phiên hợp lệ. |
| API-S08 | K1 đã đăng nhập | Cookie hiện tại, không cookie, cookie hết hạn | POST `/auth/logout`. Gọi lại GET `/session` bằng cookie cũ rồi các biến thể trống/hết hạn. | Logout 200, `ok=true`, xóa cookie. Mỗi lần đọc sau đó 401. Không trả dữ liệu người dùng. |
| API-S09 | K1 có phiên riêng | `{"oldPassword":"Tour1234","newPassword":"Tour5678"}` | POST `/auth/change-password`. Thử đăng nhập bằng mật khẩu cũ và mới trong phiên riêng. | 200 và `ok=true`. Đăng nhập cũ 401, mới 200. |
| API-S10 | K1 có phiên | Sai mật khẩu cũ với mật khẩu mới mạnh, mới trùng cũ, mới thiếu số | POST `/auth/change-password` từng lần. | 403, 400, 400. Mật khẩu ban đầu vẫn đăng nhập được. |
| API-S11 | Ø, gửi từng body riêng | `[]`, JSON thiếu dấu đóng, JSON hợp lệ có trường đệm để tổng đúng 1.048.576 byte và thêm 1 byte | POST `/auth/login`. Hai body lớn dùng thông tin O đúng, đệm ký tự ASCII. | 400, 400, 200, 413. JSON trả `Content-Type` UTF-8 và `Cache-Control: no-store`. Giới hạn tính theo byte. |
| API-S12 | K1 sở hữu B | ID B, đường dẫn không có route | GET `/bookings/{id}/payments`, GET `/khong-ton-tai`, sau đó Ø gọi đường dẫn lạ này. | 405 cho sai phương thức trên booking của mình, 404 cho API không có sau xác thực, 401 khi chưa xác thực. |

### 7.2. Tour, điểm đến và chuyến khởi hành

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| API-T01 | A, mã T chưa có | T | POST `/tours`, lưu ID, GET `/tours?q=QA-HL`. | 201 có ID, `ACTIVE`, giá 1.000.000 đ, `destinationIds` và `itinerary` rỗng. GET 200 đúng một T. |
| API-T02 | O có `DEPARTURE_MANAGE` và phiên hợp lệ | T với mã mới `QA-OP` | GET `/session`, POST `/tours`, dùng A truy vấn `GET /tours?q=QA-OP`. | Phiên O hợp lệ. POST **403** vì cần A. Truy vấn A 200, không có mã mới. |
| API-T03 | Ø, K1 và G1 | T với mã chưa dùng | Mỗi phiên POST `/tours` cùng dữ liệu, dùng A kiểm lại. | Ø nhận 401, K1 và G1 nhận 403. Không thêm tour. |
| API-T04 | O rồi A, mỗi lần có T | C | GET `/tours`, lấy `id` T, POST `/departures`, GET `/departures`. | Cả hai được tạo chuyến. 201 có `tourId` đúng, `SCHEDULED`, `availableSeats=4`, `openForBooking=true`. Không tăng số tour. |
| API-T05 | [Mẫu] Có T và T− | Ø, K1, O, G1, A, từ `xanh` | GET `/tours` từng phiên rồi GET `/tours?q=xanh`. | 200. Chỉ A thấy T− khi không lọc. Các phiên đều tìm được T theo mô tả. |
| API-T06 | A, đã có T | Mã ` qa-hl `, tên toàn khoảng trắng, số ngày 0, giá −1, thiếu `maxCapacity` | POST `/tours` từng biến thể. Dùng mã mới cho các lỗi ngoài trùng mã. | Trùng mã sau chuẩn hóa trả 409. Các lần còn lại 400. Không tạo thêm. |
| API-T07 | A, chưa có X | X, tiếp theo trùng tên và quốc gia khác hoa thường | POST `/destinations` hai lần, GET `/destinations?q=Quảng` với từ khóa đã mã hóa URL. | 201 có `active=true`, lần trùng 409, GET 200 thấy một X. T không tự có liên kết điểm đến. |
| API-T08 | O, K1, G1 | X | GET và POST `/destinations` bằng từng vai trò. | Tất cả 403, không trả danh sách và không tạo X. |
| API-D01 | A/O, T hoạt động | C với hai ngày cùng D+1, `capacity=1`, bỏ `minParticipants` | POST `/departures`, sau đó Ø đọc `/departures`. | 201, mặc định tối thiểu 1, một ghế trống, được nhận đặt. Ø thấy chuyến. |
| API-D02 | A/O, T hoạt động | C với kết thúc trước bắt đầu, sức chứa 0, tối thiểu 0, tối thiểu 5, `tourId` trống | POST `/departures` từng biến thể. | Đều 400, không có chuyến mới. Biến thể đối chứng tối thiểu bằng 4 được 201. |
| API-D03 | O, T hoạt động | `startDate="2027-02-30"` | POST `/departures` với C đã thay ngày. | **[Đề xuất]** 400 chỉ rõ ngày sai, không tạo chuyến. R4 dự kiến 500. |
| API-D04 | [Mẫu] O, T và T− | ID tour không tồn tại, ID T−, hoặc T với `capacity=21` | POST `/departures` riêng từng trường hợp, GET lại dưới quyền A. | **[Đề xuất]** 404 cho ID không có, 409 cho tour ngừng bán, 400 cho vượt mức 20. R5 dự kiến cả ba có thể trả 201. |
| API-D05 | [Mẫu] Các chuyến độc lập của T | C, chuyến hôm nay, chuyến đầy, chuyến `READY`, chuyến `PLANNING` ngày mai còn ghế. G1 chỉ có phân công tại C | GET `/departures` bằng Ø, K1, G1, A, O. | Mỗi lần 200. Ø/K1 chỉ thấy C và chuyến `PLANNING` mở. G1 chỉ thấy C. A/O có cả năm, ba chuyến đóng có `openForBooking=false`. |
| API-D06 | K1, G1, Ø | C | POST `/departures` từng phiên. | 403, 403, 401. Không phát sinh chuyến. |

### 7.3. Đặt chỗ, thanh toán và hoàn tiền

Dùng `POST /bookings/{id}/payments` với `{"amount":300000,"method":"CARD"}` làm mẫu thanh toán. Khi ghi `deposit` hoặc `cancel`, thay phần cuối đường dẫn tương ứng. Đọc lại `GET /bookings` của chủ sở hữu và `GET /departures` của O để kiểm tra ghế kể cả khi đã hết chỗ.

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| API-B01 | K1, C trống | P, Q và `customerId` của K2 trong body | POST `/bookings`, đọc lại bằng K1 rồi K2. | 201, `customerId` lấy từ K1, `PENDING`, 2 người, tổng 2.000.000 đ, cọc 600.000 đ, hạn khoảng 30 phút, còn 2 ghế. K2 không thấy booking. |
| API-B02 | K1, C mở | `passengers` lần lượt là `[]`, `[null]`, P có ngày sinh mai, P có `type="OTHER"`, thiếu trường mảng | POST `/bookings` từng lần. | Tất cả 400, không phát sinh booking hay giữ ghế. |
| API-B03 | K1, C với đúng 1 ghế trống | P | POST `/bookings`, kiểm tra ghế rồi POST cùng chuyến thêm lần nữa. | 201 rồi 409. Ghế còn 0, chuyến biến mất khỏi danh sách mở, không vượt sức chứa. |
| API-B04 | K1, C còn 1 ghế | P và Q trong cùng yêu cầu | POST `/bookings`, kiểm tra số ghế và danh sách booking. | **[Đề xuất]** 409 nêu chỉ còn 1 ghế. R4 dự kiến 500. Cả nhóm không được ghi, vẫn 1 ghế. |
| API-B05 | K1 | ID chuyến không có, chuyến hôm nay, chuyến tương lai `READY` | POST `/bookings` cho P lần lượt. | 404 khi không tìm thấy, 409 với hai chuyến không nhận đặt, không ghi booking. |
| API-B06 | A, O, G1, K1 có B | Body B | A/O/G1 lần lượt GET và POST `/bookings`. | GET của A 200 thấy B, O/G1 403. Tất cả POST 403. |
| API-B07 | K2 biết ID B của K1 | Cọc 300.000 đ, `cancel` dùng `{}` | K2 POST `deposit`, `payments`, `cancel` cho B. Sau đó K1 kiểm tra B. | Cả ba 403. B vẫn `PENDING`, `amountPaid=0`, vẫn giữ 1 ghế. |
| API-B08 | K1, B còn hạn | 100.000 đ `BANK_TRANSFER`, 200.000 đ `CARD`, 700.000 đ `E_WALLET` | POST `deposit` rồi `payments` hai lần theo thứ tự. | Đều 200. Lần 1 `PENDING` đã trả 100.000 đ. Lần 2 `CONFIRMED` còn 700.000 đ. Lần 3 vẫn xác nhận, `amountDue=0`, giữ đúng 1 ghế. |
| API-B09 | K1 có B chưa thu | 0, −1, 300.001 đ, phương thức `CASH` với 1 đ | POST `payments` từng biến thể rồi GET lại. | Lần lượt 400, 400, 409, 400. `amountPaid=0`. Không tự gộp tiền vượt cọc vào phần còn lại. |
| API-B10 | K1 có B+ | 1 đ cọc thêm, 700.001 đ trả tiếp | POST `deposit` rồi `payments`. | Đều 409. `amountPaid=300000`, `amountDue=700000`. |
| API-B11 | K1 có B+, hoàn toàn bộ | `{"reason":"Thay đổi lịch"}` | POST `cancel`, đọc lại số tiền và ghế, thử hủy lần hai rồi thanh toán tiếp. | 200 với `booking.status=CANCELLED`, `refundedAmount=300000`, thực thu 0, ghế tăng 1. Hai lần sau 409. **[Đề xuất]** Dư nợ 0 như service, R3 dự kiến `amountDue=1000000`. |
| API-B12 | K1 có B chưa trả | `{}` | POST `cancel`, GET kiểm tra ghế. | 200, `refundedAmount=0`, trạng thái hủy, trả lại 1 ghế. |
| API-B13 | [Mẫu] K1 có B vừa quá `seatHoldExpiresAt`, vẫn `PENDING`, chưa có thao tác dọn | 300.000 đ `CARD` | Đọc ghế bằng O, POST `payments` cho B, đọc lại B và báo cáo A. | **[Đề xuất]** 409, ghế không bị giữ, không thu tiền. R3 dự kiến có thể trả 409 nhưng B đã `CANCELLED` và thực thu tăng 300.000 đ. |
| API-B14 | Hai phiên K1/K2, C còn đúng 1 ghế | Mỗi người gửi một hành khách | Gửi đồng thời hai POST `/bookings` tới cùng máy chủ. Đọc cả hai danh sách. | Một 201, một 409, chỉ một booking mới, còn 0 ghế. Kiểm chứng khóa ghi tại [W 154–162](../src/TourSystem/Presentation/WebAppServer.java#L154-L162). |

### 7.4. Nguồn lực, kế hoạch và phân công

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| API-O01 | [Mẫu] A/O, G1 và V đã tồn tại | G1, V, thêm 1 đối tác và 1 dịch vụ | GET `/operation/resources` bằng A/O rồi bằng K1/G2. | A/O 200 có `guides`, `vehicles`, `partners`, `services`. Kiểm tra V có 16 ghế. K1/G2 403. |
| API-O02 | O, C có B+ và một B chưa cọc | `{"departureId":"<C.id>"}` | POST `/operation/plans`, GET cùng đường dẫn, POST lại. | 201 cho L `DRAFT`, `totalTravelers=1`, hai yêu cầu bắt buộc G và xe, mỗi loại 1, giá 0. GET 200 thấy L. Lần tạo trùng 409. |
| API-O03 | [Mẫu] O, chuyến lớn có đủ sức chứa, chưa có kế hoạch | Lần lượt 15, 16, 40, 41 hành khách `CONFIRMED` trên 4 chuyến | POST `/operation/plans` từng chuyến, so `requirements` theo `type`. | 201 từng lần. Số lượng `GUIDE/VEHICLE` lần lượt 1/1, 2/1, 3/1, 3/2. |
| API-O04 | A/O, có L hợp lệ ở `DRAFT` | ID L | POST `/operation/plans/{id}/finalize` với `{}`, lặp lại. | 200 có `status=FINAL`, lần hai 409. GET danh sách vẫn chỉ một L của C. |
| API-O05 | O, C chỉ có B | ID C | Tạo L, thử chốt. K1 trả đủ cọc, O đọc lại L rồi thử tạo lại. | Tạo 201 với 0 khách, danh sách yêu cầu rỗng. Chốt 409. Số khách trong L chưa tự cập nhật, tạo lại 409. |
| API-O06 | [Mẫu] O, C, G1 và V rảnh | `{"departureId":"<C.id>","guideId":"<G1.personId>","requiredSpecialty":"Biển"}` và `{"departureId":"<C.id>","vehicleId":"<V.id>"}` | POST `/operation/guide-assignments` rồi `/operation/vehicle-assignments`. Kiểm tra lịch G1. | Hai lần 201, mỗi bản có `resourceId` đúng, `departureId` của C, `status=ACTIVE`. G1 thấy C. |
| API-O07 | [Mẫu] O, C chưa phân công | G1 thiếu chuyên môn “Núi”, xe không `ACTIVE`, ID xe không có | Dùng hai route phân công ở API-O06 với dữ liệu tương ứng. | 409, 409, 404. Không có phân công mới. |
| API-O08 | [Mẫu] O, G1 và V đã gán C tới D+11 | Chuyến thứ hai từ D+11, chuyến thứ ba từ D+12 | Thử gán cả G1 và V cho chuyến thứ hai, sau đó cho chuyến thứ ba. | **[Đề xuất]** Trùng ngày cuối trả 409, R4 dự kiến 500. Bắt đầu ngày kế tiếp được 201 cho từng loại. Biên tính cả hai đầu tại [GuideAssignment 36–38](../src/TourSystem/Domain/ModuleB/GuideAssignment.java#L36-L38), [VehicleAssignment 31–33](../src/TourSystem/Domain/ModuleB/VehicleAssignment.java#L31-L33). |
| API-O09 | K1 hoặc G2, C và L tồn tại | ID hợp lệ của L, C, G1, V | GET/POST `/operation/plans`, POST chốt L và POST hai route phân công. | 403 cho từng yêu cầu. Không đổi L hoặc phân công. |

### 7.5. Thay đổi trạng thái chuyến

Thao tác trong bảng là `POST /departures/{id}/workflow`. Body mặc định `{"action":"ready"}`, thay giá trị `action` và bổ sung trường nếu có. Sau mỗi lần, A/O đọc lại chuyến, K1 đọc lại booking khi có.

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| API-F01 | O, C chưa có khách và kế hoạch | `ready` | Gửi yêu cầu, kiểm tra `message` rồi GET chuyến. | 409 nêu chưa đạt số khách tối thiểu và thiếu kế hoạch. Vẫn `SCHEDULED`. |
| API-F02 | [Mẫu] O, tạo Cđủ qua luồng web/API từ đầu với người và xe có sẵn | `ready` | Xác nhận C vẫn `SCHEDULED` sau chốt và phân công, gửi yêu cầu. | **[Đề xuất]** Quy trình hợp lệ phải có đường tới `READY`. R1 dự kiến 500 do bỏ qua `PLANNING`, không có thay đổi trạng thái. |
| API-F03 | [Mẫu] O, Ck đủ điều kiện | `ready`, `start` trước D+10 | Gửi lần lượt hai hành động, đọc lại. | 200 và `READY`, sau đó 409 vì chưa tới ngày. Vẫn `READY`. |
| API-F04 | [Mẫu] O, Cr bắt đầu hôm nay | `start` hai lần | Gửi lần lượt, G1 kiểm tra lịch. | 200 và `IN_PROGRESS`, sau đó 409. G1 thấy chuyến đang đi. |
| API-F05 | [Mẫu] O, Ci còn sự cố `CRITICAL` mở | `complete` | Gửi lệnh hoàn tất trước khi xử lý sự cố. | 409, vẫn `IN_PROGRESS`, G1 còn được phân công. |
| API-F06 | [Mẫu] O, Cđủ | `{"action":"cancel","reason":"Bão"}` | Hủy chuyến, kiểm tra lịch G1, B+ và báo cáo. | 200, chuyến `CANCELLED`, không còn trên lịch G1. **[Đề xuất]** B+ bị hủy và hoàn đủ 300.000 đ theo listener nghiệp vụ. R2 dự kiến B+ vẫn xác nhận và chưa hoàn. |
| API-F07 | [Mẫu] O, Cđủ | `postpone`, `startDate=D+20`, `endDate=D+21`, `reason="Đổi lịch"` | Hoãn, kiểm tra lịch G1 và B+, sau đó gửi `reschedule`. | Hoãn 200, ngày mới và `SCHEDULED`, bỏ phân công. Gọi lại `reschedule` nhận 409. **[Đề xuất]** Theo listener, B+ hủy và hoàn đủ. R2 dự kiến chưa đồng bộ. |
| API-F08 | [Mẫu] O, Ci không còn sự cố nghiêm trọng chưa xử lý | `complete` | Hoàn tất rồi xem lịch G1, B+ và số booking xác nhận trong báo cáo. | 200, `COMPLETED`, G1 được giải phóng. **[Đề xuất]** B+ chuyển `COMPLETED`, số xác nhận giảm 1. R2 dự kiến B+ vẫn `CONFIRMED`. |
| API-F09 | [Mẫu] O, chuyến đang `POSTPONED` | `reschedule` | Gửi lệnh rồi đọc lại trạng thái. | 200, `SCHEDULED`, giữ ngày đang lưu. |
| API-F10 | O, C | `planning`, `start`, `postpone` thiếu lý do, `postpone` có lý do nhưng ngày mới D−1 đến D | Thử từng yêu cầu độc lập, lần thiếu lý do dùng ngày mới hợp lệ. | 400 vì không có action `planning`, 409 vì chưa `READY`, 400, 400. Không đổi ngày và trạng thái. |
| API-F11 | G1 và K1 | C, `cancel` | Mỗi người gửi lệnh hủy chuyến. | 403, chuyến không bị hủy. Phân biệt với quyền K hủy booking của mình. |
| API-F12 | [Mẫu] O, Ck thiếu xe, hoặc L ghi 1 khách nhưng nay có 2 khách xác nhận, hoặc thiếu đặt phòng bắt buộc | `ready` | Thử từng điều kiện thiếu riêng. | 409, thông báo tương ứng về sức chứa xe, số khách đã thay đổi hoặc thiếu dịch vụ. Không sang `READY`. |

### 7.6. Tiến độ và sự cố

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| API-G01 | [Mẫu] G1 có Ci | `{"departureId":"<Ci.id>","note":"Đã tới bến","guideId":"<G2.personId>"}` | POST `/progress`, GET `/progress` bằng G1 và G2. | 201, người ghi là G1 theo phiên, `status=IN_PROGRESS`. GET 200, chỉ G1 thấy dòng này. |
| API-G02 | [Mẫu] G2 không có phân công tại Ci, G1 có phân công tại Cr | `note="Có mặt"`, `description="Trễ xe"`, `severity="HIGH"` | POST `/progress` và `/incidents` với đúng trường cho từng route, lần lượt G2 tại Ci, G1 tại Cr. | Cả hai route trả 409 do thiếu phân công hoặc chưa khởi hành. Không ghi tiến độ hay sự cố. |
| API-G03 | [Mẫu] G1 có Ci | `{"departureId":"<Ci.id>","severity":"CRITICAL","description":"Xe gặp sự cố"}` | POST `/incidents`, GET bằng G1, G2, O, A và K1. | 201 có ID, `OPEN`, `guideId` là G1. G1, O, A thấy sự cố. G2 nhận 200 không có dòng đó. K1 nhận 403. |
| API-G04 | [Mẫu] Ci có sự cố `CRITICAL` đang `OPEN` | `{"status":"IN_PROGRESS"}`, sau đó `RESOLVED` hoặc `HANDED_OVER` | O PATCH `/incidents/{id}` theo thứ tự, GET kiểm tra, thử PATCH lại rồi hoàn tất chuyến. | Hai lần đầu 200 và `ok=true`, GET đúng trạng thái. Đổi tiếp sau trạng thái cuối bị 409. Hai cách kết thúc đều cho hoàn tất chuyến khi không còn sự cố chặn khác. |
| API-G05 | [Mẫu] G1 có Ci, O có quyền xử lý | Mức `URGENT`, ghi chú toàn khoảng trắng, trạng thái `UNKNOWN` | G1 POST `/incidents`, POST `/progress`. O PATCH một sự cố tồn tại. | Từng lần 400. Không thêm bản ghi hoặc đổi trạng thái. |
| API-G06 | [Mẫu] G1, O, A, K1, có Ci và sự cố | Payload hợp lệ ở API-G01, G03, G04 | G1 PATCH sự cố. O/A/K1 GET và POST `/progress`, POST `/incidents`. | Tất cả 403. Quyền quản lý không thay thế quyền ghi của G. |
| API-G07 | [Mẫu] G1 ghi log duy nhất tại Ci | Một ghi chú hợp lệ | G1 đọc log, O hoàn tất chuyến, G1 GET `/progress` lần nữa. | Theo R6, cả hai GET 200 nhưng log có thể không còn trong danh sách do phân công đã hủy. Kiểm tra yêu cầu lưu lịch sử riêng trước khi kết luận lỗi. |

### 7.7. Tài khoản và báo cáo

| ID | Tiền điều kiện | Dữ liệu | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|---|
| API-A01 | A, đã có K1 | `q=QAKH1` | GET `/admin/roles` rồi `/admin/accounts?q=QAKH1`. | 200. Danh sách vai trò có ID A/O/G, không có K. Tìm không phân biệt hoa thường, thấy K1 và không có thông tin mật khẩu. |
| API-A02 | A, chưa có O | `{"username":"qaops","password":"Tour1234","email":"qaops@example.test","roleId":"<O.roleId>","personId":"NV-QA-01"}` | POST `/admin/accounts`, gửi lại cùng dữ liệu. | 201 với `role=OPERATOR`, đúng mã liên kết, lần sau 409. |
| API-A03 | A, thông tin nhân viên mới | Vai trò O thiếu mã, G thiếu mã, G có ID hồ sơ sai, roleId không có, roleId K lấy từ danh sách tài khoản | POST `/admin/accounts` từng biến thể. | 400, 400, 404, 400, 400. Không tạo tài khoản nào. |
| API-A04 | [Mẫu] A, O đang có phiên, hồ sơ G1 chưa liên kết | `{"roleId":"<vai trò G>","personId":"<ID hồ sơ G1>"}` | PATCH `/admin/accounts/{id}/role` cho O. Dùng cookie cũ của O GET `/session` rồi GET `/operation/resources`. | PATCH 200, giữ nguyên email, liên kết G1. Phiên trả `GUIDE`, truy cập tài nguyên điều hành bị 403. |
| API-A05 | A đang đăng nhập | ID chính A, roleId O và mã hợp lệ | PATCH `/admin/accounts/{id}/role`, POST `/admin/accounts/{id}/lock` cho chính mình. | Mỗi lần 409, A vẫn hoạt động và giữ vai trò. |
| API-A06 | A, O đang có phiên | ID O | POST `/admin/accounts/{id}/lock` hai lần. Dùng phiên O GET `/session`. A POST `/admin/accounts/{id}/unlock` hai lần. Thử phiên cũ rồi đăng nhập mới. | Khóa 200 `LOCKED`, lặp 409. GET khi khóa 401 thu hồi phiên. Mở 200 `ACTIVE`, lặp 409. Phiên đã thu hồi vẫn 401, đăng nhập mới 200. |
| API-A07 | O, G1, K1 | ID nhân viên khác, payload hợp lệ của API-A02 và A04 | Mỗi vai trò GET tài khoản, GET vai trò, POST tạo, PATCH gán vai trò, POST khóa và mở. | Tất cả 403, không tiết lộ danh sách và không thay đổi tài khoản. |
| API-A08 | [Mẫu] A, bộ R | Hai khoản thu 300.000 đ và một lần hoàn 300.000 đ | GET `/reports/summary` bằng A rồi O, G1, K1, Ø. | A nhận 200 với `bookingCount=3`, `paidAmount=300000`, `departureCount=2`, `confirmedBookingCount=1`. Ba vai trò khác 403, Ø 401. |
| API-A09 | [Mẫu] Có bộ R, G1 chỉ được gán chuyến chứa B+, các booking khác thuộc chuyến thứ hai | A, O, G1, K1, K2 | GET `/dashboard` từng phiên. So ID và các tổng với dữ liệu mẫu. | A/O đếm 3, G1 đếm 1, mỗi K chỉ đếm booking của mình. O/G1 có `recentBookings=[]`. A và mỗi K có tối đa 6 dòng đúng phạm vi, tối đa 4 chuyến sắp tới. |

<a id="results"></a>
## 8. Ghi kết quả khi được phép thực thi

**Trạng thái hiện tại của toàn bộ ca web và API là Chưa chạy.** Chỉ đánh dấu sau khi quan sát thực tế. Ưu tiên kiểm chứng quyền tạo tour, đường đi từ `SCHEDULED` đến `READY`, đồng bộ booking và cọc sau hết hạn. Ghi riêng lần thử bằng dữ liệu dựng sẵn, từng biến thể của ca và từng vai trò. Không suy diễn kết quả HTTP từ việc một bài test service chạy thành công.

| ID và biến thể | Ngày, bản mã, trình duyệt hoặc HTTP client | Vai trò và bộ dữ liệu | Quan sát UI, HTTP, trạng thái trước/sau | Kết luận và bằng chứng đã ẩn thông tin nhạy cảm |
|---|---|---|---|---|
| … | … | … | … | Chưa chạy / Đạt / Không đạt / Bị chặn |

<a id="isolation"></a>
## 9. Đọc tĩnh hai script và phương án chạy cách ly

**Chỉ là hướng dẫn cho lần kiểm thử sau.** Chưa chạy các lệnh dưới đây, chưa tạo môi trường thử, chưa cài đặt hay xác minh phiên bản công cụ. Việc kiểm tra script ở mục này diễn ra sau khi soạn xong bộ ca. Không dùng lệnh khởi động từ bản gốc.

### 9.1. Phụ thuộc và tác dụng phụ

| Thành phần | Kết luận từ mã | Ảnh hưởng khi chạy |
|---|---|---|
| Phụ thuộc chung | [run-web.ps1 13–36](../run-web.ps1#L13-L36) và [run-tests.ps1 10–32](../run-tests.ps1#L10-L32) tìm `javac`, `java` trên PATH, dùng UTF-8, module `jdk.httpserver` và classpath Windows ngăn bằng dấu chấm phẩy. Có tệp `lib/gson-2.10.1.jar` trong repo, chỉ xác minh sự hiện diện. | Đề xuất PowerShell 7 trên Windows và một JDK đầy đủ như JDK 17 hoặc 21, cùng phiên bản cho hai công cụ. Mã dùng `record` và `Stream.toList()` ([W 1094–1105](../src/TourSystem/Presentation/WebAppServer.java#L1094-L1105), [W 610–615](../src/TourSystem/Presentation/WebAppServer.java#L610-L615)). Hai script không tải gói, không dùng Maven, npm, JUnit runner, `TourSystem.jar` hay `build-jar.ps1`. |
| [run-web.ps1 1–40](../run-web.ps1#L1-L40) | Mặc định `127.0.0.1:8080`. Chuyển vào `$PSScriptRoot`, tạo hoặc dùng lại `bin`, biên dịch toàn bộ `src` rồi chạy `App --web` ở tiền cảnh. `finally` trả lại vị trí ban đầu. Có kiểm tra lỗi biên dịch, không kiểm tra riêng mã thoát JVM sau lúc chạy web. | Có thể ghi đè lớp đã biên dịch, để lại `bin` và mở cổng lắng nghe. Đổi vị trí gọi hoặc `-WebPort` không cách ly tệp. `-SecureCookies` chỉ thêm cờ cookie, không bật HTTPS. Với HTTP loopback trong ví dụ, bỏ cờ này. |
| [App 5–9](../src/App.java#L5-L9), [W 91–112](../src/TourSystem/Presentation/WebAppServer.java#L91-L112), [S 96–158](../src/TourSystem/Presentation/ServiceContainer.java#L96-L158), [S 243–257](../src/TourSystem/Presentation/ServiceContainer.java#L243-L257) | `ServiceContainer` khởi tạo **trước** `HttpServer.create`. Đọc `appsettings.json`, mở các kho JSON rồi bổ sung vai trò/quyền còn thiếu. Thư mục web mặc định là `web`. | Ngay cả khi cổng bận, có thể đã ghi `roles.json` và `permissions.json`. `appsettings.json` gốc đang 0 byte, mã có nhánh dùng mặc định `./data` và `./outbox` ([AppConfig 26–52](../src/TourSystem/Data/AppConfig.java#L26-L52)). Ví dụ bên dưới tạo cấu hình mới với hai đường dẫn tuyệt đối riêng. |
| [JsonFileRepository 44–85](../src/TourSystem/Data/JsonFileRepository.java#L44-L85), [AuthService 82–107](../src/TourSystem/Business/ModuleC/AuthService.java#L82-L107), [FileNotificationSender 29–65](../src/TourSystem/Business/ModuleC/FileNotificationSender.java#L29-L65) | Kho đọc từng danh sách khi khởi tạo. Khi thay đổi, ghi toàn bộ danh sách ra tệp `.tmp` rồi thay tệp đích. Đăng nhập cập nhật thời điểm và ghi log, đăng nhập sai cũng có thể ghi log. | Ngoài tài khoản và nhật ký, còn có các tệp khách, tour, chuyến, đặt chỗ, giao dịch, phân công... Dịch vụ gửi thông báo chỉ tạo tệp khi gọi `Send`, có thể chứa mã thử. Không thấy route reset kích hoạt nó. Tiền dùng cổng giả ([S 210–216](../src/TourSystem/Presentation/ServiceContainer.java#L210-L216)). Chỉ dùng một server cho mỗi kho. |
| [run-tests.ps1 3–39](../run-tests.ps1#L3-L39) | Tạo `tour-system-tests-<GUID>` ở thư mục tạm, đổi mã hóa output, biên dịch `src` và toàn bộ Java trong `tests`, gọi lần lượt 10 lớp `main` với `-ea`. Dừng nếu biên dịch hoặc một lớp trả mã khác 0. Không tự chuyển thư mục hiện hành. | Có thao tác xóa đệ quy thư mục build tạm riêng trong `finally` rồi phục hồi mã hóa. Khi bị ngắt hoặc dọn lỗi có thể còn tệp tạm. Không dùng `bin` web. Nên gọi ngay tại bản sao để cô lập cả đường dẫn tương đối. |
| [BookingServiceTest 68–79](BookingServiceTest.java#L68-L79), [ModuleCTests 594–625](ModuleCTests.java#L594-L625), [ModuleCTests 479–501](ModuleCTests.java#L479-L501), [TuanModuleTests 30–53](TuanModuleTests.java#L30-L53) | Test dùng các kho trong bộ nhớ, lớp giả và cấu hình tạo mới. MC-23 thực sự tạo thư mục tạm `module-c-outbox-*`, ghi/đọc thông báo UTF-8 rồi xóa các tệp và thư mục đó. | Không tìm thấy lời gọi khởi động web, HTTP hay tải kho JSON ứng dụng trong 10 lớp test. Dù cả 10 thành công, các ca web/API ở mục 6–7 vẫn phải chạy riêng. |

### 9.2. Cửa sổ PowerShell 7 thứ nhất · tạo bản sao tối thiểu

Dùng phiên PowerShell mới, tài khoản thường, thư mục cục bộ ngoài OneDrive và ngoài repo. Chọn cổng loopback 18081 chưa có tiến trình dùng. Đoạn này chỉ sao chép mã Java, ba tài nguyên web, hai script và JAR Gson. Nó không lấy `data`, `outbox`, cấu hình, `bin`, `target`, `.git` hay JAR ứng dụng từ bản gốc. Chỉ chạy ở giai đoạn được phép kiểm thử thực tế.

```powershell
$ErrorActionPreference = 'Stop'
$source = 'C:\Users\admin\OneDrive\Documents\Tourism Management and Tour Operations'
$lab = Join-Path $env:LOCALAPPDATA ('Temp\tourqa-' + [guid]::NewGuid().ToString('N'))
Get-Command java, javac -CommandType Application
java -version
javac -version
if (Get-NetTCPConnection -LocalPort 18081 -State Listen -ErrorAction SilentlyContinue) {
    throw 'Cổng 18081 đang được dùng. Dừng tại đây.'
}
New-Item -ItemType Directory -Path $lab | Out-Null
foreach ($name in 'lib','web','data','outbox','temp') {
    New-Item -ItemType Directory -Path (Join-Path $lab $name) | Out-Null
}
foreach ($folder in 'src','tests') {
    Get-ChildItem -LiteralPath (Join-Path $source $folder) -Recurse -File -Filter '*.java' |
        ForEach-Object {
            $relative = [IO.Path]::GetRelativePath($source, $_.FullName)
            $copy = Join-Path $lab $relative
            [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($copy)) | Out-Null
            Copy-Item -LiteralPath $_.FullName -Destination $copy
        }
}
foreach ($name in 'run-web.ps1','run-tests.ps1','lib\gson-2.10.1.jar',
                   'web\index.html','web\app.js','web\styles.css') {
    Copy-Item -LiteralPath (Join-Path $source $name) -Destination (Join-Path $lab $name)
}
$qaData = Join-Path $lab 'data'
@{
    dataDirectory = $qaData
    outboxPath = Join-Path $lab 'outbox'
    depositRate = 0.30
    seatHoldMinutes = 30
    passwordMinLength = 8
    refundTiers = @()
} | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $lab 'appsettings.json') -Encoding utf8NoBOM
$env:TEMP = Join-Path $lab 'temp'
$env:TMP = $env:TEMP
Set-Location -LiteralPath $lab
Write-Output $lab
Get-Content -LiteralPath (Join-Path $lab 'appsettings.json')
if (Get-ChildItem -LiteralPath $qaData -Force) { throw 'Kho thử phải bắt đầu rỗng.' }
```

Giữ lại đường dẫn `$lab` được in ra để đối chiếu ở cửa sổ thứ hai. Hai biến TEMP/TMP chỉ thay đổi trong tiến trình PowerShell thử và tiến trình con. Không đổi cấu hình toàn máy. Nếu thiếu phụ thuộc, dừng và ghi “Bị chặn”. Không tự động cài đặt hoặc thay đổi chính sách chạy script.

### 9.3. Dữ liệu thử và khởi động

**Lượt kho trống** dành cho thiết lập, vai trò, tour, khởi hành, đặt chỗ và tình huống thiếu nguồn lực. Bỏ qua đoạn tạo hồ sơ bên dưới. **Lượt có nguồn lực** dùng một `$lab` mới theo 9.2. Trước lần khởi động đầu tiên của lượt này, có thể tạo hai tệp giả theo đúng tên trường lưu trữ. Căn cứ tại [BaseEntity 6–17](../src/TourSystem/Domain/Common/BaseEntity.java#L6-L17), [Person 5–18](../src/TourSystem/Domain/Common/Person.java#L5-L18), [TourGuide 10–24](../src/TourSystem/Domain/ModuleB/TourGuide.java#L10-L24), [Vehicle 7–19](../src/TourSystem/Domain/ModuleB/Vehicle.java#L7-L19), [S 131–140](../src/TourSystem/Presentation/ServiceContainer.java#L131-L140). Tên trường JSON lưu trữ phân biệt hoa thường và khác tên trường HTTP.

```powershell
if ($qaData -ne (Join-Path $lab 'data') -or (Split-Path $lab -Leaf) -notmatch '^tourqa-[0-9a-f]{32}$') {
    throw 'Sai thư mục dữ liệu thử.'
}
if (Get-ChildItem -LiteralPath $qaData -Force) { throw 'Chỉ tạo mẫu trong kho mới rỗng.' }
$stamp = Get-Date -Format 'yyyy-MM-ddTHH:mm:ss'
$guides = foreach ($i in 1,2) {
    @{
        Id = "QA-G$i"
        CreatedAt = $stamp
        UpDatedAt = $stamp
        FullName = "HDV Mẫu $i"
        Phone = "090000001$i"
        Email = "hdv$i@example.test"
        DateOfBirth = '1990-01-01T00:00:00'
        LicenseNo = "QA-LIC-$i"
        Languages = @('vi')
        Specialties = @('Biển')
        Status = 'ACTIVE'
    }
}
$vehicle = @{
    Id = 'QA-V1'
    CreatedAt = $stamp
    UpDatedAt = $stamp
    PlateNo = 'QA-TEST-01'
    Type = 'MINIBUS'
    PassengerSeats = 16
    Status = 'ACTIVE'
}
ConvertTo-Json -InputObject @($guides) -Depth 5 |
    Set-Content -LiteralPath (Join-Path $qaData 'guides.json') -Encoding utf8NoBOM
ConvertTo-Json -InputObject @($vehicle) -Depth 5 |
    Set-Content -LiteralPath (Join-Path $qaData 'vehicles.json') -Encoding utf8NoBOM
```

Chạy từng khối riêng ở cửa sổ thứ nhất, sau khi kiểm tra đường dẫn `$lab` và cấu hình vừa in. Lệnh đầu là kiểm thử Java. Ghi lại kết quả từng lớp, kể cả lớp chưa được chạy nếu script dừng sớm.

```powershell
if ((Get-Location).Path -ne $lab) { throw 'Không ở bản sao thử.' }
& (Join-Path $lab 'run-tests.ps1')
```

Lệnh sau khởi động web của bản sao. Giữ cửa sổ mở và kiểm tra thông báo khởi động, không dùng server khác đang chạy trên máy.

```powershell
if ((Get-Location).Path -ne $lab) { throw 'Không ở bản sao thử.' }
& (Join-Path $lab 'run-web.ps1') -WebHost '127.0.0.1' -WebPort 18081
```

### 9.4. Cửa sổ PowerShell 7 thứ hai · kiểm tra API và phân quyền

Dùng một lượt mới chưa thiết lập admin. Nếu muốn thử thiết lập qua giao diện, dành lượt riêng cho `WEB-S01` vì chỉ tạo được admin đầu tiên một lần. Nhập **đường dẫn đầy đủ của bản sao** vừa in, không kèm dấu nháy. Kiểm tra tiến trình đang lắng nghe và classpath trước khi gửi dữ liệu. Nếu không xác nhận được đó là JVM của bản sao thì dừng.

```powershell
$ErrorActionPreference = 'Stop'
$lab = (Resolve-Path -LiteralPath (Read-Host 'Dán đường dẫn tourqa đã in')).Path
if ((Split-Path $lab -Leaf) -notmatch '^tourqa-[0-9a-f]{32}$') { throw 'Sai bản sao.' }
$base = 'http://127.0.0.1:18081/api'
$adminSession = [Microsoft.PowerShell.Commands.WebRequestSession]::new()
$opsSession = [Microsoft.PowerShell.Commands.WebRequestSession]::new()
$guest = [Microsoft.PowerShell.Commands.WebRequestSession]::new()
function Invoke-TourQaRequest($Session, $Method, $Route, $Expected, $Payload = $null) {
    $listeners = @(Get-NetTCPConnection -LocalAddress '127.0.0.1' -LocalPort 18081 -State Listen)
    if ($listeners.Count -ne 1) { throw 'Không xác định được server thử.' }
    $javaProcess = Get-CimInstance Win32_Process -Filter "ProcessId = $($listeners[0].OwningProcess)"
    if ($javaProcess.Name -ne 'java.exe' -or !$javaProcess.CommandLine -or
        !$javaProcess.CommandLine.Contains((Join-Path $lab 'bin')) -or
        !$javaProcess.CommandLine.Contains('App --web')) { throw 'Sai tiến trình, dừng gửi HTTP.' }
    $request = @{
        Uri = $base + $Route
        Method = $Method
        WebSession = $Session
        MaximumRedirection = 0
        NoProxy = $true
        SkipHttpErrorCheck = $true
        TimeoutSec = 15
    }
    if ($null -ne $Payload) {
        $request.ContentType = 'application/json; charset=utf-8'
        $request.Body = [Text.Encoding]::UTF8.GetBytes((ConvertTo-Json -InputObject $Payload -Depth 8))
    }
    $reply = Invoke-WebRequest @request
    Write-Host "$Method $Route → $($reply.StatusCode)"
    if ([int]$reply.StatusCode -ne $Expected) { throw "Mã HTTP khác kỳ vọng $Expected. Dừng kiểm tra." }
    $reply.Content | ConvertFrom-Json
}
$health = Invoke-TourQaRequest $guest GET '/health' 200
$setup = Invoke-TourQaRequest $guest GET '/setup/status' 200
if ($health.status -ne 'ok' -or $setup.requiresAdminSetup -ne $true) { throw 'Sai trạng thái ban đầu.' }

$admin = @{ username='qaadmin'; email='qaadmin@example.test'; password='Tour1234' }
$created = Invoke-TourQaRequest $adminSession POST '/setup/admin' 201 $admin
if ($created.user.role -ne 'ADMIN') { throw 'Sai vai trò A.' }
$roles = Invoke-TourQaRequest $adminSession GET '/admin/roles' 200
$opRole = $roles | Where-Object { $_.name -eq 'OPERATOR' }
if (!$opRole.id) { throw 'Thiếu vai trò O.' }
$ops = @{
    username='qaops'
    email='qaops@example.test'
    password='Tour1234'
    personId='NV-QA-01'
    roleId=$opRole.id
}
$employee = Invoke-TourQaRequest $adminSession POST '/admin/accounts' 201 $ops
$login = @{ username=$ops.username; password=$ops.password }
$loggedIn = Invoke-TourQaRequest $opsSession POST '/auth/login' 200 $login
$me = Invoke-TourQaRequest $opsSession GET '/session' 200
if ($me.role -ne 'OPERATOR' -or $me.id -ne $employee.id) { throw 'Sai phiên O.' }

$tour = @{
    code='QA-HL'
    name='Hạ Long'
    description='Vịnh xanh'
    durationDays=2
    basePrice=1000000
    maxCapacity=20
}
$denied = Invoke-TourQaRequest $opsSession POST '/tours' 403 $tour
if (!$denied.message) { throw 'Thiếu thông báo từ chối.' }
$before = @(Invoke-TourQaRequest $adminSession GET '/tours?q=QA-HL' 200)
if ($before.Count -ne 0) { throw 'Có tour trước khi admin tạo.' }
$t = Invoke-TourQaRequest $adminSession POST '/tours' 201 $tour
if (!$t.id -or $t.status -ne 'ACTIVE') { throw 'Tour chưa hoạt động.' }
$day = (Get-Date).Date
$departure = @{
    tourId=$t.id
    startDate=$day.AddDays(10).ToString('yyyy-MM-dd')
    endDate=$day.AddDays(11).ToString('yyyy-MM-dd')
    capacity=4
    minParticipants=1
}
$c = Invoke-TourQaRequest $opsSession POST '/departures' 201 $departure
if ($c.tourId -ne $t.id -or $c.availableSeats -ne 4 -or $c.status -ne 'SCHEDULED') {
    throw 'Sai tour liên kết, số ghế hoặc trạng thái chuyến.'
}
$after = @(Invoke-TourQaRequest $adminSession GET '/tours?q=QA-HL' 200)
if ($after.Count -ne 1 -or $after[0].id -ne $t.id) { throw 'Danh mục tour không khớp.' }
```

Các số 200, 201, 403 trong ví dụ là giá trị **để so sánh**, chưa phải kết quả thực tế. Có thể tiếp tục trên cùng C để kiểm tra luồng K1, cọc và lập kế hoạch.

```powershell
$customerSession = [Microsoft.PowerShell.Commands.WebRequestSession]::new()
$customer = @{
    username='qakh1'
    email='qakh1@example.test'
    password='Tour1234'
    phone='0900000001'
    fullName='Khách Mẫu Một'
}
$k = Invoke-TourQaRequest $customerSession POST '/auth/register' 201 $customer
$p = @{ fullName='Trần An'; dateOfBirth='1995-05-20'; type='ADULT' }
$booking = @{ departureId=$c.id; passengers=@($p) }
$b = Invoke-TourQaRequest $customerSession POST '/bookings' 201 $booking
if ($b.status -ne 'PENDING' -or $b.depositRequired -ne 300000) { throw 'Sai cọc ban đầu.' }
$pay = @{ amount=300000; method='CARD' }
$paid = Invoke-TourQaRequest $customerSession POST "/bookings/$($b.id)/payments" 200 $pay
if ($paid.status -ne 'CONFIRMED' -or $paid.amountDue -ne 700000) { throw 'Sai kết quả cọc.' }
$plan = Invoke-TourQaRequest $opsSession POST '/operation/plans' 201 @{ departureId=$c.id }
$plan | Select-Object id, status, totalTravelers, requirements
```

### 9.5. Kiểm tra web, các trạng thái khó tạo và kết thúc lượt thử

1. Sau khi xác nhận đúng server, mở `http://127.0.0.1:18081/` bằng hồ sơ trình duyệt thử riêng. Không mở trực tiếp tệp HTML. Dùng các hồ sơ riêng cho A, O và K1 để tránh dùng chung cookie. Không dựa vào việc đổi cổng để tách cookie của cùng host. Đăng nhập bằng tài khoản giả vừa tạo, đối chiếu `WEB-T01`, `WEB-T03`, `WEB-T04` với Network. Nếu đã có T qua API, dùng mã mới khi tạo thêm trên web.
2. Với lượt có nguồn lực, A tạo tài khoản G1 và G2 theo ID `QA-G1` và `QA-G2`. O chốt L, phân công G1 và xe `QA-V1`. Đọc lại chuyến trước khi thử `ready`. Nếu gặp R1, lưu bằng chứng và dừng luồng đó. Chưa thể kết luận các bước sau đã chạy.
3. Để thử riêng Ck, Cr và Ci, dừng hẳn server thử. Dùng **một bản sao thử mới theo 9.2 cho mỗi biến thể**, sao chép duy nhất bộ JSON giả nhất quán đã tạo tại lượt Cđủ sang kho thử mới. Giữ nguyên cấu hình đường dẫn mới. Chỉ trong dữ liệu giả của bản sao mới, đặt trường `Status` của đúng chuyến thành `PLANNING` cho Ck, hoặc `READY` / `IN_PROGRESS` cho Cr / Ci. Với hai trạng thái sau, dùng ngày D đến D+1, khớp `StartDate/EndDate` của chuyến và phân công G, `From/To` của phân công xe. Giữ nguyên liên kết ID và các trường khác. Căn cứ tại [TourDeparture 11–28](../src/TourSystem/Domain/ModuleB/TourDeparture.java#L11-L28), [GuideAssignment 8–25](../src/TourSystem/Domain/ModuleB/GuideAssignment.java#L8-L25), [VehicleAssignment 8–21](../src/TourSystem/Domain/ModuleB/VehicleAssignment.java#L8-L21). Khởi động lại từ bản sao mới và đăng nhập lại. **Không dùng dữ liệu dựng trạng thái để chứng minh luồng từ đầu đã thành công.**
4. Với R3 có thể dùng lượt mới, đặt `seatHoldMinutes=1` trong cấu hình thử trước khi khởi động, tạo B chưa thanh toán rồi đợi qua `seatHoldExpiresAt`. Không tạo/confirm booking khác trước khi kiểm tra. Các biến thể lỗi và hoàn tiền cần lượt độc lập.
5. Kết thúc bằng Ctrl+C trong cửa sổ server thử. Kiểm tra không còn đúng tiến trình lắng nghe trước khi dùng lại cổng. Đóng cửa sổ thử và hồ sơ trình duyệt, lưu bằng chứng đã ẩn thông tin phiên. Thư mục thử vẫn chứa lớp biên dịch, dữ liệu và nhật ký giả. Không chép ngược vào repo. Không có bước xóa tự động bản sao trong hướng dẫn này.
