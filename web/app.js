const roleLabels = {
  CUSTOMER: 'Khách hàng', ADMIN: 'Quản trị viên', OPERATOR: 'Điều hành viên', GUIDE: 'Hướng dẫn viên'
};

const navigationByRole = {
  ADMIN: [
    { heading: 'TỔNG QUAN' }, { key: 'overview', label: 'Tổng quan', icon: '◫' },
    { heading: 'QUẢN LÝ' }, { key: 'tours', label: 'Tour du lịch', icon: '◇' },
    { key: 'destinations', label: 'Điểm đến', icon: '⌖' }, { key: 'bookings', label: 'Đặt chỗ', icon: '▤' },
    { key: 'departures', label: 'Chuyến khởi hành', icon: '⇢' }, { key: 'accounts', label: 'Tài khoản', icon: '♙' },
    { key: 'reports', label: 'Báo cáo', icon: '▥' }
  ],
  OPERATOR: [
    { heading: 'ĐIỀU HÀNH TOUR' }, { key: 'overview', label: 'Tổng quan', icon: '◫' },
    { key: 'departures', label: 'Chuyến khởi hành', icon: '⇢' }, { key: 'plans', label: 'Kế hoạch vận hành', icon: '▤' },
    { key: 'resources', label: 'Hướng dẫn & phương tiện', icon: '♙' }, { key: 'incidents', label: 'Sự cố tour', icon: '⚑' }
  ],
  GUIDE: [
    { heading: 'CHUYẾN ĐI CỦA TÔI' }, { key: 'overview', label: 'Tổng quan', icon: '◫' },
    { key: 'departures', label: 'Lịch phân công', icon: '⇢' }, { key: 'progress', label: 'Tiến độ tour', icon: '▤' },
    { key: 'incidents', label: 'Báo cáo sự cố', icon: '⚑' }
  ],
  CUSTOMER: [
    { heading: 'KHÁM PHÁ & ĐẶT CHỖ' }, { key: 'overview', label: 'Tổng quan', icon: '◫' },
    { key: 'tours', label: 'Khám phá tour', icon: '◇' }, { key: 'bookings', label: 'Đặt chỗ của tôi', icon: '▤' }
  ]
};

const pageMeta = {
  tours: ['Danh sách tour', 'Khám phá chương trình và thông tin các chuyến khởi hành.'],
  destinations: ['Điểm đến', 'Các điểm đến đang được quản lý trong danh mục tour.'],
  bookings: ['Đặt chỗ', 'Theo dõi đặt chỗ và tình trạng thanh toán.'],
  departures: ['Chuyến khởi hành', 'Theo dõi lịch trình, số chỗ và trạng thái điều hành.'],
  plans: ['Kế hoạch vận hành', 'Chuẩn bị nhân sự, phương tiện và dịch vụ cho chuyến đi.'],
  resources: ['Nguồn lực & dịch vụ', 'Danh sách hướng dẫn viên, phương tiện, đối tác và dịch vụ.'],
  progress: ['Tiến độ tour', 'Nhật ký hành trình do bạn ghi nhận.'],
  incidents: ['Sự cố tour', 'Ghi nhận và theo dõi việc xử lý sự cố.'],
  accounts: ['Tài khoản người dùng', 'Quản lý tài khoản và vai trò truy cập.'],
  reports: ['Báo cáo & thống kê', 'Số liệu được tổng hợp từ dữ liệu hiện có trong hệ thống.']
};

const state = { user: null, page: 'overview', renderId: 0, toastTimer: null };
const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, (character) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  })[character]);
}

async function api(path, options = {}) {
  const headers = new Headers(options.headers || {});
  if (options.body !== undefined && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json');
  let response;
  try {
    response = await fetch(`/api${path}`, { ...options, headers, credentials: 'same-origin' });
  } catch {
    throw new Error('Không kết nối được máy chủ. Hãy chạy .\\run-web.ps1 từ thư mục dự án.');
  }
  const contentType = response.headers.get('content-type') || '';
  const body = contentType.includes('application/json') ? await response.json() : null;
  if (!response.ok) {
    if (response.status === 401 && state.user) {
      state.user = null;
      showAuth('login');
    }
    throw new Error(body?.message || `Yêu cầu thất bại (${response.status}).`);
  }
  return body;
}

function formatMoney(amount) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 })
    .format(Number(amount || 0));
}

function formatDate(value) {
  if (!value) return '—';
  const parts = String(value).slice(0, 10).split('-');
  return parts.length === 3 ? `${parts[2]}/${parts[1]}/${parts[0]}` : escapeHtml(value);
}

function showAuth(view, message = '', isSuccess = false) {
  $('#appShell').hidden = true;
  $('#authScreen').hidden = false;
  $('#authMessage').hidden = !message;
  $('#authMessage').textContent = message;
  $('#authMessage').classList.toggle('success', isSuccess);
  const views = { login: $('#loginForm'), register: $('#registerForm'), setup: $('#setupForm') };
  Object.entries(views).forEach(([name, form]) => { form.hidden = name !== view; });
  const copy = {
    login: ['KHÔNG GIAN LÀM VIỆC', 'Chào mừng trở lại', 'Đăng nhập để tiếp tục quản lý hành trình của bạn.'],
    register: ['TÀI KHOẢN KHÁCH HÀNG', 'Tạo tài khoản mới', 'Đăng ký để đặt chỗ và theo dõi chuyến đi của bạn.'],
    setup: ['THIẾT LẬP LẦN ĐẦU', 'Tạo quản trị viên', 'Tạo tài khoản quản trị đầu tiên để bắt đầu sử dụng hệ thống.']
  }[view];
  $('#authKicker').textContent = copy[0];
  $('#authTitle').textContent = copy[1];
  $('#authDescription').textContent = copy[2];
  if (view === 'setup') api('/setup/status').then((data) => {
    $('#setupHint').textContent = `Mật khẩu cần có ít nhất ${data.passwordMinLength} ký tự, gồm chữ và số.`;
  }).catch(() => {});
}

function showApp(user) {
  state.user = user;
  state.page = 'overview';
  $('#authScreen').hidden = true;
  $('#appShell').hidden = false;
  const label = roleLabels[user.role] || user.roleLabel || user.role;
  $('#roleSummary').textContent = label;
  $('#profileRole').textContent = label;
  $('#profileName').textContent = user.username;
  const initials = (user.username || 'TF').slice(0, 2).toUpperCase();
  $$('.top-avatar, .profile-row .avatar').forEach((avatar) => {
    avatar.textContent = initials;
    avatar.setAttribute('aria-label', user.username);
  });
  renderApp();
}

function showToast(message, isError = false) {
  const toast = $('#toast');
  // Thông báo trong hộp thoại phải nằm trên lớp nền mờ của showModal().
  const parent = document.querySelector('dialog[open]') || document.body;
  if (toast.parentElement !== parent) parent.append(toast);
  toast.textContent = message;
  toast.classList.toggle('error', isError);
  toast.classList.add('show');
  window.clearTimeout(state.toastTimer);
  state.toastTimer = window.setTimeout(() => toast.classList.remove('show'), 3500);
}

function renderNavigation() {
  const items = navigationByRole[state.user.role] || navigationByRole.CUSTOMER;
  $('#navigation').innerHTML = items.map((item) => {
    if (item.heading) return `<div class="nav-heading">${escapeHtml(item.heading)}</div>`;
    return `<a class="nav-item ${state.page === item.key ? 'active' : ''}" href="#${item.key}" data-page="${item.key}">
      <span class="nav-icon" aria-hidden="true">${item.icon}</span><span>${escapeHtml(item.label)}</span></a>`;
  }).join('');
  $$('[data-page]', $('#navigation')).forEach((link) => link.addEventListener('click', (event) => {
    event.preventDefault();
    navigate(link.dataset.page);
  }));
}

function navigate(page) {
  state.page = page;
  $('#globalSearch').value = '';
  $('#sidebar').classList.remove('open');
  renderApp();
}

function renderHeading(title, subtitle, actionLabel = '', action = '') {
  return `<div class="page-heading"><div><h1>${escapeHtml(title)}</h1><p>${escapeHtml(subtitle)}</p></div>
    <div class="heading-actions">${actionLabel ? `<button class="button button-primary" data-page-action="${escapeHtml(action)}"><span class="plus">+</span>${escapeHtml(actionLabel)}</button>` : ''}</div></div>`;
}

function renderMetric(label, value, note, icon) {
  return `<article class="metric-card"><div class="metric-top"><span>${escapeHtml(label)}</span><span class="metric-icon" aria-hidden="true">${icon}</span></div>
    <div class="metric-value">${escapeHtml(value)}</div><div class="metric-foot">${escapeHtml(note)}</div></article>`;
}

function statusBadge(status) {
  const normalized = String(status || '').toLocaleLowerCase('vi');
  let type = 'neutral';
  if (/(confirmed|completed|ready|active|resolved|final|sẵn sàng|hoàn tất|hoạt động|đã giải quyết)/.test(normalized)) type = 'success';
  else if (/(pending|planning|scheduled|reported|investigating|draft|đang|chờ|chuẩn bị)/.test(normalized)) type = 'pending';
  else if (/(cancel|locked|critical|hủy|khóa)/.test(normalized)) type = 'cancelled';
  return `<span class="status status-${type}">${escapeHtml(status || '—')}</span>`;
}

function renderTable(title, subtitle, columns, rows, rowRenderer) {
  if (!rows.length) return `<section class="table-panel"><div class="table-panel-heading"><div><h2>${escapeHtml(title)}</h2><p>${escapeHtml(subtitle)}</p></div></div><div class="empty-state">Chưa có dữ liệu để hiển thị.</div></section>`;
  return `<section class="table-panel"><div class="table-panel-heading"><div><h2>${escapeHtml(title)}</h2><p>${escapeHtml(subtitle)}</p></div><span class="table-count">${rows.length} mục</span></div>
    <div class="table-scroll"><table><thead><tr>${columns.map((column) => `<th>${escapeHtml(column)}</th>`).join('')}</tr></thead><tbody>${rows.map(rowRenderer).join('')}</tbody></table></div></section>`;
}

function row(cells) { return `<tr>${cells.map((cell) => `<td>${cell ?? '—'}</td>`).join('')}</tr>`; }

async function renderDashboard() {
  const data = await api('/dashboard');
  const role = state.user.role;
  const heading = role === 'CUSTOMER' ? `Xin chào, ${state.user.username}` : `Tổng quan ${roleLabels[role]?.toLowerCase() || 'hệ thống'}`;
  let metrics;
  if (role === 'CUSTOMER') {
    metrics = [renderMetric('Tour đang mở bán', data.activeTourCount, 'Có thể đặt chỗ trực tuyến', '◇'),
      renderMetric('Chuyến sắp tới', data.departureCount, 'Theo lịch khởi hành hiện có', '⇢'),
      renderMetric('Đặt chỗ của tôi', data.bookingCount, 'Tất cả trạng thái đặt chỗ', '▤'),
      renderMetric('Đã thanh toán', formatMoney(data.paidAmount), 'Tổng giao dịch thành công', '₫')];
  } else if (role === 'GUIDE') {
    metrics = [renderMetric('Chuyến được phân công', data.departureCount, 'Theo lịch hướng dẫn viên', '⇢'),
      renderMetric('Tour đang mở bán', data.activeTourCount, 'Danh mục hệ thống', '◇'),
      renderMetric('Nhật ký của tôi', data.progressCount, 'Theo lịch phân công', '▤'),
      renderMetric('Đã thanh toán', formatMoney(data.paidAmount), 'Chỉ số hệ thống', '₫')];
  } else {
    metrics = [renderMetric('Tour đang mở bán', data.activeTourCount, 'Danh mục tour hiện tại', '◇'),
      renderMetric('Chuyến khởi hành', data.departureCount, 'Tất cả chuyến trong hệ thống', '⇢'),
      renderMetric(role === 'ADMIN' ? 'Tổng đặt chỗ' : 'Đặt chỗ đang giữ', data.bookingCount, 'Dữ liệu cập nhật trực tiếp', '▤'),
      renderMetric('Đã thanh toán', formatMoney(data.paidAmount), role === 'ADMIN' ? 'Giao dịch thành công' : 'Tổng hợp hệ thống', '₫')];
  }
  const upcomingRows = data.upcomingDepartures.map((item) => row([
    escapeHtml(item.tourName), `${formatDate(item.startDate)} – ${formatDate(item.endDate)}`,
    `${item.availableSeats} / ${item.capacity}`, statusBadge(item.status)
  ])).join('');
  const upcoming = `<section class="panel dashboard-panel"><div class="panel-heading"><div><h2>Chuyến khởi hành sắp tới</h2><p>Dữ liệu lịch khởi hành từ backend</p></div><button class="text-link" data-page="departures">Xem danh sách →</button></div>
    ${data.upcomingDepartures.length ? `<div class="table-scroll"><table><thead><tr><th>Tour</th><th>Thời gian</th><th>Chỗ trống</th><th>Trạng thái</th></tr></thead><tbody>${upcomingRows}</tbody></table></div>` : '<div class="empty-state">Chưa có chuyến khởi hành sắp tới.</div>'}</section>`;
  let recent = '';
  if (role === 'ADMIN' || role === 'CUSTOMER') {
    const bookingRows = data.recentBookings.map((booking) => row([
      escapeHtml(booking.code), escapeHtml(booking.tourName), formatDate(booking.startDate),
      formatMoney(booking.totalAmount), statusBadge(booking.status)
    ])).join('');
    recent = `<section class="table-panel"><div class="table-panel-heading"><div><h2>${role === 'CUSTOMER' ? 'Đặt chỗ gần đây' : 'Đặt chỗ mới nhất'}</h2><p>Các bản ghi đã lưu trong hệ thống</p></div><button class="text-link" data-page="bookings">Xem tất cả →</button></div>
      ${data.recentBookings.length ? `<div class="table-scroll"><table><thead><tr><th>Mã đặt chỗ</th><th>Tour</th><th>Khởi hành</th><th>Tổng tiền</th><th>Trạng thái</th></tr></thead><tbody>${bookingRows}</tbody></table></div>` : '<div class="empty-state">Chưa có đặt chỗ.</div>'}</section>`;
  }
  return `${renderHeading(heading, 'Số liệu được đọc trực tiếp từ các service nghiệp vụ Java.')}
    <div class="metrics-grid">${metrics.join('')}</div><div class="dashboard-grid one-column">${upcoming}</div>${recent}`;
}

async function renderTours() {
  const tours = await api('/tours');
  const isCustomer = state.user.role === 'CUSTOMER';
  const columns = ['Mã tour', 'Tên tour', 'Thời lượng', 'Giá từ', 'Sức chứa', 'Trạng thái', ''];
  return `${renderHeading(...pageMeta.tours, state.user.role === 'ADMIN' ? 'Thêm tour' : '', 'create-tour')}
    ${renderTable('Danh mục tour', `${tours.length} tour trong dữ liệu hệ thống`, columns, tours, (tour) => row([
      escapeHtml(tour.code), escapeHtml(tour.name), `${tour.durationDays} ngày`, formatMoney(tour.basePrice),
      tour.maxCapacity, statusBadge(tour.status), isCustomer && tour.status === 'ACTIVE'
        ? `<button class="inline-action" data-book-tour="${escapeHtml(tour.id)}">Đặt chỗ</button>` : ''
    ]))}`;
}

async function renderDestinations() {
  const destinations = await api('/destinations');
  return `${renderHeading(...pageMeta.destinations, 'Thêm điểm đến', 'create-destination')}
    ${renderTable('Danh mục điểm đến', `${destinations.length} điểm đến`, ['Tên điểm đến', 'Khu vực', 'Quốc gia', 'Mô tả', 'Trạng thái'], destinations,
      (item) => row([escapeHtml(item.name), escapeHtml(item.region || '—'), escapeHtml(item.country), escapeHtml(item.description || '—'), statusBadge(item.active ? 'ACTIVE' : 'INACTIVE')]))}`;
}

async function renderBookings() {
  const bookings = await api('/bookings');
  const isCustomer = state.user.role === 'CUSTOMER';
  return `${renderHeading(...pageMeta.bookings)}
    ${renderTable('Danh sách đặt chỗ', `${bookings.length} đặt chỗ đã lưu`, ['Mã đặt chỗ', ...(isCustomer ? [] : ['Mã khách hàng']), 'Tour', 'Khởi hành', 'Hành khách', 'Tổng tiền', 'Đã trả', 'Trạng thái', 'Thao tác'], bookings,
      (booking) => {
        const actions = [];
        if (isCustomer && booking.status === 'PENDING') actions.push(`<button class="inline-action" data-pay="${escapeHtml(booking.id)}">Đặt cọc ${formatMoney(Math.max(0, Number(booking.depositRequired) - Number(booking.amountPaid)))}</button>`);
        if (isCustomer && booking.status === 'CONFIRMED' && Number(booking.amountDue) > 0) actions.push(`<button class="inline-action" data-pay="${escapeHtml(booking.id)}">Thanh toán ${formatMoney(booking.amountDue)}</button>`);
        if (isCustomer && ['PENDING', 'CONFIRMED'].includes(booking.status)) actions.push(`<button class="inline-action danger" data-cancel="${escapeHtml(booking.id)}">Hủy</button>`);
        return row([escapeHtml(booking.code), ...(isCustomer ? [] : [escapeHtml(booking.customerId)]), escapeHtml(booking.tourName),
          formatDate(booking.startDate), booking.passengerCount, formatMoney(booking.totalAmount), formatMoney(booking.amountPaid),
          statusBadge(booking.status), `<span class="cell-actions">${actions.join('') || '—'}</span>`]);
      })}`;
}

async function renderDepartures() {
  const departures = await api('/departures');
  const manager = ['ADMIN', 'OPERATOR'].includes(state.user.role);
  return `${renderHeading(...pageMeta.departures, manager ? 'Tạo chuyến' : '', 'create-departure')}
    ${renderTable('Lịch khởi hành', `${departures.length} chuyến`, ['Tour', 'Khởi hành', 'Kết thúc', 'Sức chứa', 'Chỗ còn', 'Trạng thái', ...(manager ? ['Thao tác'] : [])], departures,
      (item) => {
        const actions = [];
        if (manager && !['READY', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'].includes(item.status)) {
          actions.push(`<button class="inline-action" data-create-plan="${escapeHtml(item.id)}">Lập kế hoạch</button>`);
          actions.push(`<button class="inline-action" data-assign-departure="${escapeHtml(item.id)}" data-tour-name="${escapeHtml(item.tourName)}">Phân công</button>`);
        }
        if (manager && ['SCHEDULED', 'PLANNING'].includes(item.status)) actions.push(`<button class="inline-action" data-workflow="ready" data-id="${escapeHtml(item.id)}">Kiểm tra sẵn sàng</button>`);
        if (manager && item.status === 'READY') actions.push(`<button class="inline-action" data-workflow="start" data-id="${escapeHtml(item.id)}">Bắt đầu</button>`);
        if (manager && item.status === 'IN_PROGRESS') actions.push(`<button class="inline-action" data-workflow="complete" data-id="${escapeHtml(item.id)}">Hoàn tất</button>`);
        return row([escapeHtml(item.tourName), formatDate(item.startDate), formatDate(item.endDate), item.capacity,
          item.availableSeats, statusBadge(item.status), ...(manager ? [`<span class="cell-actions">${actions.join('')}</span>`] : [])]);
      })}`;
}

async function renderPlans() {
  const plans = await api('/operation/plans');
  return `${renderHeading(...pageMeta.plans)}
    ${renderTable('Kế hoạch điều hành', `${plans.length} kế hoạch`, ['Mã chuyến', 'Số hành khách', 'Số yêu cầu', 'Chi phí dự kiến', 'Trạng thái', ''], plans,
      (plan) => row([escapeHtml(plan.departureId), plan.totalTravelers, plan.requirements.length, formatMoney(plan.estimatedCost), statusBadge(plan.status),
        plan.status === 'DRAFT' ? `<button class="inline-action" data-finalize-plan="${escapeHtml(plan.id)}">Chốt kế hoạch</button>` : '']))}`;
}

async function renderResources() {
  const catalog = await api('/operation/resources');
  const section = (title, columns, rows, mapper) => renderTable(title, `${rows.length} bản ghi`, columns, rows, mapper);
  return `${renderHeading(...pageMeta.resources)}<div class="resource-grid">
    ${section('Hướng dẫn viên', ['Họ tên', 'Điện thoại', 'Ngôn ngữ', 'Chuyên môn', 'Trạng thái'], catalog.guides,
      (item) => row([escapeHtml(item.name), escapeHtml(item.phone), escapeHtml((item.languages || []).join(', ')), escapeHtml((item.specialties || []).join(', ')), statusBadge(item.status)]))}
    ${section('Phương tiện', ['Biển số', 'Loại xe', 'Số chỗ', 'Trạng thái'], catalog.vehicles,
      (item) => row([escapeHtml(item.plateNumber), escapeHtml(item.type), item.passengerSeats, statusBadge(item.status)]))}
    ${section('Đối tác', ['Tên đối tác', 'Người liên hệ', 'Điện thoại', 'Email', 'Trạng thái'], catalog.partners,
      (item) => row([escapeHtml(item.name), escapeHtml(item.contactPerson), escapeHtml(item.phone), escapeHtml(item.email), statusBadge(item.status)]))}
    ${section('Dịch vụ', ['Tên dịch vụ', 'Loại', 'Giá', 'Mô tả', 'Trạng thái'], catalog.services,
      (item) => row([escapeHtml(item.name), escapeHtml(item.type), formatMoney(item.price), escapeHtml(item.description), statusBadge(item.available ? 'ACTIVE' : 'INACTIVE')]))}
    </div>`;
}

async function renderIncidents() {
  const incidents = await api('/incidents');
  const manager = ['ADMIN', 'OPERATOR'].includes(state.user.role);
  return `${renderHeading(...pageMeta.incidents, state.user.role === 'GUIDE' ? 'Báo cáo sự cố' : '', 'create-incident')}
    ${renderTable('Danh sách sự cố', `${incidents.length} sự cố`, ['Mã', 'Chuyến', 'Mức độ', 'Mô tả', 'Thời gian', 'Trạng thái', ...(manager ? ['Thao tác'] : [])], incidents,
      (item) => row([escapeHtml(item.id), escapeHtml(item.departureId), statusBadge(item.severity), escapeHtml(item.description),
        formatDate(item.createdAt), statusBadge(item.status), ...(manager ? [['RESOLVED', 'HANDED_OVER'].includes(item.status) ? '—' : `<button class="inline-action" data-resolve-incident="${escapeHtml(item.id)}">Đánh dấu đã xử lý</button>`] : [])]))}`;
}

async function renderProgress() {
  const entries = await api('/progress');
  return `${renderHeading(...pageMeta.progress, 'Ghi tiến độ', 'create-progress')}
    ${renderTable('Nhật ký chuyến đi', `${entries.length} cập nhật`, ['Chuyến', 'Thời gian', 'Nội dung', 'Trạng thái'], entries,
      (item) => row([escapeHtml(item.departureId), formatDate(item.createdAt), escapeHtml(item.note), statusBadge(item.status)]))}`;
}

async function renderAccounts() {
  const accounts = await api('/admin/accounts');
  return `${renderHeading(...pageMeta.accounts, 'Tạo tài khoản', 'create-account')}
    ${renderTable('Tài khoản', `${accounts.length} tài khoản`, ['Tên đăng nhập', 'Email', 'Vai trò', 'Mã liên kết', 'Trạng thái', 'Thao tác'], accounts,
      (item) => {
        const isSelf = item.id === state.user.id;
        const locked = item.status === 'LOCKED';
        const disabled = isSelf ? 'disabled title="Không thể thay đổi tài khoản đang đăng nhập"' : '';
        const actions = `<div class="cell-actions"><button class="inline-action" data-edit-account="${escapeHtml(item.id)}" ${disabled}>Gán vai trò</button><button class="inline-action ${locked ? '' : 'danger'}" data-toggle-account-lock="${escapeHtml(item.id)}" data-account-locked="${locked}" ${disabled}>${locked ? 'Mở khóa' : 'Khóa'}</button></div>`;
        return row([escapeHtml(item.username), escapeHtml(item.email), escapeHtml(item.roleLabel), escapeHtml(item.personId || '—'), statusBadge(item.status), actions]);
      })}`;
}

async function renderReports() {
  const report = await api('/reports/summary');
  return `${renderHeading(...pageMeta.reports)}<div class="metrics-grid">
    ${renderMetric('Tổng đặt chỗ', report.bookingCount, 'Tất cả đặt chỗ đã ghi nhận', '▤')}
    ${renderMetric('Đã thanh toán', formatMoney(report.paidAmount), 'Đã trừ các khoản hoàn tiền', '₫')}
    ${renderMetric('Chuyến khởi hành', report.departureCount, 'Tất cả trạng thái', '⇢')}
    ${renderMetric('Đặt chỗ xác nhận', report.confirmedBookingCount, 'Trạng thái CONFIRMED', '✓')}
  </div>`;
}

const pageRenderers = {
  overview: renderDashboard, tours: renderTours, destinations: renderDestinations, bookings: renderBookings,
  departures: renderDepartures, plans: renderPlans, resources: renderResources, incidents: renderIncidents,
  progress: renderProgress, accounts: renderAccounts, reports: renderReports
};

async function renderApp() {
  renderNavigation();
  const current = (navigationByRole[state.user.role] || []).find((item) => item.key === state.page);
  $('#breadcrumbCurrent').textContent = state.page === 'overview' ? 'Tổng quan' : current?.label || pageMeta[state.page]?.[0] || 'Tổng quan';
  const renderId = ++state.renderId;
  $('#pageContent').innerHTML = '<div class="loading-state">Đang tải dữ liệu từ máy chủ...</div>';
  try {
    const renderer = pageRenderers[state.page] || renderDashboard;
    const html = await renderer();
    if (renderId !== state.renderId) return;
    $('#pageContent').innerHTML = html;
    bindPageActions();
    applySearch();
  } catch (error) {
    if (renderId !== state.renderId) return;
    $('#pageContent').innerHTML = `<div class="error-panel"><strong>Không tải được dữ liệu</strong><p>${escapeHtml(error.message)}</p><button class="button" id="retryButton">Thử lại</button></div>`;
    $('#retryButton').addEventListener('click', renderApp);
  }
}

function applySearch() {
  const query = $('#globalSearch').value.trim().toLocaleLowerCase('vi');
  $$('#pageContent tbody tr').forEach((tr) => {
    tr.hidden = query !== '' && !tr.textContent.toLocaleLowerCase('vi').includes(query);
  });
}

function bindPageActions() {
  $$('[data-page]', $('#pageContent')).forEach((button) => button.addEventListener('click', () => navigate(button.dataset.page)));
  $$('[data-page-action]', $('#pageContent')).forEach((button) => button.addEventListener('click', () => pageAction(button.dataset.pageAction)));
  $$('[data-book-tour]').forEach((button) => button.addEventListener('click', () => openBookingDialog(button.dataset.bookTour)));
  $$('[data-pay]').forEach((button) => button.addEventListener('click', () => payBooking(button.dataset.pay)));
  $$('[data-cancel]').forEach((button) => button.addEventListener('click', () => cancelBooking(button.dataset.cancel)));
  $$('[data-workflow]').forEach((button) => button.addEventListener('click', () => workflow(button.dataset.id, button.dataset.workflow)));
  $$('[data-create-plan]').forEach((button) => button.addEventListener('click', () => createPlan(button.dataset.createPlan)));
  $$('[data-assign-departure]').forEach((button) => button.addEventListener('click', () => openAssignmentDialog(button.dataset.assignDeparture, button.dataset.tourName)));
  $$('[data-finalize-plan]').forEach((button) => button.addEventListener('click', () => finalizePlan(button.dataset.finalizePlan)));
  $$('[data-resolve-incident]').forEach((button) => button.addEventListener('click', () => resolveIncident(button.dataset.resolveIncident)));
  $$('[data-edit-account]').forEach((button) => button.addEventListener('click', () => openAccountRoleDialog(button.dataset.editAccount)));
  $$('[data-toggle-account-lock]').forEach((button) => button.addEventListener('click', () =>
    toggleAccountLock(button.dataset.toggleAccountLock, button.dataset.accountLocked === 'true')));
}

async function pageAction(action) {
  if (action === 'create-tour') return openDialog('tourDialog');
  if (action === 'create-destination') return openDialog('destinationDialog');
  if (action === 'create-departure') return openDepartureDialog();
  if (action === 'create-incident') return openIncidentDialog();
  if (action === 'create-progress') return openProgressDialog();
  if (action === 'create-account') return openAccountDialog();
}

function openDialog(id) { const dialog = document.getElementById(id); if (!dialog.open) dialog.showModal(); }

function addPassengerRow() {
  const row = document.createElement('div');
  row.className = 'passenger-entry';
  row.innerHTML = `<label>Họ và tên<input class="passenger-name" required></label>
    <label>Ngày sinh<input class="passenger-birth" type="date" required></label>
    <label>Loại khách<select class="passenger-type"><option value="ADULT">Người lớn</option><option value="CHILD">Trẻ em</option><option value="INFANT">Em bé</option></select></label>
    <button class="remove-passenger" type="button" aria-label="Xóa hành khách">×</button>`;
  $('.remove-passenger', row).addEventListener('click', () => {
    if ($$('.passenger-entry').length > 1) row.remove();
    else showToast('Đặt chỗ cần ít nhất một hành khách.', true);
  });
  $('#passengerFields').append(row);
}

async function openBookingDialog(tourId) {
  try {
    const [tours, departures] = await Promise.all([api('/tours'), api('/departures')]);
    const tour = tours.find((item) => item.id === tourId);
    const choices = departures.filter((item) => item.tourId === tourId && item.openForBooking);
    if (!choices.length) { showToast('Tour này hiện chưa có chuyến khởi hành nhận đặt chỗ.', true); return; }
    $('#bookingTourName').textContent = `${tour?.name || ''} · ${formatMoney(tour?.basePrice)}`;
    $('#bookingDeparture').innerHTML = choices.map((item) => `<option value="${escapeHtml(item.id)}">${formatDate(item.startDate)} – ${formatDate(item.endDate)} · còn ${item.availableSeats} chỗ</option>`).join('');
    $('#passengerFields').replaceChildren();
    addPassengerRow();
    openDialog('bookingDialog');
  } catch (error) { showToast(error.message, true); }
}

async function openDepartureDialog() {
  try {
    const tours = (await api('/tours')).filter((tour) => tour.status === 'ACTIVE');
    if (!tours.length) { showToast('Hãy tạo tour trước khi lập chuyến khởi hành.', true); return; }
    $('#departureTour').innerHTML = tours.map((tour) => `<option value="${escapeHtml(tour.id)}">${escapeHtml(tour.code)} · ${escapeHtml(tour.name)}</option>`).join('');
    openDialog('departureDialog');
  } catch (error) { showToast(error.message, true); }
}

async function openProgressDialog() {
  try {
    const departures = (await api('/departures')).filter((item) => item.status === 'IN_PROGRESS');
    if (!departures.length) { showToast('Hiện chưa có chuyến IN_PROGRESS được phân công cho bạn.', true); return; }
    $('#progressDeparture').innerHTML = departures.map((item) => `<option value="${escapeHtml(item.id)}">${escapeHtml(item.tourName)} · ${escapeHtml(item.id)}</option>`).join('');
    openDialog('progressDialog');
  } catch (error) { showToast(error.message, true); }
}

async function openIncidentDialog() {
  try {
    const departures = (await api('/departures')).filter((item) => item.status === 'IN_PROGRESS');
    if (!departures.length) { showToast('Chỉ có thể báo cáo sự cố trong chuyến đang diễn ra.', true); return; }
    $('#incidentDeparture').innerHTML = departures.map((item) => `<option value="${escapeHtml(item.id)}">${escapeHtml(item.tourName)} · ${escapeHtml(item.id)}</option>`).join('');
    openDialog('incidentDialog');
  } catch (error) { showToast(error.message, true); }
}

async function openAccountDialog() {
  try {
    const roles = await api('/admin/roles');
    $('#accountRole').innerHTML = roles.map((role) => `<option value="${escapeHtml(role.id)}">${escapeHtml(role.label)}</option>`).join('');
    openDialog('accountDialog');
  } catch (error) { showToast(error.message, true); }
}

async function openAccountRoleDialog(accountId) {
  try {
    const [accounts, roles] = await Promise.all([api('/admin/accounts'), api('/admin/roles')]);
    const account = accounts.find((item) => item.id === accountId);
    if (!account) throw new Error('Không tìm thấy tài khoản cần cập nhật.');
    const choices = roles.map((role) => `<option value="${escapeHtml(role.id)}" data-role="${escapeHtml(role.name)}">${escapeHtml(role.label)}</option>`).join('');
    $('#accountRoleSelection').innerHTML = `<option value="">Chọn vai trò</option>${choices}`;
    $('#accountRoleAccountId').value = account.id;
    $('#accountRoleSelection').value = roles.some((role) => role.id === account.roleId) ? account.roleId : '';
    $('#accountRolePersonId').value = account.personId || '';
    $('#accountRoleDescription').textContent = `Tài khoản ${account.username}: chọn vai trò truy cập và hồ sơ nhân sự liên kết.`;
    syncAccountRoleFields();
    openDialog('accountRoleDialog');
  } catch (error) { showToast(error.message, true); }
}

function syncAccountRoleFields() {
  const selectedRole = $('#accountRoleSelection').selectedOptions[0]?.dataset.role || '';
  const personId = $('#accountRolePersonId');
  const required = selectedRole === 'GUIDE' || selectedRole === 'OPERATOR';
  personId.required = required;
  $('#accountRoleHint').textContent = selectedRole === 'GUIDE'
    ? 'Nhập mã hồ sơ hướng dẫn viên đã có trong hệ thống.'
    : selectedRole === 'OPERATOR'
      ? 'Nhập mã hồ sơ nhân sự điều hành.'
      : 'Mã hồ sơ có thể để trống với vai trò này.';
}

async function toggleAccountLock(accountId, currentlyLocked) {
  const action = currentlyLocked ? 'unlock' : 'lock';
  const prompt = currentlyLocked ? 'Mở khóa tài khoản này?' : 'Khóa tài khoản này? Người dùng sẽ không thể đăng nhập.';
  if (!window.confirm(prompt)) return;
  try {
    await api(`/admin/accounts/${encodeURIComponent(accountId)}/${action}`, { method: 'POST' });
    showToast(currentlyLocked ? 'Đã mở khóa tài khoản.' : 'Đã khóa tài khoản.');
    await renderApp();
  } catch (error) { showToast(error.message, true); }
}

async function openAssignmentDialog(departureId, tourName) {
  try {
    const catalog = await api('/operation/resources');
    const guides = catalog.guides.filter((guide) => guide.status === 'ACTIVE');
    const vehicles = catalog.vehicles.filter((vehicle) => vehicle.status === 'ACTIVE');
    $('#assignmentDepartureId').value = departureId;
    $('#assignmentDepartureLabel').textContent = `${tourName} · ${departureId}`;
    $('#assignmentGuide').innerHTML = guides.map((guide) => `<option value="${escapeHtml(guide.id)}">${escapeHtml(guide.name)} · ${(guide.specialties || []).map(escapeHtml).join(', ')}</option>`).join('');
    $('#assignmentVehicle').innerHTML = vehicles.map((vehicle) => `<option value="${escapeHtml(vehicle.id)}">${escapeHtml(vehicle.plateNumber)} · ${vehicle.passengerSeats} chỗ</option>`).join('');
    if (!guides.length && !vehicles.length) {
      showToast('Chưa có hướng dẫn viên hoặc phương tiện ACTIVE để phân công.', true);
      return;
    }
    if (!guides.length) $('#assignmentType').value = 'vehicle';
    else if (!vehicles.length) $('#assignmentType').value = 'guide';
    $('#assignmentType').dispatchEvent(new Event('change'));
    openDialog('assignmentDialog');
  } catch (error) { showToast(error.message, true); }
}

async function submitForm(form, path, mapValues, successMessage, nextPage) {
  const submit = $('button[type="submit"]', form);
  submit.disabled = true;
  try {
    const payload = mapValues(new FormData(form));
    await api(path, { method: 'POST', body: JSON.stringify(payload) });
    if (form.closest('dialog')) form.closest('dialog').close();
    form.reset();
    showToast(successMessage);
    if (nextPage) state.page = nextPage;
    await renderApp();
  } catch (error) { showToast(error.message, true); }
  finally { submit.disabled = false; }
}

async function payBooking(id) {
  try {
    const bookings = await api('/bookings');
    const booking = bookings.find((item) => item.id === id);
    if (!booking) throw new Error('Không tìm thấy đặt chỗ.');
    const remainingDeposit = Math.max(0, Number(booking.depositRequired) - Number(booking.amountPaid));
    const amount = booking.status === 'PENDING' ? remainingDeposit : Number(booking.amountDue);
    if (!amount) throw new Error('Đặt chỗ này không còn khoản phải thanh toán.');
    const label = booking.status === 'PENDING' ? 'đặt cọc' : 'thanh toán phần còn lại';
    if (!window.confirm(`Xác nhận ${label} ${formatMoney(amount)}? Cổng thanh toán hiện được cấu hình mô phỏng.`)) return;
    await api(`/bookings/${encodeURIComponent(id)}/payments`, {
      method: 'POST', body: JSON.stringify({ amount, method: 'CARD' })
    });
    showToast('Giao dịch đã được ghi nhận vào dữ liệu hệ thống.');
    await renderApp();
  } catch (error) { showToast(error.message, true); }
}

async function cancelBooking(id) {
  if (!window.confirm('Hủy đặt chỗ này? Hệ thống sẽ áp dụng chính sách hoàn tiền đã cấu hình.')) return;
  try {
    const result = await api(`/bookings/${encodeURIComponent(id)}/cancel`, {
      method: 'POST', body: JSON.stringify({ reason: 'Khách hàng yêu cầu hủy qua website' })
    });
    showToast(`Đã hủy đặt chỗ. Số tiền hoàn: ${formatMoney(result.refundedAmount)}.`);
    await renderApp();
  } catch (error) { showToast(error.message, true); }
}

async function workflow(id, action) {
  const prompts = { ready: 'Kiểm tra điều kiện sẵn sàng và chuyển chuyến sang READY?', start: 'Bắt đầu chuyến đi?', complete: 'Đánh dấu chuyến đã hoàn tất?' };
  if (!window.confirm(prompts[action] || 'Xác nhận thao tác?')) return;
  try {
    await api(`/departures/${encodeURIComponent(id)}/workflow`, { method: 'POST', body: JSON.stringify({ action }) });
    showToast('Trạng thái chuyến đã được cập nhật.');
    await renderApp();
  } catch (error) { showToast(error.message, true); }
}

async function createPlan(departureId) {
  try {
    await api('/operation/plans', { method: 'POST', body: JSON.stringify({ departureId }) });
    showToast('Kế hoạch vận hành đã được lưu.');
    navigate('plans');
  } catch (error) { showToast(error.message, true); }
}

async function finalizePlan(id) {
  if (!window.confirm('Chốt kế hoạch điều hành này?')) return;
  try {
    await api(`/operation/plans/${encodeURIComponent(id)}/finalize`, { method: 'POST', body: '{}' });
    showToast('Kế hoạch đã được chốt.');
    await renderApp();
  } catch (error) { showToast(error.message, true); }
}

async function resolveIncident(id) {
  try {
    await api(`/incidents/${encodeURIComponent(id)}`, { method: 'PATCH', body: JSON.stringify({ status: 'RESOLVED' }) });
    showToast('Sự cố đã được đánh dấu đã xử lý.');
    await renderApp();
  } catch (error) { showToast(error.message, true); }
}

function bindForms() {
  $('#accountRoleSelection').addEventListener('change', syncAccountRoleFields);

  $('#loginForm').addEventListener('submit', async (event) => {
    event.preventDefault();
    $('#authMessage').hidden = true;
    const form = event.currentTarget;
    const submit = $('button[type="submit"]', form);
    submit.disabled = true;
    try {
      const values = Object.fromEntries(new FormData(form));
      const result = await api('/auth/login', { method: 'POST', body: JSON.stringify(values) });
      form.reset();
      showApp(result.user);
    } catch (error) { showAuth('login', error.message); }
    finally { submit.disabled = false; }
  });

  $('#registerForm').addEventListener('submit', async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const submit = $('button[type="submit"]', form);
    submit.disabled = true;
    try {
      const values = Object.fromEntries(new FormData(form));
      if (!values.dateOfBirth) delete values.dateOfBirth;
      const result = await api('/auth/register', { method: 'POST', body: JSON.stringify(values) });
      form.reset();
      showApp(result.user);
      showToast('Tài khoản đã được tạo.');
    } catch (error) { showAuth('register', error.message); }
    finally { submit.disabled = false; }
  });

  $('#setupForm').addEventListener('submit', async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const submit = $('button[type="submit"]', form);
    submit.disabled = true;
    try {
      const result = await api('/setup/admin', { method: 'POST', body: JSON.stringify(Object.fromEntries(new FormData(form))) });
      form.reset();
      showApp(result.user);
      showToast('Tài khoản quản trị đã được tạo.');
    } catch (error) { showAuth('setup', error.message); }
    finally { submit.disabled = false; }
  });

  $('#bookingForm').addEventListener('submit', (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const passengers = $$('.passenger-entry', form).map((entry) => ({
      fullName: $('.passenger-name', entry).value.trim(), dateOfBirth: $('.passenger-birth', entry).value,
      type: $('.passenger-type', entry).value
    }));
    submitForm(form, '/bookings', (values) => ({ departureId: values.get('departureId'), passengers }), 'Đặt chỗ đã được lưu. Hãy thanh toán tiền cọc để xác nhận.', 'bookings');
  });

  $('#departureForm').addEventListener('submit', (event) => {
    event.preventDefault();
    submitForm(event.currentTarget, '/departures', (values) => ({
      tourId: values.get('tourId'), startDate: values.get('startDate'), endDate: values.get('endDate'),
      capacity: Number(values.get('capacity')), minParticipants: Number(values.get('minParticipants'))
    }), 'Chuyến khởi hành đã được lưu.', 'departures');
  });

  $('#tourForm').addEventListener('submit', (event) => {
    event.preventDefault();
    submitForm(event.currentTarget, '/tours', (values) => ({ ...Object.fromEntries(values), durationDays: Number(values.get('durationDays')),
      basePrice: Number(values.get('basePrice')), maxCapacity: Number(values.get('maxCapacity')) }), 'Tour đã được lưu.', 'tours');
  });

  $('#destinationForm').addEventListener('submit', (event) => {
    event.preventDefault();
    submitForm(event.currentTarget, '/destinations', (values) => Object.fromEntries(values), 'Điểm đến đã được lưu.', 'destinations');
  });

  $('#accountForm').addEventListener('submit', (event) => {
    event.preventDefault();
    submitForm(event.currentTarget, '/admin/accounts', (values) => Object.fromEntries(values), 'Tài khoản đã được tạo.', 'accounts');
  });

  $('#accountRoleForm').addEventListener('submit', async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const submit = $('button[type="submit"]', form);
    const values = Object.fromEntries(new FormData(form));
    submit.disabled = true;
    try {
      await api(`/admin/accounts/${encodeURIComponent(values.accountId)}/role`, {
        method: 'PATCH', body: JSON.stringify({ roleId: values.roleId, personId: values.personId.trim() || null })
      });
      $('#accountRoleDialog').close();
      form.reset();
      showToast('Vai trò tài khoản đã được cập nhật.');
      await renderApp();
    } catch (error) { showToast(error.message, true); }
    finally { submit.disabled = false; }
  });

  $('#progressForm').addEventListener('submit', (event) => {
    event.preventDefault();
    submitForm(event.currentTarget, '/progress', (values) => Object.fromEntries(values), 'Nhật ký tiến độ đã được lưu.', 'progress');
  });

  $('#incidentForm').addEventListener('submit', (event) => {
    event.preventDefault();
    submitForm(event.currentTarget, '/incidents', (values) => Object.fromEntries(values), 'Báo cáo sự cố đã được lưu.', 'incidents');
  });

  $('#assignmentForm').addEventListener('submit', (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const values = new FormData(form);
    const isGuide = values.get('assignmentType') === 'guide';
    const path = isGuide ? '/operation/guide-assignments' : '/operation/vehicle-assignments';
    const payload = isGuide
      ? { departureId: values.get('departureId'), guideId: values.get('guideId') }
      : { departureId: values.get('departureId'), vehicleId: values.get('vehicleId') };
    submitForm(form, path, () => payload, 'Phân công đã được lưu.', 'departures');
  });
}

async function boot() {
  $('#currentYear').textContent = new Date().getFullYear();
  bindForms();
  try {
    await api('/health');
    const setup = await api('/setup/status');
    if (setup.requiresAdminSetup) { showAuth('setup'); return; }
    try {
      const user = await api('/session');
      showApp(user);
    } catch (error) {
      if (/Không kết nối/.test(error.message)) throw error;
      showAuth('login');
    }
  } catch (error) {
    showAuth('login', error.message);
  }
}

$('#globalSearch').addEventListener('input', applySearch);
$('#mobileMenu').addEventListener('click', () => $('#sidebar').classList.toggle('open'));
$('#notificationButton').addEventListener('click', () => showToast('Không có thông báo mới.'));
$('#logoutButton').addEventListener('click', async () => {
  try { await api('/auth/logout', { method: 'POST', body: '{}' }); } catch { /* The local session view is cleared either way. */ }
  state.user = null;
  showAuth('login', 'Bạn đã đăng xuất.', true);
});
$('#addPassenger').addEventListener('click', addPassengerRow);
$('#assignmentType').addEventListener('change', () => {
  const isGuide = $('#assignmentType').value === 'guide';
  $('#guideChoiceLabel').hidden = !isGuide;
  $('#vehicleChoiceLabel').hidden = isGuide;
  $('#assignmentGuide').required = isGuide;
  $('#assignmentVehicle').required = !isGuide;
});
$$('[data-auth-view]').forEach((button) => button.addEventListener('click', () => showAuth(button.dataset.authView)));
$$('[data-close-dialog]').forEach((button) => button.addEventListener('click', () => button.closest('dialog').close()));
boot();
