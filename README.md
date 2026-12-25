# TourFlow · Hệ thống Quản lý Du lịch và Điều hành Tour

TourFlow quản lý danh mục tour, chuyến khởi hành, đặt chỗ và vận hành đoàn. Một máy chủ Java phục vụ cả giao diện HTML/CSS/JavaScript và API JSON. Dữ liệu được lưu thành tệp, thanh toán dùng cổng mô phỏng.

**Nếu chỉ muốn chạy thử**, hãy tạo bản sao riêng theo mục 2. Khởi động máy chủ ngay trong thư mục có dữ liệu sẵn có thể cập nhật quyền và tài khoản. Đổi cổng không tách kho dữ liệu.

## Dùng chung dữ liệu

Mỗi máy khách cần mở **cùng URL của máy chủ chính**. Máy khách chỉ cần trình duyệt. Mở `127.0.0.1` trên một máy khác sẽ truy cập chính máy đó. Chạy thêm một bản Java độc lập với `./data` riêng sẽ tạo một kho khác.

- **Trên máy chủ**, mở [http://127.0.0.1:8080](http://127.0.0.1:8080) để dùng tại chỗ. Trong cấu hình hiện tại chỉ có cổng nội bộ này. Chưa bật chia sẻ qua mạng LAN.
- **Trên máy khách**, khi chủ máy đã bật chia sẻ, mở URL HTTPS được cấp. Nếu có bản mã nguồn, có thể dùng `.\run-web.ps1 -ServerUrl 'https://ten-may-chu:8443'` với tên thật trên chứng chỉ. Có thể đặt biến môi trường `TOURFLOW_SERVER_URL` thay cho tham số. Chế độ này mở trình duyệt và không biên dịch hay chạy thêm backend. Khi không truy cập được máy chủ, kiểm tra kết nối trước khi nhập liệu.
- Mỗi trình duyệt đăng nhập bằng tài khoản riêng. Tải lại danh sách để xem thay đổi từ máy khác. Phiên đăng nhập khác nhau vẫn dùng cùng dữ liệu nghiệp vụ theo quyền của người dùng.
- Máy chủ giữ một bản trong bộ nhớ và ghi JSON xuống đĩa. Một khóa hệ điều hành trên `.tourflow.lock` ngăn hai tiến trình cùng mở một kho cục bộ. Không dùng OneDrive, Git hoặc thao tác sao chép tệp đồng thời để đồng bộ nhiều máy chủ.

## 1. Cài đặt trên Windows

1. Cài **JDK đầy đủ** và thêm thư mục `bin` của JDK vào `PATH`. Nếu đặt `JAVA_HOME`, trỏ biến này tới thư mục gốc JDK và thêm `%JAVA_HOME%\bin` vào `PATH`. Mở cửa sổ PowerShell mới sau khi thay đổi.
2. Chuẩn bị PowerShell 7 và trình duyệt web. Các lệnh trong dự án dùng classpath kiểu Windows. Lượt kiểm thử Web/API đã ghi nhận dùng JDK 27, PowerShell 7.6.9 và Chrome 159. Đây là môi trường đã thử, chưa xác định phiên bản JDK thấp nhất tương thích.
3. Sao chép dự án hoặc clone từ kho Git của nhóm. Mở PowerShell tại thư mục chứa `run-web.ps1`. Kiểm tra đúng phiên bản mã đang dùng, vì tệp cục bộ chưa đưa vào Git sẽ không có trong bản clone.

```powershell
Get-Command java, javac
java -version
javac -version
java --list-modules | Select-String 'jdk.httpserver|jdk.jartool'
Test-Path -LiteralPath '.\lib\gson-2.10.1.jar'
```

`java` và `javac` nên thuộc cùng JDK. Máy chủ cần `jdk.httpserver`. Đóng gói JAR cần thêm `jdk.jartool`. Lệnh cuối phải trả về `True`. Nếu thiếu Gson, lấy lại đúng tệp từ bản dự án đầy đủ của nhóm. Các tập lệnh không tải thư viện. Không cần Maven, npm hay máy chủ cơ sở dữ liệu để chạy web.

## 2. Chạy thử với dữ liệu riêng

Dùng cửa sổ PowerShell không đặt biến `TOURFLOW_SERVER_URL`. Các lệnh sau tạo thư mục mới ngoài repo, chỉ chép mã, tài nguyên web, thư viện và tập lệnh cần thiết. Chạy từ **gốc dự án** trong PowerShell 7. Giữ lại đường dẫn được in ra để quay lại đúng bản thử.

```powershell
$ErrorActionPreference = 'Stop'
$root = (Get-Location).Path
$lab = Join-Path $env:LOCALAPPDATA ('TourFlow-Lab\' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $lab | Out-Null
foreach ($name in 'lib','web','tests','data','outbox') {
    New-Item -ItemType Directory -Path (Join-Path $lab $name) | Out-Null
}
Copy-Item -LiteralPath (Join-Path $root 'src') -Destination $lab -Recurse
foreach ($file in 'run-web.ps1','run-tests.ps1','lib\gson-2.10.1.jar',
                  'web\index.html','web\styles.css','web\app.js') {
    Copy-Item -LiteralPath (Join-Path $root $file) -Destination (Join-Path $lab $file)
}
Copy-Item -Path (Join-Path $root 'tests\*.java') -Destination (Join-Path $lab 'tests')
if (Test-Path -LiteralPath (Join-Path $root 'build-jar.ps1')) {
    Copy-Item -LiteralPath (Join-Path $root 'build-jar.ps1') -Destination $lab
}
@{
    dataDirectory = Join-Path $lab 'data'
    outboxPath = Join-Path $lab 'outbox'
} | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $lab 'appsettings.json') -Encoding utf8NoBOM
Set-Location -LiteralPath $lab
Get-Location
Get-Content -LiteralPath '.\appsettings.json'
```

Kiểm tra cả hai đường dẫn đều nằm trong thư mục vừa tạo. Chọn một cổng còn trống rồi chạy máy chủ từ **bản thử**.

```powershell
if (Get-NetTCPConnection -State Listen | Where-Object LocalPort -eq 18081) {
    throw 'Cổng 18081 đang được dùng. Chọn cổng khác trước khi chạy.'
}
.\run-web.ps1 -WebHost 127.0.0.1 -WebPort 18081
```

Chờ thông báo máy chủ đã khởi động rồi mở [TourFlow trên cổng 18081](http://127.0.0.1:18081). Giữ cửa sổ PowerShell mở. Nhấn **Ctrl+C** tại cửa sổ đó để dừng. Khởi động lại cùng bản thử sẽ dùng lại dữ liệu của bản đó và yêu cầu đăng nhập lại.

### Chạy với kho dữ liệu đã chọn

Khi chủ đích là dùng kho hiện có, kiểm tra `appsettings.local.json` (nếu có) hoặc `appsettings.json` và sao lưu kho trước. Chạy một trong hai lệnh dưới đây tại gốc bản dự án muốn sử dụng.

```powershell
# Mặc định 127.0.0.1, cổng 8080
.\run-web.ps1

# Để đổi cổng, dừng máy chủ hiện tại trước khi chạy lệnh này
.\run-web.ps1 -WebPort 8081
```

Mở địa chỉ mà PowerShell hiển thị, mặc định là [http://127.0.0.1:8080](http://127.0.0.1:8080).

**Khi chạy lại lệnh trên Windows**, tập lệnh kiểm tra tiến trình Java của thư mục dự án, PID đang lắng nghe và `/api/health`. Nếu máy chủ cục bộ đang hoạt động, tập lệnh in địa chỉ và PID rồi kết thúc trước khi biên dịch. Ví dụ, khi 8080 đang mở, `-WebPort 8081` vẫn báo địa chỉ 8080. Muốn áp dụng mã Java mới hoặc đổi cổng, dừng máy chủ cũ bằng **Ctrl+C** trong cửa sổ đã khởi động nó. Nếu chạy nền, đối chiếu PID, đường dẫn dự án và cổng trước khi dừng đúng tiến trình.

Khóa kho dữ liệu độc lập với cổng. Không xóa `.tourflow.lock` khi máy chủ đang chạy. Nếu một JAR hoặc bản dự án khác đang giữ kho, hãy dùng địa chỉ của máy chủ đó hoặc dừng nó trước khi chạy bản này.

Tập lệnh biên dịch `src/` vào `target/web-server/` rồi gọi `App --web`. Mở trực tiếp `web/index.html` bằng `file://` sẽ không kết nối đúng API. Chỉ chạy **một tiến trình backend cho mỗi kho JSON**, kể cả khi sử dụng hai cổng khác nhau.

## 3. Sử dụng giao diện

Hệ thống hiện trang thiết lập nếu không có quản trị viên chưa bị khóa. Nhập tên đăng nhập, email và mật khẩu để tạo quản trị viên đầu tiên. Tên đăng nhập cần ít nhất 3 ký tự. Mặc định mật khẩu cần ít nhất 8 ký tự, gồm cả chữ và số. Nếu đã có quản trị viên, đăng nhập bằng tài khoản được cấp. Khách hàng có thể chọn **Đăng ký**.

| Vai trò | Thao tác trên web |
|---|---|
| Quản trị viên `ADMIN` | Thêm tour và điểm đến, tạo chuyến, xem đặt chỗ, tạo tài khoản nhân viên, đổi vai trò, khóa hoặc mở khóa tài khoản, xem báo cáo tổng hợp. |
| Điều hành viên `OPERATOR` | Tạo chuyến từ tour đang bán, lập và chốt kế hoạch, xem nguồn lực, phân công hướng dẫn viên và xe, kiểm tra sẵn sàng, bắt đầu và hoàn tất chuyến, xử lý sự cố. |
| Hướng dẫn viên `GUIDE` | Xem lịch được giao, ghi tiến độ và báo sự cố cho chuyến được phân công. |
| Khách hàng `CUSTOMER` | Khám phá tour, chọn chuyến, khai báo hành khách, đặt chỗ, đặt cọc, thanh toán phần còn lại và hủy đơn của mình theo điều kiện áp dụng. |

### Ví dụ từ tạo tour đến đặt chỗ

1. **Quản trị viên** mở **Tour du lịch → Thêm tour**. Ví dụ, tạo tour `DEMO-HL`, tên Hạ Long, 2 ngày, giá 1.000.000 đồng và tối đa 20 khách. Vào **Tài khoản → Tạo tài khoản**, chọn Điều hành viên và nhập mã nhân sự riêng.
2. **Điều hành viên** mở **Chuyến khởi hành → Tạo chuyến**. Chọn tour vừa tạo, ngày đi trong tương lai, ngày về hôm sau, sức chứa 4 và tối thiểu 1 khách. Nếu danh sách trống, nhờ quản trị viên kiểm tra tour đang bán. **Điều hành viên không có quyền tạo tour mới**. API cũng từ chối thao tác đó với HTTP 403.
3. **Khách hàng** mở **Khám phá tour**, chọn chuyến còn chỗ, nhập một hành khách người lớn rồi gửi. Trong **Đặt chỗ của tôi**, chọn đặt cọc và xác nhận. Với tổng tiền 1.000.000 đồng và tỷ lệ mặc định 30%, tiền cọc là 300.000 đồng. Phần còn lại là 700.000 đồng. Giao dịch mô phỏng vẫn ghi vào kho JSON.
4. **Điều hành viên** lập kế hoạch sau khi có khách đã xác nhận, kiểm tra số khách rồi chốt. Phân công hướng dẫn viên và xe phù hợp. Chọn **Kiểm tra sẵn sàng**. Khi đạt `READY`, đợi đến ngày đi để bắt đầu.
5. **Hướng dẫn viên** ghi tiến độ và sự cố trong chuyến. **Điều hành viên** xử lý sự cố nghiêm trọng còn mở trước khi hoàn tất. **Quản trị viên** đối chiếu đơn và số tiền thực thu trong **Báo cáo**.

Dùng hồ sơ trình duyệt riêng hoặc đăng xuất trước khi đổi vai trò. Trên kho trống, có thể thử các bước 1–3 trước. Các bước sau cần hồ sơ hướng dẫn viên và xe hoạt động. Tạo tài khoản GUIDE cần mã hồ sơ hướng dẫn viên đã tồn tại. Web hiện chỉ cho xem và phân công nguồn lực, chưa có màn hình nhập mới các hồ sơ này. Tránh chốt kế hoạch khi chưa có khách xác nhận, vì web chưa có nút tính lại bản nháp.

## 4. Cấu trúc dự án

| Đường dẫn | Vai trò |
|---|---|
| [src/App.java](src/App.java) | Điểm vào của ứng dụng. |
| [src/TourSystem/Presentation/](src/TourSystem/Presentation/) | `WebAppServer` phục vụ web và API. `ServiceContainer` khởi tạo kho và nối các dịch vụ. |
| [Business](src/TourSystem/Business/), [Domain](src/TourSystem/Domain/), [Data](src/TourSystem/Data/), [Exceptions](src/TourSystem/Exceptions/) | Nghiệp vụ, thực thể, lưu trữ JSON và ngoại lệ. |
| [web/](web/) | `index.html`, `styles.css`, `app.js`. Giao diện gọi API cùng nguồn bằng `fetch`. |
| [lib/](lib/) | Thư viện `gson-2.10.1.jar` dùng lúc biên dịch và chạy. |
| [appsettings.json](appsettings.json), `data/`, `outbox/` | Cấu hình, dữ liệu nghiệp vụ và nơi ghi thông báo giả lập. `outbox/` có thể chưa tồn tại. |
| [tests/](tests/) | 11 lớp kiểm thử Java, kế hoạch kiểm thử và bằng chứng Web/API trong `KetQuaWebApi/`. |
| [BaoCao_OOP_Nhom202/](BaoCao_OOP_Nhom202/) | Nguồn LaTeX, hình và PDF đồ án. Bản bổ sung kiểm thử nằm ở `main-kiem-thu.pdf`. |
| [run-web.ps1](run-web.ps1), [run-tests.ps1](run-tests.ps1), [build-jar.ps1](build-jar.ps1) | Lần lượt chạy web, chạy kiểm thử Java và đóng gói. |
| `target/web-server/`, `bin/`, `target/classes/` | Lần lượt là đầu ra của lệnh chạy web, lệnh đóng gói JAR và [VS Code](.vscode/settings.json). `bin/` còn có `checklist.md` được Git theo dõi. Không xóa cả thư mục để làm sạch bản dựng. |

Một số tài liệu, kết quả thử và tệp đóng gói hiện có trên máy có thể chưa được Git theo dõi. Khi bàn giao, kiểm tra lại cả các đường dẫn liên kết và danh sách tệp trong bản gửi.

## 5. Dữ liệu và cấu hình

[AppConfig](src/TourSystem/Data/AppConfig.java) dùng giá trị mặc định khi tệp cấu hình trống hoặc không tồn tại. Máy chủ ưu tiên `appsettings.local.json` ở thư mục làm việc. Nếu có tệp này, phải dùng đường dẫn tuyệt đối tới kho đã khởi tạo có `accounts.json`. Cấu hình riêng thay thế toàn bộ cấu hình chung. Nếu chưa có cấu hình riêng, `appsettings.json` trống sẽ dùng các giá trị mặc định. Các đường dẫn tương đối được tính theo thư mục làm việc của tiến trình Java. Ví dụ dưới đây minh họa các giá trị mặc định thường dùng.

```json
{
  "dataDirectory": "./data",
  "outboxPath": "./outbox",
  "depositRate": 0.30,
  "seatHoldMinutes": 30,
  "passwordMinLength": 8,
  "refundTiers": []
}
```

- Máy chủ đọc các kho JSON khi khởi tạo và có thể bổ sung vai trò, quyền còn thiếu **trước khi mở cổng**. Đăng nhập cũng có thể cập nhật tài khoản và nhật ký. Sao lưu đồng bộ cả kho trước khi thay đổi. Tránh thay tệp khi máy chủ đang chạy.
- `MockPaymentGateway` mô phỏng thanh toán. Danh sách `refundTiers` trống chọn chính sách hoàn toàn bộ. Không dùng dữ liệu thanh toán thật.
- Mật khẩu được băm trước khi lưu. Máy chủ giữ phiên trong bộ nhớ, cookie `TOUR_SESSION` có `HttpOnly`, `SameSite=Strict` và thời hạn cấu hình 8 giờ. Yêu cầu ghi được tuần tự hóa trong một tiến trình. `SessionContext` được dọn sau khi xử lý yêu cầu.
- Mặc định máy chủ chỉ lắng nghe trên máy cục bộ. Khi đặt sau reverse proxy HTTPS, có thể dùng `.\run-web.ps1 -SecureCookies`. Cờ này thêm thuộc tính `Secure` cho cookie. Việc cấu hình HTTPS thuộc về proxy.

### Kho máy chủ và C4

Trên máy chủ của nhóm, cấu hình riêng trỏ tới `%LOCALAPPDATA%\TourFlow\server\data` của người dùng chạy máy chủ. Tệp `appsettings.local.json` phải nằm cạnh tập lệnh hoặc JAR khi khởi động. Thiếu tệp này sẽ làm ứng dụng quay về kho mặc định. Với máy chủ mới, khởi tạo quản trị viên bằng loopback trong một kho riêng trước khi bật chia sẻ. Không thể khởi tạo quản trị viên từ mạng.

Bản gộp ngày 25/12/2026 giữ dữ liệu đang dùng và bổ sung dữ liệu giả C4. Sáu tài khoản thử được khóa, không dùng mật khẩu thử để truy cập kho chung. Một tài khoản khách cũ thiếu liên kết khách hàng và một tài khoản hướng dẫn viên cũ cần đối chiếu lại hồ sơ. Chưa gán lại tự động để tránh nhầm người. Dữ liệu C4 là ảnh chụp sau kiểm thử, ngày đi và trạng thái chuyến có thể khiến một số chuyến không còn mở bán.

Thư mục `data/` cũ, các bản sao lưu và vùng chuẩn bị gộp được giữ riêng. Không chép chúng đè lên kho máy chủ. Muốn sao lưu, dừng máy chủ và sao chép toàn bộ kho mà cấu hình đang trỏ tới. Khi khôi phục, xác minh bản sao trước khi chuyển đường dẫn và khởi động lại. Không đưa dữ liệu, nhật ký, khóa, mật khẩu hoặc cấu hình máy chủ vào Git. Quy tắc ignore không áp dụng cho tệp đã được Git theo dõi.

### HTTPS nội bộ tùy chọn

Chỉ bật sau khi chủ máy cho phép. Để bật, quản trị viên bổ sung đối tượng `lan` vào `appsettings.local.json` cùng với `dataDirectory` và `outboxPath`. Các trường cần có gồm `address` (IPv4 riêng trên card mạng), `port` (ví dụ 8443), `prefixLength` của chính mạng đó, `keyStore` (đường dẫn PKCS12) và `passwordFile` (tệp mật khẩu riêng). Đặt khóa và tệp mật khẩu ngoài repo, giới hạn quyền đọc. Máy khách cần xác minh chứng chỉ đúng địa chỉ qua kênh tin cậy. Không bỏ qua cảnh báo chứng chỉ.

Máy chủ chỉ chấp nhận IP LAN khớp cấu hình mạng hiện tại. HTTPS dùng chung dịch vụ và kho với HTTP loopback, chỉ nhận yêu cầu từ cùng mạng con và đặt cookie `Secure`. Nếu IP đổi, kiểm tra địa chỉ, chứng chỉ và phạm vi tường lửa trước khi chạy lại. Để chỉ chạy cục bộ, bỏ đối tượng `lan` và giữ nguyên đường dẫn dữ liệu.

## 6. API chính

Xem [bộ định tuyến Java](src/TourSystem/Presentation/WebAppServer.java) và [các lời gọi từ web](web/app.js). Các đường dẫn dưới đây có tiền tố `/api`. Khi gửi dữ liệu dùng JSON và giữ cookie của phiên tương ứng.

| Nhóm | Phương thức và đường dẫn |
|---|---|
| Trạng thái và thiết lập | `GET /health`, `GET /setup/status`, `POST /setup/admin` |
| Tài khoản và phiên | `POST /auth/register`, `POST /auth/login`, `POST /auth/logout`, `POST /auth/change-password`, `GET /session`, `GET /dashboard` |
| Tour và chuyến | `GET/POST /tours`, `GET/POST /destinations`, `GET/POST /departures`, `POST /departures/{id}/workflow` |
| Đặt chỗ | `GET/POST /bookings`, `POST /bookings/{id}/deposit`, `POST /bookings/{id}/payments`, `POST /bookings/{id}/cancel` |
| Kế hoạch | `GET/POST /operation/plans`, `POST /operation/plans/{id}/finalize` |
| Nguồn lực | `GET /operation/resources`, `POST /operation/guide-assignments`, `POST /operation/vehicle-assignments` |
| Tiến độ và sự cố | `GET/POST /progress`, `GET/POST /incidents`, `PATCH /incidents/{id}` |
| Quản trị | `GET /admin/roles`, `GET/POST /admin/accounts`, `PATCH /admin/accounts/{id}/role`, `POST /admin/accounts/{id}/lock`, `POST /admin/accounts/{id}/unlock`, `GET /reports/summary` |

Quyền được kiểm tra ở máy chủ. Có thể đọc danh sách tour và chuyến mở bán khi chưa đăng nhập. Thao tác tạo tour yêu cầu `ADMIN`, tạo chuyến cho phép `ADMIN` hoặc `OPERATOR`. Một số chức năng như đổi mật khẩu, hủy, hoãn và xếp lại lịch chuyến có API nhưng chưa có nút tương ứng trên web.

## 7. Kiểm thử

### Kiểm tra web và API trên bản thử

Sau khi khởi động theo mục 2, mở cửa sổ PowerShell khác. Kiểm tra đúng địa chỉ và PID của tiến trình Java trước khi đăng nhập hoặc gửi yêu cầu ghi. Dùng đúng cổng đã chọn.

```powershell
$listener = Get-NetTCPConnection -LocalPort 18081 -State Listen
$listener | Select-Object LocalAddress, LocalPort, OwningProcess
Get-CimInstance Win32_Process -Filter "ProcessId = $($listener.OwningProcess)" |
    Select-Object ProcessId, Name, CommandLine
Invoke-RestMethod -Uri 'http://127.0.0.1:18081/api/health'
Invoke-RestMethod -Uri 'http://127.0.0.1:18081/api/setup/status'
```

`/health` cần trả `status = ok`. `requiresAdminSetup` cho biết có cần tạo quản trị viên không. Chỉ thực hiện thao tác ghi khi dòng lệnh Java trỏ tới đúng `bin` và thư viện trong bản thử. Thử quy trình ở mục 3 và đối chiếu phản hồi trong thẻ Network của trình duyệt.

### Kiểm thử Java

Dừng máy chủ rồi chạy lệnh sau tại thư mục gốc của **bản thử**.

```powershell
.\run-tests.ps1
```

Lệnh biên dịch mã Java trong `src/` và `tests/` vào thư mục tạm, chạy lần lượt 11 lớp với `-ea` và dừng nếu gặp lỗi. Lớp `SharedStoreTest` kiểm tra biên mạng con và khóa kho. Tập lệnh dọn thư mục biên dịch tạm khi kết thúc. Ca MC-23 có ghi, đọc và dọn thông báo trong thư mục tạm riêng. Lệnh này không tự chạy các ca Web/API.

### Kết quả đã ghi nhận

| Phạm vi hồi quy ngày 24/12/2026 | PASS | FAIL | BLOCKED | NOT RUN |
|---|---:|---:|---:|---:|
| Web | 37 | 0 | 0 | 0 |
| API | 76 | 0 | 1 | 0 |
| Tổng | 113 | 0 | 1 | 0 |

Đây là kết quả trên các kho dữ liệu giả cách ly của lần kiểm thử đã lưu. `API-S08` còn thiếu bước chờ máy chủ tự hết hạn phiên sau 8 giờ. Riêng kho C4 ban đầu có 19 ID đạt. Lần kiểm tra riêng sau đó đã thử ghi và đọc chéo giữa HTTPS và HTTP trên cùng một máy với kho giả, kiểm tra đọc lại sau khởi động, giới hạn mạng con và khóa kho. Chưa kiểm tra từ máy vật lý thứ hai hoặc chạy lại toàn bộ 114 ca trên kho gộp. Bảng không bao gồm kết quả của `run-tests.ps1`.

- [Kế hoạch và đối chiếu tĩnh trước sửa](tests/WebApiReviewAndTestCases.vi.md) gồm dữ liệu, tiền điều kiện và bước kiểm thử theo ID.
- [Kết quả 114 ID, nhật ký và ảnh trước/sau](tests/KetQuaWebApi/README.md) ghi các lần kiểm thử thực tế.
- [Báo cáo đồ án có minh chứng](BaoCao_OOP_Nhom202/main-kiem-thu.pdf) trình bày 36 ca tiêu biểu ở Chương 5. [Nguồn LaTeX](BaoCao_OOP_Nhom202/Chuong/KiemThuWebApi.tex) dùng ảnh trong [thư mục minh chứng](BaoCao_OOP_Nhom202/Anh/KiemThuWebApi/).

## 8. Đóng gói và chạy JAR

Dùng bản sao mới có `build-jar.ps1` và thư mục `bin/` sạch. Tập lệnh đóng gói toàn bộ nội dung `bin/`, kể cả tệp thừa nếu có. Nó tạo lại `MANIFEST.MF` và ghi `TourSystem.jar` tại gốc dự án. JAR có sẵn trong bản làm việc được tạo trước các sửa đổi gần đây, nên cần dựng lại để dùng mã hiện tại.

```powershell
.\build-jar.ps1
java --add-modules jdk.httpserver -jar TourSystem.jar
```

Tập lệnh dùng module `jdk.jartool`, không cần gọi riêng `jar.exe`. Khi chuyển bản chạy sang máy khác, giữ **`TourSystem.jar`, `lib/gson-2.10.1.jar` và thư mục `web/`** đúng vị trí tương đối. Chạy từ thư mục chứa JAR để máy chủ tìm thấy giao diện và cấu hình. Dùng JDK tương thích với bản đã biên dịch. Cổng mặc định là 8080. Để chọn cổng khác, đặt tùy chọn JVM trước `-jar`, ví dụ `java --add-modules jdk.httpserver '-Dtour.web.port=8081' -jar TourSystem.jar`.
