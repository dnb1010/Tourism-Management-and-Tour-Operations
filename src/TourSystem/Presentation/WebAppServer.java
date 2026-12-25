package TourSystem.Presentation;

import TourSystem.Business.ModuleA.BookingService;
import TourSystem.Business.ModuleC.AccountDto;
import TourSystem.Business.ModuleC.RegisterDto;
import TourSystem.Business.ModuleC.SessionContext;
import TourSystem.Data.AppConfig;
import TourSystem.Data.StoreLease;
import TourSystem.Data.LocalDateAdapter;
import TourSystem.Data.LocalDateTimeAdapter;
import TourSystem.Domain.Enums.DepartureStatus;
import TourSystem.Domain.Enums.IncidentSeverity;
import TourSystem.Domain.Enums.IncidentStatus;
import TourSystem.Domain.Enums.PassengerType;
import TourSystem.Domain.Enums.PaymentMethod;
import TourSystem.Domain.Enums.RoleType;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Domain.ModuleA.Destination;
import TourSystem.Domain.ModuleA.ItineraryDay;
import TourSystem.Domain.ModuleA.Tour;
import TourSystem.Domain.ModuleB.GuideAssignment;
import TourSystem.Domain.ModuleB.OperationPlan;
import TourSystem.Domain.ModuleB.Partner;
import TourSystem.Domain.ModuleB.ResourceRequirement;
import TourSystem.Domain.ModuleB.TourDeparture;
import TourSystem.Domain.ModuleB.TourGuide;
import TourSystem.Domain.ModuleB.TourIncident;
import TourSystem.Domain.ModuleB.TourProgressLog;
import TourSystem.Domain.ModuleB.TravelService;
import TourSystem.Domain.ModuleB.Vehicle;
import TourSystem.Domain.ModuleB.VehicleAssignment;
import TourSystem.Domain.ModuleC.Permission;
import TourSystem.Domain.ModuleC.Role;
import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Exceptions.AuthorizationException;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.InsufficientCapacityException;
import TourSystem.Exceptions.InvalidStateTransitionException;
import TourSystem.Exceptions.NotFoundException;
import TourSystem.Exceptions.ScheduleConflictException;
import TourSystem.Exceptions.ValidationException;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsServer;
import com.sun.net.httpserver.HttpsExchange;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/** Serves the HTML application and a same-origin JSON API over the existing business services. */
public final class WebAppServer implements AutoCloseable {
    private static final int MAX_BODY_BYTES = 1_048_576;
    private static final Duration SESSION_LIFETIME = Duration.ofHours(8);
    private static final String SESSION_COOKIE = "TOUR_SESSION";

    private final ServiceContainer services;
    private final Path webRoot;
    private final HttpServer server;
    private final HttpsServer lan;
    private final StoreLease lease;
    private final ExecutorService executor;
    private final Gson gson;
    private final SessionRegistry sessions = new SessionRegistry();
    private final Object mutationLock = new Object();
    private final Object firstAdminLock = new Object();
    private final ReentrantReadWriteLock requestLock = new ReentrantReadWriteLock(true);

    public WebAppServer(String host, int port, Path webRoot) throws IOException {
        this(host, port, webRoot, AppConfig.loadServerConfig());
    }

    public WebAppServer(String host, int port, Path webRoot, AppConfig config) throws IOException {
        this.webRoot = webRoot.toAbsolutePath().normalize();
        AppConfig.Lan settings = config.getLan();
        InetSocketAddress http = new InetSocketAddress(host, port);
        if ((settings != null || Files.exists(Path.of("appsettings.local.json")))
                && (http.isUnresolved() || !http.getAddress().isLoopbackAddress())) {
            throw new IOException("Máy chủ dùng chung chỉ cho phép HTTP ở loopback. Dùng HTTPS trên LAN.");
        }
        this.lease = new StoreLease(Path.of(config.getDataDirectory()));
        this.executor = Executors.newFixedThreadPool(Math.max(4, Runtime.getRuntime().availableProcessors()));
        HttpServer local = null;
        HttpsServer shared = null;
        try {
            local = HttpServer.create(http, 0);
            local.setExecutor(executor);
            local.createContext("/", this::handle);
            this.services = new ServiceContainer(config);
            if (settings != null) {
                if (needsInitialAdmin()) throw new IOException("Cần tạo quản trị viên trước khi chia sẻ.");
                shared = LanEndpoint.create(settings.address(), settings.port(), settings.prefixLength(),
                        Path.of(settings.keyStore()), Path.of(settings.passwordFile()), executor, this::handle);
            }
            this.server = local;
            this.lan = shared;
        } catch (IOException | RuntimeException error) {
            if (shared != null) shared.stop(0);
            if (local != null) local.stop(0);
            executor.shutdownNow();
            lease.close();
            throw error;
        }
        this.gson = new GsonBuilder()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
                .create();
    }

    public static void main(String[] args) throws Exception {
        String host = System.getProperty("tour.web.host", "127.0.0.1");
        int port = Integer.getInteger("tour.web.port", 8080);
        Path root = Paths.get(System.getProperty("tour.web.root", "web"));
        WebAppServer app = new WebAppServer(host, port, root);
        Runtime.getRuntime().addShutdownHook(new Thread(app::close, "tour-web-shutdown"));
        app.start();
        System.out.println("TourFlow đang chạy tại http://" + host + ":" + port);
        Thread.currentThread().join();
    }

    public void start() {
        server.start();
        if (lan != null) {
            lan.start();
            System.out.println("TourFlow LAN: https://" + lan.getAddress().getHostString()
                    + ":" + lan.getAddress().getPort());
        }
    }

    @Override
    public void close() {
        if (lan != null) lan.stop(1);
        server.stop(1);
        executor.shutdown();
        requestLock.writeLock().lock();
        try {
            lease.close();
        } catch (IOException error) {
            throw new java.io.UncheckedIOException(error);
        } finally {
            requestLock.writeLock().unlock();
        }
    }

    private void handle(HttpExchange exchange) {
        try {
            securityHeaders(exchange.getResponseHeaders());
            String path = exchange.getRequestURI().getPath();
            if (path.startsWith("/api/")) {
                handleApi(exchange, path);
            } else {
                serveStatic(exchange, path);
            }
        } catch (ApiFailure failure) {
            if (failure.status == 401) clearSessionCookie(exchange.getResponseHeaders());
            sendJson(exchange, failure.status, new ErrorDto(failure.getMessage()));
        } catch (AuthorizationException failure) {
            sendJson(exchange, 403, new ErrorDto(safeMessage(failure)));
        } catch (NotFoundException failure) {
            sendJson(exchange, 404, new ErrorDto(safeMessage(failure)));
        } catch (DateTimeParseException failure) {
            sendJson(exchange, 400, new ErrorDto("Ngày không hợp lệ. Hãy nhập ngày theo định dạng yyyy-MM-dd."));
        } catch (ValidationException | IllegalArgumentException | JsonParseException failure) {
            sendJson(exchange, 400, new ErrorDto(safeMessage(failure)));
        } catch (BusinessRuleException | IllegalStateException | InsufficientCapacityException
                | ScheduleConflictException | InvalidStateTransitionException failure) {
            sendJson(exchange, 409, new ErrorDto(safeMessage(failure)));
        } catch (Exception failure) {
            failure.printStackTrace(System.err);
            sendJson(exchange, 500, new ErrorDto("Máy chủ không xử lý được yêu cầu."));
        } finally {
            SessionContext.getInstance().signOut();
            exchange.close();
        }
    }

    private void handleApi(HttpExchange exchange, String path) throws IOException {
        Lock lock = "GET".equalsIgnoreCase(exchange.getRequestMethod())
                ? requestLock.readLock() : requestLock.writeLock();
        lock.lock();
        try {
            handleApiLocked(exchange, path);
        } finally {
            lock.unlock();
        }
    }

    private void handleApiLocked(HttpExchange exchange, String path) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("GET".equals(method) && "/api/health".equals(path)) {
            sendJson(exchange, 200, Map.of("status", "ok"));
            return;
        }
        if ("GET".equals(method) && "/api/setup/status".equals(path)) {
            sendJson(exchange, 200, new SetupStatus(needsInitialAdmin(), services.getConfig().getPasswordMinLength()));
            return;
        }
        if ("POST".equals(method) && "/api/setup/admin".equals(path)) {
            if (!exchange.getRemoteAddress().getAddress().isLoopbackAddress()) {
                throw new ApiFailure(403, "Chỉ thiết lập quản trị viên tại máy chủ.");
            }
            setupInitialAdmin(exchange);
            return;
        }
        if ("POST".equals(method) && "/api/auth/login".equals(path)) {
            login(exchange);
            return;
        }
        if ("POST".equals(method) && "/api/auth/register".equals(path)) {
            register(exchange);
            return;
        }
        if ("GET".equals(method) && "/api/tours".equals(path)) {
            Principal principal = bindOptionalSession(exchange);
            try { listTours(exchange, principal); }
            finally { SessionContext.getInstance().signOut(); }
            return;
        }
        if ("GET".equals(method) && "/api/departures".equals(path)) {
            Principal principal = bindOptionalSession(exchange);
            try {
                listDepartures(exchange, principal);
            } finally {
                SessionContext.getInstance().signOut();
            }
            return;
        }

        Principal principal = bindSession(exchange);
        try {
            routeAuthenticated(exchange, method, path, principal);
        } finally {
            SessionContext.getInstance().signOut();
        }
    }

    private void routeAuthenticated(HttpExchange exchange, String method, String path, Principal principal)
            throws IOException {
        if ("GET".equals(method) && "/api/session".equals(path)) {
            sendJson(exchange, 200, principal.user);
            return;
        }
        if ("POST".equals(method) && "/api/auth/logout".equals(path)) {
            services.auth().Logout();
            sessions.revoke(principal.sessionToken);
            clearSessionCookie(exchange.getResponseHeaders());
            sendJson(exchange, 200, Map.of("ok", true));
            return;
        }
        if ("POST".equals(method) && "/api/auth/change-password".equals(path)) {
            JsonObject body = readBody(exchange);
            services.auth().ChangePassword(requiredString(body, "oldPassword"), requiredString(body, "newPassword"));
            sendJson(exchange, 200, Map.of("ok", true));
            return;
        }
        if ("GET".equals(method) && "/api/dashboard".equals(path)) {
            sendJson(exchange, 200, dashboard(principal));
            return;
        }
        if ("GET".equals(method) && "/api/tours".equals(path)) {
            listTours(exchange, principal);
            return;
        }
        if ("POST".equals(method) && "/api/tours".equals(path)) {
            requireRole(principal, RoleType.ADMIN);
            JsonObject body = readBody(exchange);
            Tour tour = new Tour(requiredString(body, "code"), requiredString(body, "name"),
                    optionalString(body, "description"), requiredInt(body, "durationDays"),
                    requiredDecimal(body, "basePrice"), requiredInt(body, "maxCapacity"));
            synchronized (mutationLock) { services.tours().AddTour(tour); }
            sendJson(exchange, 201, tourView(tour));
            return;
        }
        if ("GET".equals(method) && "/api/destinations".equals(path)) {
            requireRole(principal, RoleType.ADMIN);
            sendJson(exchange, 200, services.destinations().SearchDestinations(query(exchange, "q"))
                    .stream().map(this::destinationView).toList());
            return;
        }
        if ("POST".equals(method) && "/api/destinations".equals(path)) {
            requireRole(principal, RoleType.ADMIN);
            JsonObject body = readBody(exchange);
            Destination destination = new Destination(requiredString(body, "name"), requiredString(body, "country"),
                    optionalString(body, "region"), optionalString(body, "description"));
            synchronized (mutationLock) { services.destinations().AddDestination(destination); }
            sendJson(exchange, 201, destinationView(destination));
            return;
        }
        if ("GET".equals(method) && "/api/departures".equals(path)) {
            listDepartures(exchange, principal);
            return;
        }
        if ("POST".equals(method) && "/api/departures".equals(path)) {
            requireAnyRole(principal, RoleType.ADMIN, RoleType.OPERATOR);
            JsonObject body = readBody(exchange);
            TourDeparture departure = new TourDeparture(requiredString(body, "tourId"),
                    LocalDate.parse(requiredString(body, "startDate")),
                    LocalDate.parse(requiredString(body, "endDate")),
                    requiredInt(body, "capacity"), optionalInt(body, "minParticipants", 1));
            synchronized (mutationLock) {
                Tour tour = services.tours().GetTourById(departure.getTourId());
                if (!tour.IsBookable()) throw new BusinessRuleException("Tour đã ngừng kinh doanh.");
                if (departure.getCapacity() > tour.getMaxCapacity())
                    throw new ValidationException("Sức chứa chuyến vượt quá giới hạn của tour (" + tour.getMaxCapacity() + ").");
                services.departures().createDeparture(departure);
            }
            sendJson(exchange, 201, departureView(departure));
            return;
        }
        if ("GET".equals(method) && "/api/bookings".equals(path)) {
            sendJson(exchange, 200, listBookings(principal));
            return;
        }
        if ("POST".equals(method) && "/api/bookings".equals(path)) {
            requireRole(principal, RoleType.CUSTOMER);
            Booking booking = createBooking(readBody(exchange), principal);
            sendJson(exchange, 201, bookingView(booking));
            return;
        }
        if (path.startsWith("/api/bookings/")) {
            handleBookingAction(exchange, method, path, principal);
            return;
        }
        if ("GET".equals(method) && "/api/admin/accounts".equals(path)) {
            requireRole(principal, RoleType.ADMIN);
            services.adminAuthorization().ensurePermission("ACCOUNT_VIEW");
            sendJson(exchange, 200, services.accounts().searchAccounts(query(exchange, "q"))
                    .stream().map(this::adminAccountView).toList());
            return;
        }
        if ("GET".equals(method) && "/api/admin/roles".equals(path)) {
            requireRole(principal, RoleType.ADMIN);
            services.adminAuthorization().ensurePermission("ACCOUNT_MANAGE");
            sendJson(exchange, 200, services.getRoles().stream()
                    .filter(role -> role.getName() != RoleType.CUSTOMER)
                    .map(role -> new RoleView(
                    role.getId(), role.getName().name(), roleLabel(role.getName()),
                    role.getPermissions().stream().map(Permission::getCode).toList())).toList());
            return;
        }
        if ("POST".equals(method) && "/api/admin/accounts".equals(path)) {
            requireRole(principal, RoleType.ADMIN);
            services.adminAuthorization().ensurePermission("ACCOUNT_MANAGE");
            JsonObject body = readBody(exchange);
            String roleId = requiredString(body, "roleId");
            Role selectedRole = services.getRoles().stream().filter(role -> role.getId().equals(roleId))
                    .findFirst().orElseThrow(() -> new ValidationException("Vai trò được chọn không tồn tại."));
            if (selectedRole.getName() == RoleType.CUSTOMER)
                throw new ValidationException("Tài khoản khách hàng cần được đăng ký qua biểu mẫu khách hàng.");
            String personId = optionalString(body, "personId");
            if (selectedRole.getName() == RoleType.GUIDE) {
                personId = requiredString(body, "personId");
                services.guides().getGuide(personId);
            } else if (selectedRole.getName() == RoleType.OPERATOR) {
                personId = requiredString(body, "personId");
            }
            String password = requiredString(body, "password");
            new TourSystem.Business.ModuleC.PasswordPolicy(services.getConfig().getPasswordMinLength(), true)
                    .Validate(password);
            UserAccount account;
            synchronized (mutationLock) {
                account = services.accounts().CreateAccount(new AccountDto(personId,
                        requiredString(body, "username"), password, null,
                        roleId, requiredString(body, "email")));
            }
            sendJson(exchange, 201, accountView(account));
            return;
        }
        if (path.startsWith("/api/admin/accounts/")) {
            requireRole(principal, RoleType.ADMIN);
            services.adminAuthorization().ensurePermission("ACCOUNT_MANAGE");
            String[] route = path.substring("/api/admin/accounts/".length()).split("/");
            if (route.length == 2 && "role".equals(route[1]) && "PATCH".equals(method)) {
                updateAccountRole(exchange, principal, route[0]);
                return;
            }
            if (route.length == 2 && "lock".equals(route[1]) && "POST".equals(method)) {
                setAccountLocked(exchange, principal, route[0], true);
                return;
            }
            if (route.length == 2 && "unlock".equals(route[1]) && "POST".equals(method)) {
                setAccountLocked(exchange, principal, route[0], false);
                return;
            }
        }
        if ("GET".equals(method) && "/api/operation/plans".equals(path)) {
            requireAnyRole(principal, RoleType.ADMIN, RoleType.OPERATOR);
            sendJson(exchange, 200, listPlans());
            return;
        }
        if ("POST".equals(method) && "/api/operation/plans".equals(path)) {
            requireAnyRole(principal, RoleType.ADMIN, RoleType.OPERATOR);
            OperationPlan plan;
            synchronized (mutationLock) {
                plan = services.operationPlans().createOperationPlan(requiredString(readBody(exchange), "departureId"));
            }
            sendJson(exchange, 201, planView(plan));
            return;
        }
        if (path.startsWith("/api/operation/plans/") && "POST".equals(method)) {
            requireAnyRole(principal, RoleType.ADMIN, RoleType.OPERATOR);
            String planId = path.substring("/api/operation/plans/".length());
            if (planId.endsWith("/finalize")) {
                planId = planId.substring(0, planId.length() - "/finalize".length());
                synchronized (mutationLock) { services.operationPlans().finalizeOperationPlan(planId); }
                sendJson(exchange, 200, planView(services.operationPlans().getPlan(planId)));
                return;
            }
        }
        if ("GET".equals(method) && "/api/operation/resources".equals(path)) {
            requireAnyRole(principal, RoleType.ADMIN, RoleType.OPERATOR);
            sendJson(exchange, 200, resourceCatalog());
            return;
        }
        if ("POST".equals(method) && "/api/operation/guide-assignments".equals(path)) {
            requireAnyRole(principal, RoleType.ADMIN, RoleType.OPERATOR);
            JsonObject body = readBody(exchange);
            GuideAssignment assignment;
            synchronized (mutationLock) {
                assignment = services.guideAssignments().assignGuide(requiredString(body, "departureId"),
                        requiredString(body, "guideId"), optionalString(body, "requiredSpecialty"));
            }
            sendJson(exchange, 201, new AssignmentView(assignment.getId(), assignment.getDepartureId(),
                    assignment.getGuideId(), assignment.getStatus().name()));
            return;
        }
        if ("POST".equals(method) && "/api/operation/vehicle-assignments".equals(path)) {
            requireAnyRole(principal, RoleType.ADMIN, RoleType.OPERATOR);
            JsonObject body = readBody(exchange);
            VehicleAssignment assignment;
            synchronized (mutationLock) {
                assignment = services.vehicleAssignments().assignVehicle(requiredString(body, "departureId"),
                        requiredString(body, "vehicleId"));
            }
            sendJson(exchange, 201, new AssignmentView(assignment.getId(), assignment.getDepartureId(),
                    assignment.getVehicleId(), assignment.getStatus().name()));
            return;
        }
        if ("GET".equals(method) && "/api/incidents".equals(path)) {
            sendJson(exchange, 200, listIncidents(principal));
            return;
        }
        if ("POST".equals(method) && "/api/incidents".equals(path)) {
            requireRole(principal, RoleType.GUIDE);
            JsonObject body = readBody(exchange);
            TourIncident incident;
            synchronized (mutationLock) {
                incident = services.incidents().reportIncident(requiredString(body, "departureId"),
                        principal.account.getPersonId(), requiredString(body, "description"),
                        IncidentSeverity.valueOf(requiredString(body, "severity").toUpperCase(Locale.ROOT)));
            }
            sendJson(exchange, 201, incidentView(incident));
            return;
        }
        if (path.startsWith("/api/incidents/") && "PATCH".equals(method)) {
            requireAnyRole(principal, RoleType.ADMIN, RoleType.OPERATOR);
            String id = path.substring("/api/incidents/".length());
            IncidentStatus status = IncidentStatus.valueOf(requiredString(readBody(exchange), "status").toUpperCase(Locale.ROOT));
            synchronized (mutationLock) { services.incidents().updateIncidentStatus(id, status); }
            sendJson(exchange, 200, Map.of("ok", true));
            return;
        }
        if ("GET".equals(method) && "/api/progress".equals(path)) {
            requireRole(principal, RoleType.GUIDE);
            sendJson(exchange, 200, listGuideProgress(principal));
            return;
        }
        if ("POST".equals(method) && "/api/progress".equals(path)) {
            requireRole(principal, RoleType.GUIDE);
            JsonObject body = readBody(exchange);
            TourProgressLog log;
            synchronized (mutationLock) {
                log = services.tourProgress().updateTourProgress(requiredString(body, "departureId"),
                        principal.account.getPersonId(), requiredString(body, "note"));
            }
            sendJson(exchange, 201, progressView(log));
            return;
        }
        if ("POST".equals(method) && path.startsWith("/api/departures/") && path.endsWith("/workflow")) {
            requireAnyRole(principal, RoleType.ADMIN, RoleType.OPERATOR);
            handleDepartureWorkflow(exchange, path);
            return;
        }
        if ("GET".equals(method) && "/api/reports/summary".equals(path)) {
            requireRole(principal, RoleType.ADMIN);
            services.adminAuthorization().ensurePermission("REPORT_VIEW");
            sendJson(exchange, 200, reportSummary());
            return;
        }
        throw new ApiFailure(404, "Không tìm thấy API được yêu cầu.");
    }

    private void login(HttpExchange exchange) throws IOException {
        JsonObject body = readBody(exchange);
        UserAccount account;
        try {
            account = services.auth().Login(requiredString(body, "username"), requiredString(body, "password"));
        } catch (AuthorizationException ex) {
            throw new ApiFailure(401, "Tên đăng nhập hoặc mật khẩu không đúng.");
        }
        Role role = SessionContext.getInstance().getCurrentRole();
        String token = sessions.create(account.getId());
        setSessionCookie(exchange, token);
        sendJson(exchange, 200, new AuthResponse(accountView(account, role)));
    }

    private void register(HttpExchange exchange) throws IOException {
        JsonObject body = readBody(exchange);
        RegisterDto dto = new RegisterDto(requiredString(body, "username"), requiredString(body, "password"),
                requiredString(body, "email"), requiredString(body, "fullName"), requiredString(body, "phone"),
                optionalDate(body, "dateOfBirth"), optionalString(body, "address"), optionalString(body, "identityNo"));
        UserAccount account = services.auth().Register(dto);
        Role role = services.getRole(RoleType.CUSTOMER);
        services.auth().Login(account.getUsername(), requiredString(body, "password"));
        String token = sessions.create(account.getId());
        setSessionCookie(exchange, token);
        sendJson(exchange, 201, new AuthResponse(accountView(account, role)));
    }

    private void setupInitialAdmin(HttpExchange exchange) throws IOException {
        JsonObject body = readBody(exchange);
        UserAccount admin;
        Role role;
        synchronized (firstAdminLock) {
            if (!needsInitialAdmin()) throw new ApiFailure(409, "Hệ thống đã có tài khoản quản trị viên hoạt động.");
            role = services.getRole(RoleType.ADMIN);
            new TourSystem.Business.ModuleC.PasswordPolicy(services.getConfig().getPasswordMinLength(), true)
                    .Validate(requiredString(body, "password"));
            AccountDto dto = new AccountDto(null, requiredString(body, "username"),
                    requiredString(body, "password"), null, role.getId(), requiredString(body, "email"));
            admin = services.accounts().CreateAccount(dto);
        }
        services.auth().Login(admin.getUsername(), requiredString(body, "password"));
        String token = sessions.create(admin.getId());
        setSessionCookie(exchange, token);
        sendJson(exchange, 201, new AuthResponse(accountView(admin, role)));
    }

    private boolean needsInitialAdmin() {
        String roleId = services.getRole(RoleType.ADMIN).getId();
        return services.accounts().searchAccounts("").stream()
                .noneMatch(account -> roleId.equals(account.getRoleId()) && !account.isLocked());
    }

    private void updateAccountRole(HttpExchange exchange, Principal principal, String accountId) throws IOException {
        JsonObject body = readBody(exchange);
        UserAccount account = services.accounts().getAccountById(accountId);
        if (account.getId().equals(principal.account.getId()))
            throw new BusinessRuleException("Không thể thay đổi vai trò của tài khoản đang đăng nhập.");

        String roleId = requiredString(body, "roleId");
        Role selectedRole = services.getRoles().stream().filter(role -> role.getId().equals(roleId))
                .findFirst().orElseThrow(() -> new ValidationException("Vai trò được chọn không tồn tại."));
        if (selectedRole.getName() == RoleType.CUSTOMER)
            throw new ValidationException("Không thể gán vai trò khách hàng từ màn hình quản lý nhân viên.");

        if (account.getRoleId().equals(services.getRole(RoleType.ADMIN).getId())
                && selectedRole.getName() != RoleType.ADMIN && !account.isLocked()) {
            ensureAnotherActiveAdmin(account.getId());
        }

        String personId = body.has("personId") ? optionalString(body, "personId") : account.getPersonId();
        if (selectedRole.getName() == RoleType.GUIDE) {
            if (personId == null || personId.isBlank())
                throw new ValidationException("Cần nhập mã hướng dẫn viên cho vai trò này.");
            services.guides().getGuide(personId.trim());
            personId = personId.trim();
        } else if (selectedRole.getName() == RoleType.OPERATOR && (personId == null || personId.isBlank())) {
            throw new ValidationException("Cần nhập mã nhân sự cho vai trò điều hành viên.");
        }

        UserAccount updated;
        synchronized (mutationLock) {
            updated = services.accounts().assignRole(account.getId(), roleId, personId);
        }
        sendJson(exchange, 200, adminAccountView(updated));
    }

    private void setAccountLocked(HttpExchange exchange, Principal principal, String accountId, boolean locked)
            throws IOException {
        UserAccount account = services.accounts().getAccountById(accountId);
        if (account.getId().equals(principal.account.getId()))
            throw new BusinessRuleException("Không thể khóa tài khoản đang đăng nhập.");

        if (locked && account.getRoleId().equals(services.getRole(RoleType.ADMIN).getId()) && !account.isLocked()) {
            ensureAnotherActiveAdmin(account.getId());
        }

        synchronized (mutationLock) {
            if (locked) services.accounts().lockAccount(account.getId());
            else services.accounts().unlockAccount(account.getId());
        }
        sendJson(exchange, 200, adminAccountView(services.accounts().getAccountById(account.getId())));
    }

    private void ensureAnotherActiveAdmin(String excludedAccountId) {
        String adminRoleId = services.getRole(RoleType.ADMIN).getId();
        boolean anotherActiveAdmin = services.accounts().searchAccounts("").stream()
                .anyMatch(account -> !excludedAccountId.equals(account.getId())
                        && adminRoleId.equals(account.getRoleId()) && !account.isLocked());
        if (!anotherActiveAdmin)
            throw new BusinessRuleException("Cần giữ ít nhất một quản trị viên đang hoạt động.");
    }

    private Principal bindSession(HttpExchange exchange) {
        String token = cookie(exchange.getRequestHeaders(), SESSION_COOKIE);
        String accountId = sessions.resolve(token);
        if (accountId == null) throw new ApiFailure(401, "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
        UserAccount account;
        try {
            account = services.accounts().getAccountById(accountId);
        } catch (NotFoundException ex) {
            sessions.revoke(token);
            throw new ApiFailure(401, "Tài khoản của phiên đăng nhập không còn tồn tại.");
        }
        if (account.isLocked()) {
            sessions.revoke(token);
            throw new ApiFailure(401, "Tài khoản đã bị khóa.");
        }
        Role role = services.getRoles().stream().filter(item -> item.getId().equals(account.getRoleId()))
                .findFirst().orElse(null);
        if (role == null) {
            sessions.revoke(token);
            throw new ApiFailure(401, "Vai trò của tài khoản không còn hợp lệ.");
        }
        SessionContext.getInstance().signIn(account, role);
        return new Principal(account, role, token, accountView(account, role));
    }

    private Principal bindOptionalSession(HttpExchange exchange) {
        String token = cookie(exchange.getRequestHeaders(), SESSION_COOKIE);
        if (token == null || token.isBlank()) return null;
        if (sessions.resolve(token) == null) {
            clearSessionCookie(exchange.getResponseHeaders());
            return null;
        }
        return bindSession(exchange);
    }

    private void listTours(HttpExchange exchange, Principal principal) throws IOException {
        String keyword = query(exchange, "q");
        List<TourView> tours = services.tours().SearchTours(keyword).stream()
                .filter(tour -> principal != null && principal.role.getName() == RoleType.ADMIN || tour.IsBookable())
                .map(this::tourView).toList();
        sendJson(exchange, 200, tours);
    }

    private void listDepartures(HttpExchange exchange, Principal principal) throws IOException {
        List<TourDeparture> rows;
        if (principal == null || principal.role.getName() == RoleType.CUSTOMER) {
            rows = services.getDepartureQueryService().getOpenDepartures();
        } else if (principal.role.getName() == RoleType.ADMIN || principal.role.getName() == RoleType.OPERATOR) {
            rows = services.departures().getDepartures();
        } else {
            List<String> ids = services.guideAssignments().getGuideSchedule(principal.account.getPersonId()).stream()
                    .map(GuideAssignment::getDepartureId).distinct().toList();
            rows = ids.stream().map(services.getDepartureQueryService()::getDeparture).toList();
        }
        sendJson(exchange, 200, rows.stream().map(this::departureView).toList());
    }

    private List<BookingView> listBookings(Principal principal) {
        List<Booking> bookings;
        if (principal.role.getName() == RoleType.CUSTOMER) {
            bookings = services.bookings().GetBookingsByCustomer(principal.account.getPersonId());
        } else if (principal.role.getName() == RoleType.ADMIN) {
            services.adminAuthorization().ensurePermission("REPORT_VIEW");
            bookings = services.getBookingQueryService().getBookings(null);
        } else {
            throw new AuthorizationException("Vai trò hiện tại không được xem danh sách đặt chỗ.");
        }
        return bookings.stream().map(this::bookingView).toList();
    }

    private Booking createBooking(JsonObject body, Principal principal) {
        String departureId = requiredString(body, "departureId");
        JsonArray passengerArray = requiredArray(body, "passengers");
        List<BookingPassenger> passengers = new ArrayList<>();
        for (JsonElement element : passengerArray) {
            if (!element.isJsonObject()) throw new ValidationException("Mỗi hành khách phải là một đối tượng JSON.");
            JsonObject passenger = element.getAsJsonObject();
            passengers.add(new BookingPassenger(requiredString(passenger, "fullName"),
                    LocalDate.parse(requiredString(passenger, "dateOfBirth")).atStartOfDay(),
                    optionalString(passenger, "identityNo"),
                    PassengerType.valueOf(requiredString(passenger, "type").toUpperCase(Locale.ROOT)),
                    optionalString(passenger, "specialRequest")));
        }
        synchronized (mutationLock) {
            return services.bookings().CreateBooking(principal.account.getPersonId(), departureId, passengers);
        }
    }

    private void handleBookingAction(HttpExchange exchange, String method, String path, Principal principal)
            throws IOException {
        String suffix = path.substring("/api/bookings/".length());
        String[] parts = suffix.split("/");
        if (parts.length != 2) throw new ApiFailure(404, "Không tìm thấy thao tác đặt chỗ.");
        String bookingId = decode(parts[0]);
        requireRole(principal, RoleType.CUSTOMER);
        Booking booking = services.bookings().GetBooking(bookingId);
        if (!principal.account.getPersonId().equals(booking.getCustomerId()))
            throw new AuthorizationException("Bạn không được phép thao tác trên đặt chỗ này.");
        if (!"POST".equals(method)) throw new ApiFailure(405, "Phương thức HTTP không được hỗ trợ.");

        if ("deposit".equals(parts[1]) || "payments".equals(parts[1])) {
            JsonObject body = readBody(exchange);
            PaymentMethod paymentMethod = PaymentMethod.valueOf(requiredString(body, "method").toUpperCase(Locale.ROOT));
            java.math.BigDecimal amount = requiredDecimal(body, "amount");
            synchronized (mutationLock) {
                Booking updated = services.bookings().GetBooking(bookingId);
                java.math.BigDecimal paidBefore = services.getPaymentQueryService().getPaidAmount(bookingId);
                if ("deposit".equals(parts[1]) || paidBefore.compareTo(updated.getDepositRequired()) < 0) {
                    services.payments().RecordDeposit(bookingId, amount, paymentMethod);
                } else {
                    services.payments().RecordAdditionalPayment(bookingId, amount, paymentMethod);
                }
                if (updated.getStatus() == TourSystem.Domain.Enums.BookingStatus.PENDING
                        && services.getPaymentQueryService().getPaidAmount(bookingId)
                        .compareTo(updated.getDepositRequired()) >= 0) {
                    services.bookings().ConfirmBooking(bookingId);
                }
                sendJson(exchange, 200, bookingView(services.bookings().GetBooking(bookingId)));
            }
            return;
        }
        if ("cancel".equals(parts[1])) {
            String reason = optionalString(readBody(exchange), "reason");
            if (reason == null || reason.isBlank()) reason = "Khách hàng yêu cầu hủy";
            synchronized (mutationLock) {
                Booking current = services.bookings().GetBooking(bookingId);
                if (current.getStatus() != TourSystem.Domain.Enums.BookingStatus.PENDING
                        && current.getStatus() != TourSystem.Domain.Enums.BookingStatus.CONFIRMED)
                    throw new BusinessRuleException("Chỉ có thể hủy đặt chỗ đang chờ hoặc đã xác nhận.");
                TourDeparture departure = services.getDepartureQueryService().getDeparture(current.getDepartureId());
                java.math.BigDecimal refund = services.payments().ProcessRefund(bookingId,
                        LocalDateTime.now(), departure.getStartDate().atStartOfDay());
                services.bookings().CancelBooking(bookingId, principal.account.getPersonId(), reason);
                sendJson(exchange, 200, new CancelResult(bookingView(services.bookings().GetBooking(bookingId)), refund));
            }
            return;
        }
        throw new ApiFailure(404, "Không tìm thấy thao tác đặt chỗ.");
    }

    private List<PlanView> listPlans() {
        return services.departures().getDepartures().stream().map(departure -> {
            OperationPlan plan = services.operationPlans().getPlanByDeparture(departure.getId());
            return plan == null ? null : planView(plan);
        }).filter(java.util.Objects::nonNull).toList();
    }

    private ResourceCatalog resourceCatalog() {
        return new ResourceCatalog(
                services.guides().searchGuides("").stream().map(this::guideView).toList(),
                services.vehicles().getVehiclesByType(null).stream().map(this::vehicleView).toList(),
                services.partners().searchPartners("").stream().map(this::partnerView).toList(),
                services.serviceCatalog().searchServices("").stream().map(this::serviceView).toList());
    }

    private List<IncidentView> listIncidents(Principal principal) {
        if (principal.role.getName() == RoleType.GUIDE) {
            return services.incidents().getMyIncidents(principal.account.getPersonId()).stream()
                    .map(this::incidentView).toList();
        }
        requireAnyRole(principal, RoleType.ADMIN, RoleType.OPERATOR);
        return services.departures().getDepartures().stream()
                .flatMap(departure -> services.incidents().getIncidents(departure.getId()).stream())
                .map(this::incidentView).toList();
    }

    private List<ProgressView> listGuideProgress(Principal principal) {
        requireRole(principal, RoleType.GUIDE);
        return services.guideAssignments().getGuideSchedule(principal.account.getPersonId()).stream()
                .flatMap(assignment -> services.tourProgress().getProgressLogs(assignment.getDepartureId()).stream())
                .map(this::progressView).toList();
    }

    private void handleDepartureWorkflow(HttpExchange exchange, String path) throws IOException {
        String prefix = "/api/departures/";
        String id = decode(path.substring(prefix.length(), path.length() - "/workflow".length()));
        JsonObject body = readBody(exchange);
        String action = requiredString(body, "action").toLowerCase(Locale.ROOT);
        synchronized (mutationLock) {
            switch (action) {
                case "ready" -> services.departureWorkflow().markDepartureReady(id);
                case "start" -> services.departureWorkflow().startDeparture(id);
                case "complete" -> services.departureWorkflow().completeDeparture(id);
                case "cancel" -> services.departureWorkflow().changeDepartureStatus(id, DepartureStatus.CANCELLED,
                        optionalString(body, "reason") == null ? "Hủy bởi điều hành" : optionalString(body, "reason"));
                case "postpone" -> services.departureWorkflow().postponeDeparture(id,
                        LocalDate.parse(requiredString(body, "startDate")),
                        LocalDate.parse(requiredString(body, "endDate")), requiredString(body, "reason"));
                case "reschedule" -> services.departureWorkflow().reschedulePostponedDeparture(id);
                default -> throw new ValidationException("Thao tác chuyến đi không hợp lệ.");
            }
        }
        sendJson(exchange, 200, departureView(services.getDepartureQueryService().getDeparture(id)));
    }

    private DashboardView dashboard(Principal principal) {
        List<Tour> bookableTours = services.tours().SearchTours("").stream().filter(Tour::IsBookable).toList();
        List<TourDeparture> departures;
        List<Booking> bookings;
        List<Booking> aggregateBookings;
        int bookingCount;
        int progressCount = 0;
        if (principal.role.getName() == RoleType.CUSTOMER) {
            departures = services.getDepartureQueryService().getOpenDepartures();
            bookings = services.bookings().GetBookingsByCustomer(principal.account.getPersonId());
            aggregateBookings = bookings;
            bookingCount = bookings.size();
        } else if (principal.role.getName() == RoleType.GUIDE) {
            List<String> assignedDepartureIds = services.guideAssignments().getGuideSchedule(principal.account.getPersonId()).stream()
                    .map(GuideAssignment::getDepartureId).distinct().toList();
            departures = assignedDepartureIds.stream().map(services.getDepartureQueryService()::getDeparture).toList();
            bookings = List.of();
            aggregateBookings = services.getBookingQueryService().getBookings(null).stream()
                    .filter(booking -> assignedDepartureIds.contains(booking.getDepartureId())).toList();
            bookingCount = aggregateBookings.size();
            progressCount = assignedDepartureIds.stream()
                    .mapToInt(id -> services.tourProgress().getProgressLogs(id).size()).sum();
        } else {
            departures = services.departures().getDepartures();
            List<Booking> allBookings = services.getBookingQueryService().getBookings(null);
            aggregateBookings = allBookings;
            bookingCount = allBookings.size();
            bookings = principal.role.getName() == RoleType.ADMIN ? allBookings : List.of();
        }
        List<DepartureView> upcoming = departures.stream()
                .filter(departure -> !departure.getStartDate().isBefore(LocalDate.now()))
                .sorted(java.util.Comparator.comparing(TourDeparture::getStartDate))
                .limit(4).map(this::departureView).toList();
        java.math.BigDecimal revenue = aggregateBookings.stream()
                .map(booking -> services.getPaymentQueryService().getPaidAmount(booking.getId()))
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        return new DashboardView(principal.user, bookableTours.size(), departures.size(), bookingCount, progressCount,
                revenue, upcoming, bookings.stream().sorted(java.util.Comparator.comparing(Booking::getCreatedAt).reversed())
                .limit(6).map(this::bookingView).toList());
    }

    private ReportSummary reportSummary() {
        List<Booking> bookings = services.getBookingQueryService().getBookings(null);
        java.math.BigDecimal revenue = bookings.stream()
                .map(booking -> services.getPaymentQueryService().getPaidAmount(booking.getId()))
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        return new ReportSummary(bookings.size(), revenue, services.departures().getDepartures().size(),
                bookings.stream().filter(booking -> "CONFIRMED".equals(booking.getStatus().name())).count());
    }

    private BookingView bookingView(Booking booking) {
        TourDeparture departure = services.getDepartureQueryService().getDeparture(booking.getDepartureId());
        Tour tour = services.tours().SearchTours("").stream()
                .filter(candidate -> candidate.getId().equals(departure.getTourId())).findFirst().orElse(null);
        java.math.BigDecimal paid = services.getPaymentQueryService().getPaidAmount(booking.getId());
        return new BookingView(booking.getId(), booking.getBookingCode(), booking.getCustomerId(),
                booking.getDepartureId(), tour == null ? "Tour đã lưu trữ" : tour.getName(),
                departure.getStartDate(), departure.getEndDate(), booking.getPassengers().size(),
                booking.getTotalAmount(), booking.getDepositRequired(), paid,
                services.payments().GetAmountDue(booking.getId()),
                booking.getStatus().name(), booking.getSeatHoldExpiresAt(),
                booking.getPassengers().stream().map(this::passengerView).toList());
    }

    private TourView tourView(Tour tour) {
        return new TourView(tour.getId(), tour.getTourCode(), tour.getName(), tour.getDescription(),
                tour.getDurationDays(), tour.getBasePrice(), tour.getMaxCapacity(), tour.getStatus().name(),
                tour.getDestinationIds(), tour.getItinerary().stream().map(this::itineraryView).toList());
    }

    private DepartureView departureView(TourDeparture departure) {
        Tour tour = services.tours().SearchTours("").stream()
                .filter(candidate -> candidate.getId().equals(departure.getTourId())).findFirst().orElse(null);
        int available = services.getDepartureQueryService().getAvailableSeats(departure.getId());
        return new DepartureView(departure.getId(), departure.getTourId(), tour == null ? "Tour đã lưu trữ" : tour.getName(),
                departure.getStartDate(), departure.getEndDate(), departure.getCapacity(), available,
                departure.getMinParticipants(), departure.getStatus().name(),
                services.getDepartureQueryService().isOpenForBooking(departure.getId()));
    }

    private DestinationView destinationView(Destination destination) {
        return new DestinationView(destination.getId(), destination.getName(), destination.getCountry(),
                destination.getRegion(), destination.getDescription(), destination.IsActive());
    }

    private PlanView planView(OperationPlan plan) {
        return new PlanView(plan.getId(), plan.getDepartureId(), plan.getTotalTravelers(), plan.getEstimatedCost(), plan.getStatus().name(),
                plan.getRequirements().stream().map(this::requirementView).toList());
    }

    private RequirementView requirementView(ResourceRequirement requirement) {
        return new RequirementView(requirement.getType().name(), requirement.getQuantity(), requirement.getDescription(),
                requirement.getEstimatedCost(), requirement.isMandatory());
    }

    private GuideView guideView(TourGuide guide) {
        return new GuideView(guide.getId(), guide.getFullName(), guide.getPhone(), guide.getEmail(),
                guide.getStatus().name(), guide.getLanguages(), guide.getSpecialties());
    }

    private VehicleView vehicleView(Vehicle vehicle) {
        return new VehicleView(vehicle.getId(), vehicle.getPlateNo(), vehicle.getVehicleType().name(),
                vehicle.getPassengerSeats(), vehicle.getStatus().name());
    }

    private PartnerView partnerView(Partner partner) {
        return new PartnerView(partner.getId(), partner.getName(), partner.getContactPerson(), partner.getPhone(),
                partner.getEmail(), partner.getStatus().name());
    }

    private ServiceView serviceView(TravelService service) {
        String type = service instanceof TourSystem.Domain.ModuleB.LodgingService ? "LODGING"
                : service instanceof TourSystem.Domain.ModuleB.MealService ? "MEAL" : "TRANSPORT";
        return new ServiceView(service.getId(), service.getName(), service.getDescription(), type,
                service.getPartnerId(), service.getUnitPrice(), service.isAvailable());
    }

    private IncidentView incidentView(TourIncident incident) {
        return new IncidentView(incident.getId(), incident.getDepartureId(), incident.getReportedByGuideId(),
                incident.getSeverity().name(), incident.getStatus().name(), incident.getDescription(), incident.getCreatedAt());
    }

    private ProgressView progressView(TourProgressLog log) {
        return new ProgressView(log.getId(), log.getDepartureId(), log.getGuideId(), log.getDescription(),
                log.getStatusSnapshot().name(), log.getRecordedAt());
    }

    private PassengerView passengerView(BookingPassenger passenger) {
        return new PassengerView(passenger.getId(), passenger.getFullName(), passenger.getDateOfBirth(),
                passenger.getIdentityNo(), passenger.getType().name(), passenger.getSpecialRequest());
    }

    private ItineraryView itineraryView(ItineraryDay day) {
        return new ItineraryView(day.getDayNo(), day.getTitle(), day.getActivities(), day.getAccommodation());
    }

    private UserView accountView(UserAccount account) {
        Role role = services.getRoles().stream().filter(item -> item.getId().equals(account.getRoleId()))
                .findFirst().orElse(null);
        return accountView(account, role);
    }

    private UserView accountView(UserAccount account, Role role) {
        List<String> permissions = role == null ? List.of() : role.getPermissions().stream().map(Permission::getCode).toList();
        return new UserView(account.getId(), account.getUsername(), account.getEmail(), account.getPersonId(),
                role == null ? "" : role.getName().name(), role == null ? "" : roleLabel(role.getName()), permissions);
    }

    private AdminAccountView adminAccountView(UserAccount account) {
        Role role = services.getRoles().stream().filter(item -> item.getId().equals(account.getRoleId()))
                .findFirst().orElse(null);
        return new AdminAccountView(account.getId(), account.getUsername(), account.getEmail(), account.getPersonId(),
                account.getRoleId(), role == null ? "" : role.getName().name(),
                role == null ? "" : roleLabel(role.getName()), account.isLocked() ? "LOCKED" : "ACTIVE",
                account.getLastLoginAt());
    }

    private static String roleLabel(RoleType role) {
        return switch (role) {
            case CUSTOMER -> "Khách hàng";
            case ADMIN -> "Quản trị viên";
            case OPERATOR -> "Điều hành viên";
            case GUIDE -> "Hướng dẫn viên";
        };
    }

    private void serveStatic(HttpExchange exchange, String requestPath) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod()) && !"HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, new ErrorDto("Chỉ hỗ trợ GET cho tài nguyên frontend."));
            return;
        }
        String relative = "/".equals(requestPath) ? "index.html" : requestPath.substring(1);
        Path file = webRoot.resolve(relative).normalize();
        if (!file.startsWith(webRoot) || !Files.isRegularFile(file)) {
            sendText(exchange, 404, "Không tìm thấy trang.", "text/plain; charset=utf-8");
            return;
        }
        String type = contentType(file);
        byte[] bytes = Files.readAllBytes(file);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", type);
        headers.set("Cache-Control", "no-store");
        if ("HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
        } else {
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    private JsonObject readBody(HttpExchange exchange) throws IOException {
        try (InputStream input = exchange.getRequestBody()) {
            byte[] bytes = input.readNBytes(MAX_BODY_BYTES + 1);
            if (bytes.length > MAX_BODY_BYTES) throw new ApiFailure(413, "Dữ liệu gửi lên quá lớn.");
            if (bytes.length == 0) return new JsonObject();
            JsonElement parsed = com.google.gson.JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) throw new ApiFailure(400, "Nội dung gửi lên phải là JSON object.");
            return parsed.getAsJsonObject();
        }
    }

    private String query(HttpExchange exchange, String key) {
        String raw = exchange.getRequestURI().getRawQuery();
        if (raw == null || raw.isBlank()) return "";
        for (String pair : raw.split("&")) {
            String[] item = pair.split("=", 2);
            if (decode(item[0]).equals(key)) return item.length == 1 ? "" : decode(item[1]);
        }
        return "";
    }

    private static String requiredString(JsonObject object, String key) {
        String value = optionalString(object, key);
        if (value == null || value.isBlank()) throw new ValidationException("Trường " + key + " không được để trống.");
        return value.trim();
    }

    private static String optionalString(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value == null || value.isJsonNull() ? null : value.getAsString();
    }

    private static int requiredInt(JsonObject object, String key) {
        try { return object.get(key).getAsInt(); }
        catch (RuntimeException ex) { throw new ValidationException("Trường " + key + " phải là số nguyên."); }
    }

    private static int optionalInt(JsonObject object, String key, int fallback) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) return fallback;
        try { return value.getAsInt(); }
        catch (RuntimeException ex) { throw new ValidationException("Trường " + key + " phải là số nguyên."); }
    }

    private static java.math.BigDecimal requiredDecimal(JsonObject object, String key) {
        try { return object.get(key).getAsBigDecimal(); }
        catch (RuntimeException ex) { throw new ValidationException("Trường " + key + " phải là số."); }
    }

    private static JsonArray requiredArray(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonArray()) throw new ValidationException("Trường " + key + " phải là danh sách.");
        return value.getAsJsonArray();
    }

    private static LocalDateTime optionalDate(JsonObject object, String key) {
        String value = optionalString(object, key);
        if (value == null || value.isBlank()) return null;
        return LocalDate.parse(value).atStartOfDay();
    }

    private static String cookie(Headers headers, String name) {
        List<String> cookies = headers.get("Cookie");
        if (cookies == null) return null;
        for (String header : cookies) {
            for (String part : header.split(";")) {
                String[] pair = part.trim().split("=", 2);
                if (pair.length == 2 && name.equals(pair[0])) return pair[1];
            }
        }
        return null;
    }

    private static void setSessionCookie(HttpExchange exchange, String token) {
        Headers headers = exchange.getResponseHeaders();
        String secure = exchange instanceof HttpsExchange || Boolean.getBoolean("tour.web.secureCookies") ? "; Secure" : "";
        headers.add("Set-Cookie", SESSION_COOKIE + "=" + token + "; Path=/; Max-Age=28800; HttpOnly; SameSite=Strict" + secure);
    }

    private static void clearSessionCookie(Headers headers) {
        headers.add("Set-Cookie", SESSION_COOKIE + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
    }

    private static void securityHeaders(Headers headers) {
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("X-Frame-Options", "DENY");
        headers.set("Referrer-Policy", "same-origin");
        headers.set("Content-Security-Policy", "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'");
    }

    private void sendJson(HttpExchange exchange, int status, Object value) {
        try {
            byte[] bytes = gson.toJson(value).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        } catch (IOException ignored) {
            exchange.close();
        }
    }

    private static void sendText(HttpExchange exchange, int status, String value, String contentType) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static String contentType(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "text/javascript; charset=utf-8";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".png")) return "image/png";
        return "application/octet-stream";
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static void requireRole(Principal principal, RoleType expected) {
        if (principal == null || principal.role.getName() != expected)
            throw new AuthorizationException("Chức năng này không dành cho vai trò hiện tại.");
    }

    private static void requireAnyRole(Principal principal, RoleType... roles) {
        if (principal == null) throw new AuthorizationException("Bạn cần đăng nhập để thực hiện thao tác này.");
        for (RoleType role : roles) if (principal.role.getName() == role) return;
        throw new AuthorizationException("Chức năng này không dành cho vai trò hiện tại.");
    }

    private static String safeMessage(Throwable error) {
        return error.getMessage() == null || error.getMessage().isBlank() ? "Dữ liệu gửi lên không hợp lệ." : error.getMessage();
    }

    private record Principal(UserAccount account, Role role, String sessionToken, UserView user) {}
    private record UserView(String id, String username, String email, String personId, String role, String roleLabel,
                            List<String> permissions) {}
    private record AdminAccountView(String id, String username, String email, String personId, String roleId,
                                    String role, String roleLabel, String status, java.time.LocalDateTime lastLoginAt) {}
    private record RoleView(String id, String name, String label, List<String> permissions) {}
    private record AuthResponse(UserView user) {}
    private record ErrorDto(String message) {}
    private record SetupStatus(boolean requiresAdminSetup, int passwordMinLength) {}
    private record TourView(String id, String code, String name, String description, int durationDays,
                            java.math.BigDecimal basePrice, int maxCapacity, String status,
                            List<String> destinationIds, List<ItineraryView> itinerary) {}
    private record ItineraryView(int dayNo, String title, String description, String accommodation) {}
    private record DestinationView(String id, String name, String country, String region, String description,
                                  boolean active) {}
    private record DepartureView(String id, String tourId, String tourName, LocalDate startDate, LocalDate endDate,
                                 int capacity, int availableSeats, int minParticipants, String status,
                                 boolean openForBooking) {}
    private record PassengerView(String id, String fullName, LocalDateTime dateOfBirth, String identityNo,
                                 String type, String specialRequest) {}
    private record BookingView(String id, String code, String customerId, String departureId, String tourName,
                               LocalDate startDate, LocalDate endDate, int passengerCount,
                               java.math.BigDecimal totalAmount, java.math.BigDecimal depositRequired,
                               java.math.BigDecimal amountPaid, java.math.BigDecimal amountDue, String status,
                               LocalDateTime seatHoldExpiresAt, List<PassengerView> passengers) {}
    private record CancelResult(BookingView booking, java.math.BigDecimal refundedAmount) {}
    private record PlanView(String id, String departureId, int totalTravelers, java.math.BigDecimal estimatedCost, String status,
                            List<RequirementView> requirements) {}
    private record RequirementView(String type, int quantity, String description,
                                  java.math.BigDecimal estimatedCost, boolean mandatory) {}
    private record GuideView(String id, String name, String phone, String email, String status,
                             List<String> languages, List<String> specialties) {}
    private record VehicleView(String id, String plateNumber, String type, int passengerSeats, String status) {}
    private record PartnerView(String id, String name, String contactPerson, String phone, String email,
                               String status) {}
    private record ServiceView(String id, String name, String description, String type, String partnerId,
                               java.math.BigDecimal price, boolean available) {}
    private record ResourceCatalog(List<GuideView> guides, List<VehicleView> vehicles, List<PartnerView> partners,
                                   List<ServiceView> services) {}
    private record AssignmentView(String id, String departureId, String resourceId, String status) {}
    private record IncidentView(String id, String departureId, String guideId, String severity, String status,
                                String description, LocalDateTime createdAt) {}
    private record ProgressView(String id, String departureId, String guideId, String note, String status,
                                LocalDateTime createdAt) {}
    private record DashboardView(UserView user, int activeTourCount, int departureCount, int bookingCount, int progressCount,
                                 java.math.BigDecimal paidAmount, List<DepartureView> upcomingDepartures,
                                 List<BookingView> recentBookings) {}
    private record ReportSummary(long bookingCount, java.math.BigDecimal paidAmount, int departureCount,
                                 long confirmedBookingCount) {}

    private static final class ApiFailure extends RuntimeException {
        private final int status;
        private ApiFailure(int status, String message) { super(message); this.status = status; }
    }

    private static final class SessionRegistry {
        private final ConcurrentHashMap<String, SessionTicket> tickets = new ConcurrentHashMap<>();
        private final SecureRandom random = new SecureRandom();

        private String create(String accountId) {
            byte[] secret = new byte[32];
            random.nextBytes(secret);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
            tickets.put(token, new SessionTicket(accountId, Instant.now().plus(SESSION_LIFETIME)));
            if (tickets.size() > 10_000) {
                Instant now = Instant.now();
                tickets.entrySet().removeIf(entry -> !entry.getValue().expiresAt.isAfter(now));
            }
            return token;
        }

        private String resolve(String token) {
            if (token == null) return null;
            SessionTicket ticket = tickets.get(token);
            if (ticket == null) return null;
            if (!ticket.expiresAt.isAfter(Instant.now())) {
                tickets.remove(token, ticket);
                return null;
            }
            return ticket.accountId;
        }

        private void revoke(String token) { if (token != null) tickets.remove(token); }
    }

    private record SessionTicket(String accountId, Instant expiresAt) {}
}
