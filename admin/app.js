// Digital Chat Admin Console — keeps auth token strictly in JS memory, uses safe DOM APIs only
let accessToken = null;
const $ = (id) => document.getElementById(id);
const apiBase = () => $('apiBase').value.replace(/\/+$/, '');

async function api(path, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`;
  const res = await fetch(`${apiBase()}${path}`, { ...options, headers });
  const data = await res.json();
  if (!res.ok) throw new Error(data?.error?.message || `HTTP ${res.status}`);
  return data;
}

function makeBadge(text, off = false) {
  const span = document.createElement('span');
  span.className = `badge${off ? ' off' : ''}`;
  span.textContent = text;
  return span;
}

function makeBtn(label, cls, onClick) {
  const b = document.createElement('button');
  b.type = 'button';
  b.className = cls;
  b.textContent = label;
  b.addEventListener('click', onClick);
  return b;
}

function renderTable(container, headers, rows) {
  container.replaceChildren();
  if (!rows.length) {
    const empty = document.createElement('p');
    empty.className = 'label';
    empty.textContent = 'No records found.';
    container.appendChild(empty);
    return;
  }
  const table = document.createElement('table');
  const thead = document.createElement('thead');
  const headTr = document.createElement('tr');
  headers.forEach((h) => {
    const th = document.createElement('th');
    th.textContent = h;
    headTr.appendChild(th);
  });
  thead.appendChild(headTr);
  const tbody = document.createElement('tbody');
  rows.forEach((cells) => {
    const tr = document.createElement('tr');
    cells.forEach((c) => {
      const td = document.createElement('td');
      if (c instanceof Node) td.appendChild(c);
      else td.textContent = String(c ?? '');
      tr.appendChild(td);
    });
    tbody.appendChild(tr);
  });
  table.append(thead, tbody);
  container.appendChild(table);
}

async function loadUsers(q = '') {
  const data = await api(`/api/v1/admin/users?q=${encodeURIComponent(q)}`);
  renderTable(
    $('usersWrap'),
    ['Name', 'Identifier', 'Role', 'Status', 'Verified', 'Actions'],
    data.users.map((u) => {
      const actions = document.createElement('div');
      actions.className = 'row';
      const nextStatus = u.account_status === 'SUSPENDED' ? 'ACTIVE' : 'SUSPENDED';
      actions.append(
        makeBtn(nextStatus === 'ACTIVE' ? 'Restore' : 'Suspend', nextStatus === 'ACTIVE' ? 'secondary' : 'danger', async () => {
          await api(`/api/v1/admin/users/${u.id}`, { method: 'PATCH', body: JSON.stringify({ accountStatus: nextStatus }) });
          await loadUsers($('userSearch').value.trim());
        }),
        makeBtn(u.is_verified_badge ? 'Unverify' : 'Verify', 'secondary', async () => {
          await api(`/api/v1/admin/users/${u.id}`, { method: 'PATCH', body: JSON.stringify({ isVerifiedBadge: !u.is_verified_badge }) });
          await loadUsers($('userSearch').value.trim());
        }),
      );
      return [
        u.display_name || '—',
        u.email || u.username || u.id.slice(0, 8),
        makeBadge(u.platform_role),
        makeBadge(u.account_status, u.account_status !== 'ACTIVE'),
        u.is_verified_badge ? 'Yes' : 'No',
        actions,
      ];
    }),
  );
}

async function loadDashboard() {
  const [overview, providers, reports, audits] = await Promise.all([
    api('/api/v1/admin/overview'),
    api('/api/v1/admin/providers'),
    api('/api/v1/admin/reports'),
    api('/api/v1/admin/audit-logs'),
  ]);

  const kpiGrid = $('kpiGrid');
  kpiGrid.replaceChildren();
  const s = overview.stats;
  [
    ['Users', s.total_users],
    ['Active Users', s.active_users],
    ['Conversations', s.total_conversations],
    ['Messages', s.total_messages],
    ['Groups', s.total_groups],
    ['Communities', s.total_communities],
    ['Channels', s.total_channels],
    ['Open Reports', s.open_reports],
  ].forEach(([label, val]) => {
    const card = document.createElement('div');
    card.className = 'card';
    const kpi = document.createElement('div');
    kpi.className = 'kpi';
    kpi.textContent = String(val);
    const lbl = document.createElement('div');
    lbl.className = 'label';
    lbl.textContent = label;
    card.append(kpi, lbl);
    kpiGrid.appendChild(card);
  });

  await loadUsers($('userSearch').value.trim());

  renderTable(
    $('reportsWrap'),
    ['Target', 'Reason', 'Severity', 'Status', 'Action'],
    reports.reports.map((r) => {
      const wrap = document.createElement('div');
      wrap.className = 'row';
      wrap.append(
        makeBtn('Resolve', 'secondary', async () => {
          await api(`/api/v1/admin/reports/${r.id}`, { method: 'PATCH', body: JSON.stringify({ status: 'RESOLVED' }) });
          await loadDashboard();
        }),
        makeBtn('Dismiss', 'secondary', async () => {
          await api(`/api/v1/admin/reports/${r.id}`, { method: 'PATCH', body: JSON.stringify({ status: 'DISMISSED' }) });
          await loadDashboard();
        }),
      );
      return [r.target_type, r.reason, makeBadge(r.severity), makeBadge(r.status, r.status !== 'OPEN'), wrap];
    }),
  );

  renderTable(
    $('providersWrap'),
    ['Provider', 'Protocol', 'Status', 'Config Check'],
    providers.providers.map((p) => [
      p.displayName,
      p.protocol,
      makeBadge(p.status, !p.enabled),
      p.missingKeys?.length ? `Missing: ${p.missingKeys.join(', ')}` : 'Ready',
    ]),
  );

  renderTable(
    $('auditWrap'),
    ['Action', 'Entity', 'Actor', 'Timestamp'],
    audits.logs.map((l) => [l.action, `${l.entity_type || ''} ${l.entity_id || ''}`, l.actor_id || 'system', l.created_at]),
  );
}

document.querySelectorAll('.tab').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.tab').forEach((t) => t.classList.remove('active'));
    btn.classList.add('active');
    ['usersPanel', 'reportsPanel', 'providersPanel', 'auditPanel', 'healthPanel'].forEach((id) => {
      $(id).classList.toggle('hidden', id !== btn.dataset.panel);
    });
  });
});

async function loadHealth() {
  const wrap = $('healthWrap');
  wrap.replaceChildren();
  try {
    const res = await fetch(`${apiBase()}/health`);
    const data = await res.json();
    renderTable(
      wrap,
      ['Component', 'Status', 'Details'],
      [
        ['API Service', makeBadge(data.ok ? 'OK' : 'DEGRADED', !data.ok), data.service || 'digital-chat-server'],
        ['Database', makeBadge(data.database?.status || 'unknown', data.database?.status !== 'ok'), 'PostgreSQL'],
        ['Storage', makeBadge(data.storage?.status || 'unknown', data.storage?.status !== 'ok'), 'Object / Local Adapter'],
        ['Realtime', makeBadge(data.realtime || 'unknown', data.realtime !== 'ok'), 'Socket.IO'],
        ['Push Engine', makeBadge(data.pushProvider || 'WEBSOCKET'), 'Zero-FCM'],
      ],
    );
  } catch (err) {
    const p = document.createElement('p');
    p.className = 'error';
    p.textContent = `Health check failed: ${err.message}`;
    wrap.appendChild(p);
  }
}

$('checkHealthBtn').addEventListener('click', loadHealth);
$('userSearchBtn').addEventListener('click', () => loadUsers($('userSearch').value.trim()));
$('refreshBtn').addEventListener('click', () => { loadDashboard(); loadHealth(); });

$('loginBtn').addEventListener('click', async () => {
  $('loginError').textContent = '';
  try {
    const data = await api('/api/v1/auth/login', {
      method: 'POST',
      body: JSON.stringify({
        identifier: $('identifier').value.trim(),
        password: $('password').value,
        deviceName: 'Admin Web Console',
        platform: 'WEB',
      }),
    });
    accessToken = data.accessToken;
    $('loginView').classList.add('hidden');
    $('dashboardView').classList.remove('hidden');
    $('logoutBtn').classList.remove('hidden');
    $('refreshBtn').classList.remove('hidden');
    await loadDashboard();
  } catch (err) {
    $('loginError').textContent = err.message;
  }
});

$('logoutBtn').addEventListener('click', () => {
  accessToken = null;
  $('dashboardView').classList.add('hidden');
  $('logoutBtn').classList.add('hidden');
  $('refreshBtn').classList.add('hidden');
  $('loginView').classList.remove('hidden');
});
