(() => {
  'use strict';

  const BASE = window.ROSTER_DATA;
  const STORAGE_KEY = 'agrobank_cc_roster_jan2027_v1';
  const PREFS_KEY = 'agrobank_cc_prefs_v1';
  const ADMIN_PIN = '0123';

  const LEAVE_CODES = new Set([
    'AL', '0.5 AL', 'AL/RL', 'AL/URL', 'RL', 'URL', 'BL', 'ML',
    'CL', 'HL', 'MC', 'EL', 'MG', 'MRG', 'PL', 'H', 'MSR'
  ]);
  const UNPLANNED_CODES = new Set(['MC', 'EL', 'CL', 'HL', 'MSR']);
  const SHIFT_ORDER = ['7AM', '8AM', '9AM', '10AM', '11AM', 'Biz', 'WFH', 'T', 'PH', 'OFF', 'AL', 'AL/RL', 'AL/URL', 'RL', 'URL', 'BL', 'ML', 'MC', 'EL', 'CL', 'HL', 'MSR'];
  const EDIT_SHIFTS = ['7AM', '8AM', '9AM', '10AM', '11AM', 'Biz', 'WFH', 'T', 'OFF', 'PH', 'AL', 'AL/RL', 'AL/URL', 'RL', 'URL', 'BL', 'MC', 'EL', 'CL', 'HL', 'MSR'];
  const COL_LETTERS = [
    'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M', 'N', 'O', 'P', 'Q', 'R', 'S', 'T', 'U', 'V', 'W', 'X', 'Y', 'Z',
    'AA', 'AB', 'AC', 'AD', 'AE', 'AF', 'AG', 'AH'
  ];

  let cloudStatus = {
    isSignedIn: false,
    userEmail: '',
    isAdmin: false,
    statusText: 'Local mode (sign in for live cloud sync)',
    lastUpdatedBy: '',
    isError: false
  };

  const state = loadState();
  const prefs = loadPrefs();
  let tab = 'roster';
  let filters = { query: '', group: 'all', shift: 'all', staffRow: null };
  let calSelectedIdx = detectTodayJan2027() >= 0 ? detectTodayJan2027() : 0;
  let admin = {
    unlocked: false,
    lockError: '',
    staffRow: 6,
    dayIdx: calSelectedIdx,
    waMode: 'leaders', // 'ess' | 'leaders'
    waDateIdx: calSelectedIdx,
    waType: 'ALL',
    waTl: 'TL Mohd Ainol',
    waIncludeDetails: true,
    waMessage: ''
  };
  let deferredPrompt = null;

  function deepClone(obj) { return JSON.parse(JSON.stringify(obj)); }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && Array.isArray(parsed.mainRows) && Array.isArray(parsed.ccsTlRows)) {
          return parsed;
        }
      }
    } catch (_) {}
    return {
      mainRows: deepClone(BASE.mainRows),
      ccsTlRows: deepClone(BASE.ccsTlRows),
      floorManagerRows: deepClone(BASE.floorManagerRows),
      comments: {},
      otEntries: {},
      logs: []
    };
  }

  function saveState() {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(state)); } catch (_) {}
  }

  function loadPrefs() {
    try {
      return JSON.parse(localStorage.getItem(PREFS_KEY)) || { pinnedRow: null };
    } catch (_) {
      return { pinnedRow: null };
    }
  }

  function savePrefs() {
    try { localStorage.setItem(PREFS_KEY, JSON.stringify(prefs)); } catch (_) {}
  }

  function allStaff() { return [...state.mainRows, ...state.ccsTlRows]; }
  function cleanName(s) { return s.name.replace(' - AGRONETBIZ Hotline', '').trim(); }
  function isLeave(code) { return LEAVE_CODES.has((code || '').trim()); }
  function isOnDuty(code) {
    const c = (code || '').trim();
    return c !== '' && !isLeave(c) && c !== '0' && c !== 'OFF' && c !== 'PH';
  }
  function coord(row, dayIdx) { return `${COL_LETTERS[dayIdx] || 'D'}${row}`; }
  function commentText(val) {
    if (!val) return '';
    return typeof val === 'string' ? val.trim() : String(val.text || '').trim();
  }
  function otText(val) {
    if (!val) return '';
    return typeof val === 'string' ? val.trim() : String(val.timeRange || '').trim();
  }
  function parseOtHours(str) {
    const m = String(str || '').match(/(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)?\s*[-–to]+\s*(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)?/i);
    if (!m) return 0;
    const toMin = (h, min, suf) => {
      let hh = Number(h);
      if (suf === 'am') hh = hh === 12 ? 0 : hh;
      else if (suf === 'pm') hh = hh < 12 ? hh + 12 : hh;
      return hh * 60 + Number(min || 0);
    };
    const sSuf = (m[3] || '').toLowerCase();
    const eSuf = (m[6] || '').toLowerCase();
    const sMin = toMin(m[1], m[2], sSuf || eSuf);
    let eMin = toMin(m[4], m[5], eSuf || sSuf);
    if (eMin <= sMin) eMin += 720;
    const diff = eMin - sMin;
    return diff > 0 && diff <= 960 ? Math.round((diff / 60) * 100) / 100 : 0;
  }
  function esc(str) {
    return String(str == null ? '' : str)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;')
      .replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  function detectTodayJan2027() {
    const now = new Date();
    return (now.getFullYear() === BASE.year && now.getMonth() === 0) ? now.getDate() - 1 : -1;
  }

  function greeting() {
    const h = new Date().getHours();
    return h < 12 ? 'Good Morning' : (h < 18 ? 'Good Afternoon' : 'Good Evening');
  }

  function shiftClass(code) {
    const c = (code || '').trim();
    if (c === '7AM') return 'sh-7am';
    if (c === '8AM') return 'sh-8am';
    if (c === '9AM') return 'sh-9am';
    if (c === '10AM') return 'sh-10am';
    if (c === '11AM') return 'sh-11am';
    if (c === 'OFF' || c === '0') return 'sh-off';
    if (c === 'Biz') return 'sh-biz';
    if (c === 'PH') return 'sh-ph';
    if (c === 'WFH' || c === 'T') return 'sh-wfh';
    if (c === 'ML' || c === 'MC') return 'sh-mc';
    if (isLeave(c)) return 'sh-leave';
    return 'sh-off';
  }

  function initials(name) {
    const parts = name.replace(/[^A-Za-z\s]/g, '').trim().split(/\s+/).filter(Boolean);
    return (parts[0]?.[0] || 'A') + (parts[1]?.[0] || parts[0]?.[1] || '');
  }

  function computeStats(staff) {
    const isBiz = staff.group.includes('BIZ');
    let work = 0, off = 0, leave = 0;
    const workSet = new Set(['7AM', '8AM', '9AM', '10AM', '11AM', 'WFH', 'T']);
    const leaveBucket = new Set(['AL', 'AL/RL', 'AL/URL', 'RL', 'BL', 'ML', 'CL', 'EL', 'HL', 'MG', 'MRG', 'MC', 'PL', 'H', 'MSR']);
    staff.days.forEach((raw) => {
      const c = (raw || '').trim();
      if (c === 'OFF' || c === '0') off++;
      else if (workSet.has(c) || (c === 'Biz' && !isBiz)) work++;
      else if (leaveBucket.has(c)) leave++;
    });
    return { work, off, leave };
  }

  function floorManagersForDay(dayIdx) {
    const list = [];
    state.floorManagerRows.forEach((fm) => {
      const p = (fm.days[dayIdx] || '').trim();
      if (p) {
        const label = fm.label.replace('Floor Manager ', '');
        list.push(label.toLowerCase() === 'full day' ? p : `${p} (${label})`);
      }
    });
    return list;
  }

  function detectedUnplanned(dateIdx, typeFilter) {
    const groups = [];
    allStaff().forEach((s) => {
      const entries = [];
      s.days.forEach((code, idx) => {
        if (dateIdx !== null && idx !== dateIdx) return;
        const c = (code || '').trim();
        if (!UNPLANNED_CODES.has(c)) return;
        if (typeFilter !== 'ALL' && c !== typeFilter) return;
        const dt = BASE.dates[idx];
        entries.push({ dayIdx: idx, dateText: `${dt.dateLabel} (${dt.dayOfWeek})`, code: c });
      });
      if (entries.length) {
        const lastIdx = entries[entries.length - 1].dayIdx;
        let nextWork = 'your next working day';
        for (let j = lastIdx + 1; j < BASE.dates.length; j++) {
          if (isOnDuty(s.days[j])) {
            const dt = BASE.dates[j];
            nextWork = `${dt.dateLabel}-${BASE.year} (${dt.dayOfWeek})`;
            break;
          }
        }
        groups.push({ staff: s, entries, nextWork });
      }
    });
    return groups;
  }

  function buildLeadersReport() {
    const dIdx = admin.waDateIdx;
    const groups = detectedUnplanned(dIdx, admin.waType);
    const lines = [
      `Assalamualaikum & ${greeting()} Leaders,`,
      '',
      '*AGROBANK CONTACT CENTRE — UNPLANNED LEAVE REPORT*'
    ];
    if (dIdx !== null) {
      const dt = BASE.dates[dIdx];
      lines.push(`Date: *${dt.dateLabel}-${BASE.year} (${dt.dayOfWeek})*`);
      if (admin.waIncludeDetails) {
        const working = allStaff().filter((s) => isOnDuty(s.days[dIdx]));
        const tl = working.filter((s) => s.group === 'TL').length;
        const agents = working.length - tl;
        const fms = floorManagersForDay(dIdx);
        const fmPart = fms.length ? ` | Floor Mgr: *${fms.join(', ')}*` : '';
        lines.push(`On Duty: *${working.length}* (${agents} Agents/CCS + ${tl} TL)${fmPart}`);
      }
    } else {
      lines.push(`Date Scope: *${BASE.monthLabel}*`);
    }
    lines.push('');
    if (!groups.length) {
      lines.push('No unplanned leave (MC / EL / CL / HL / MSR) reported.');
      lines.push('');
      lines.push(`*Reported by:* ${admin.waTl}`);
      return lines.join('\n');
    }
    lines.push(`*Unplanned Leave / MC (${groups.length} staff):*`);
    const counts = {};
    groups.forEach((g, idx) => {
      const idUnit = [g.staff.staffId, g.staff.group].filter(Boolean).join(' • ');
      const lSum = dIdx !== null
        ? g.entries.map((e) => `*${e.code}*`).join(' / ')
        : g.entries.map((e) => `${e.dateText.split(' (')[0]}: *${e.code}*`).join(', ');
      lines.push(`${idx + 1}. *${cleanName(g.staff)}* (${idUnit}) — ${lSum}`);
      if (admin.waIncludeDetails) {
        const notes = [...new Set(g.entries.map((e) => {
          const t = commentText(state.comments[coord(g.staff.row, e.dayIdx)]);
          if (!t) return '';
          return g.entries.length > 1 ? `${e.dateText.split(' (')[0]}: ${t}` : t;
        }).filter(Boolean))];
        if (notes.length) lines.push(`   • Reason: ${notes.join('; ')}`);
      }
      lines.push(`   • Return: ${g.nextWork} • ESS Due < 11:00 AM`);
      g.entries.forEach((e) => { counts[e.code] = (counts[e.code] || 0) + 1; });
    });
    const order = ['MC', 'EL', 'CL', 'HL', 'MSR'];
    const summary = order.filter((k) => counts[k]).map((k) => `${k}: ${counts[k]}`);
    lines.push('');
    if (summary.length) lines.push(`*Summary:* ${summary.join(' | ')}`);
    lines.push(`*Reported by:* ${admin.waTl}`);
    return lines.join('\n');
  }

  function buildEssReminder() {
    const dIdx = admin.waDateIdx;
    const groups = detectedUnplanned(dIdx, admin.waType);
    const scope = dIdx !== null
      ? `${BASE.dates[dIdx].dateLabel}-${BASE.year} (${BASE.dates[dIdx].dayOfWeek})`
      : BASE.monthLabel;
    if (!groups.length) {
      return `Assalamualaikum & ${greeting()},\n\nNo unplanned leave (MC / EL / CL / HL / MSR) detected for ${scope}.`;
    }
    const lines = [
      `Assalamualaikum & ${greeting()} Team,`,
      '',
      '*AGROBANK CONTACT CENTRE — UNPLANNED LEAVE ESS REMINDER*',
      `Date Scope: *${scope}*`,
      '',
      `For staff who have taken unplanned leave (MC / EL / CL / HL / MSR), kindly submit your leave application via *ESS on your next working day before 11:00 AM* and *inform ${admin.waTl}* once done:`,
      ''
    ];
    groups.forEach((g, idx) => {
      const desc = g.entries.map((e) => `${e.dateText}: ${e.code}`).join(', ');
      lines.push(`${idx + 1}. *${cleanName(g.staff)}* (${g.staff.staffId}) — ${desc} • Next Working Day: *${g.nextWork}*`);
    });
    lines.push('');
    lines.push('Thank you for your cooperation.');
    lines.push(`*${admin.waTl}* | Agrobank Contact Centre`);
    return lines.join('\n');
  }

  function refreshWaMessage() {
    admin.waMessage = admin.waMode === 'leaders' ? buildLeadersReport() : buildEssReminder();
  }

  function buildDailyDeploymentText(dayIdx) {
    const dt = BASE.dates[dayIdx];
    const working = allStaff().filter((s) => isOnDuty(s.days[dayIdx]));
    const tls = working.filter((s) => s.group === 'TL');
    const agents = working.filter((s) => s.group !== 'TL');
    const fms = floorManagersForDay(dayIdx);
    const lines = [
      '*AGROBANK CONTACT CENTRE — DAILY DEPLOYMENT*',
      `Date: *${dt.dateLabel}-${BASE.year} (${dt.dayOfWeek})*${dt.event ? ` • _${dt.event}_` : ''}`
    ];
    if (fms.length) lines.push(`Floor Mgr: ${fms.join(' | ')}`);
    lines.push(`Working Today: *${working.length}* (${agents.length} Agents/CCS + ${tls.length} TL)`);
    if (tls.length) {
      lines.push('', '*TEAM LEADER (TL):*');
      tls.forEach((t) => {
        const ot = otText(state.otEntries[coord(t.row, dayIdx)]);
        lines.push(`• ${cleanName(t)} (${t.staffId}) — ${t.days[dayIdx]}${ot ? ` [OT: ${ot}]` : ''}`);
      });
    }
    const keys = [...new Set(agents.map((a) => (a.days[dayIdx] || '').trim()))]
      .sort((a, b) => (SHIFT_ORDER.indexOf(a) === -1 ? 99 : SHIFT_ORDER.indexOf(a)) - (SHIFT_ORDER.indexOf(b) === -1 ? 99 : SHIFT_ORDER.indexOf(b)));
    keys.forEach((sh) => {
      const members = agents.filter((a) => (a.days[dayIdx] || '').trim() === sh);
      lines.push('', `*${sh} (${members.length}):*`);
      members.forEach((m) => {
        const ot = otText(state.otEntries[coord(m.row, dayIdx)]);
        lines.push(`• ${cleanName(m)} (${m.group})${ot ? ` [OT: ${ot}]` : ''}`);
      });
    });
    const away = allStaff().filter((s) => !isOnDuty(s.days[dayIdx]));
    const leaves = away.filter((s) => isLeave(s.days[dayIdx]));
    const offs = away.filter((s) => !isLeave(s.days[dayIdx]));
    if (leaves.length) lines.push('', `*On Leave (${leaves.length}):* ${leaves.map((s) => `${cleanName(s)} (${s.days[dayIdx]})`).join(', ')}`);
    if (offs.length) lines.push(`*OFF / PH (${offs.length}):* ${offs.map((s) => `${cleanName(s)} (${s.days[dayIdx]})`).join(', ')}`);
    return lines.join('\n');
  }

  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(showToast._t);
    showToast._t = setTimeout(() => el.classList.remove('show'), 2200);
  }

  async function copyText(text, okMsg = 'Copied!') {
    try {
      await navigator.clipboard.writeText(text);
      showToast(okMsg);
    } catch (_) {
      const ta = document.createElement('textarea');
      ta.value = text;
      document.body.appendChild(ta);
      ta.select();
      document.execCommand('copy');
      ta.remove();
      showToast(okMsg);
    }
  }

  function openWhatsApp(text) {
    const url = `https://wa.me/?text=${encodeURIComponent(text)}`;
    window.open(url, '_blank', 'noopener,noreferrer');
  }

  function buildCalendarWeeks() {
    const weeks = [];
    let week = new Array(BASE.monthStartOffset).fill(null);
    for (let i = 0; i < BASE.dates.length; i++) {
      week.push(i);
      if (week.length === 7) { weeks.push(week); week = []; }
    }
    if (week.length) {
      while (week.length < 7) week.push(null);
      weeks.push(week);
    }
    return weeks;
  }

  const WEEKS = buildCalendarWeeks();

  function render() {
    document.querySelectorAll('.nav-btn').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.tab === tab);
    });
    const main = document.getElementById('app-main');
    if (tab === 'roster') renderRoster(main);
    else if (tab === 'calendar') renderCalendar(main);
    else renderAdmin(main);
  }

  function renderRoster(main) {
    const staffAll = allStaff();
    const agents = staffAll.filter((s) => s.group !== 'TL');
    const q = filters.query.trim().toLowerCase();
    const matched = staffAll.filter((s) => {
      const grpOk = filters.group === 'all' || (filters.group === 'BIZ' ? s.group.includes('BIZ') : s.group.includes(filters.group));
      const rowOk = filters.staffRow === null || s.row === filters.staffRow;
      const qOk = !q || s.name.toLowerCase().includes(q) || s.staffId.toLowerCase().includes(q) || s.fullName.toLowerCase().includes(q);
      const shOk = filters.shift === 'all' || (filters.shift === 'WORKING' ? s.days.some(isOnDuty) : filters.shift === 'LEAVE' ? s.days.some(isLeave) : s.days.includes(filters.shift));
      return grpOk && rowOk && qOk && shOk;
    });

    const todayIdx = detectTodayJan2027();
    const pinned = prefs.pinnedRow ? staffAll.find((s) => s.row === prefs.pinnedRow) : null;
    const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent);
    const isStandalone = window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone;

    let html = '';
    if (isIos && !isStandalone) {
      html += `<div class="notice-bar"><strong>iPhone tip:</strong> Tap <strong>Share</strong> (square with arrow) in Safari → <strong>Add to Home Screen</strong> to install this roster like an app.</div>`;
    }

    if (pinned) {
      const pDay = todayIdx >= 0 ? todayIdx : 0;
      const pShift = pinned.days[pDay];
      html += `
        <div class="card" style="border-color: var(--gold-border); background: linear-gradient(135deg, #2A2112, #18181B);">
          <div class="row-between">
            <div>
              <div class="tiny" style="color:#FCE2A6;font-weight:700;">MY PROFILE • ${esc(pinned.staffId)}</div>
              <div class="bold" style="font-size:15px;">${esc(cleanName(pinned))} <span class="muted small">(${esc(pinned.group)})</span></div>
              <div class="tiny muted">${esc(pinned.fullName)}</div>
            </div>
            <div style="text-align:right;">
              <div class="tiny muted">${esc(BASE.dates[pDay].dateLabel)}</div>
              <span class="shift-pill lg ${shiftClass(pShift)}">${esc(pShift)}</span>
            </div>
          </div>
        </div>`;
    }

    // KPI Summary
    let totalWork = 0;
    BASE.dates.forEach((_, idx) => { agents.forEach((a) => { if (isOnDuty(a.days[idx])) totalWork++; }); });
    const avgDay = Math.round(totalWork / BASE.dates.length);
    const bangiN = agents.filter((s) => s.group.startsWith('BANGI')).length;
    const hqN = agents.filter((s) => s.group.startsWith('HQ')).length;
    const ccsN = agents.filter((s) => s.group.startsWith('CCS')).length;
    html += `
      <div class="kpi-grid">
        <div class="kpi"><div class="kpi-label">Rostered Agents</div><div class="kpi-val">${agents.length}</div><div class="kpi-sub">${bangiN} Bangi • ${hqN} HQ • ${ccsN} CCS</div></div>
        <div class="kpi green"><div class="kpi-label">Avg On Duty</div><div class="kpi-val">${avgDay}/day</div><div class="kpi-sub">Jan 2027 (31 days)</div></div>
        <div class="kpi gold"><div class="kpi-label">Events</div><div class="kpi-val">4</div><div class="kpi-sub">1 New Yr • 12 Trn • 19 Sal • 22 Thai</div></div>
        <div class="kpi teal"><div class="kpi-label">Matched</div><div class="kpi-val">${matched.length}</div><div class="kpi-sub">of ${staffAll.length} staff</div></div>
      </div>`;

    // Search & Filters
    html += `
      <div class="card col">
        <input id="search-input" type="text" placeholder="Search name, full name, or Staff ID (e.g. A6917)..." value="${esc(filters.query)}">
        <div class="grid-2">
          <select id="group-select" aria-label="Unit filter">
            <option value="all" ${filters.group === 'all' ? 'selected' : ''}>All Units</option>
            <option value="BANGI" ${filters.group === 'BANGI' ? 'selected' : ''}>BANGI</option>
            <option value="HQ" ${filters.group === 'HQ' ? 'selected' : ''}>HQ</option>
            <option value="BIZ" ${filters.group === 'BIZ' ? 'selected' : ''}>Agronetbiz (BIZ)</option>
            <option value="CCS" ${filters.group === 'CCS' ? 'selected' : ''}>CCS</option>
            <option value="TL" ${filters.group === 'TL' ? 'selected' : ''}>Team Leaders (TL)</option>
          </select>
          <select id="staff-select" aria-label="Choose staff">
            <option value="">All Staff (${staffAll.length})</option>
            ${staffAll.map((s) => `<option value="${s.row}" ${filters.staffRow === s.row ? 'selected' : ''}>${esc(cleanName(s))} (${esc(s.staffId)})</option>`).join('')}
          </select>
        </div>
        <div class="chips-scroll">
          ${['all', 'WORKING', '7AM', '8AM', '9AM', '10AM', '11AM', 'Biz', 'T', 'OFF', 'LEAVE'].map((sh) => {
            const lbl = sh === 'all' ? 'All Shifts' : sh === 'WORKING' ? 'On Duty' : sh === 'LEAVE' ? 'Leave' : sh;
            return `<button type="button" class="filter-chip ${filters.shift === sh ? 'active' : ''}" data-shift="${esc(sh)}">${esc(lbl)}</button>`;
          }).join('')}
        </div>
      </div>`;

    // Staff cards
    html += `<div class="cards-grid">`;
    if (!matched.length) {
      html += `<div class="card center muted">No staff matched your filter.</div>`;
    } else {
      matched.forEach((s) => {
        const st = computeStats(s);
        const isPin = prefs.pinnedRow === s.row;
        html += `
          <article class="card">
            <div class="staff-header">
              <div class="row" style="min-width:0;">
                <div class="staff-avatar">${esc(initials(cleanName(s)))}</div>
                <div style="min-width:0;">
                  <div class="row wrap" style="gap:5px;">
                    <span class="staff-name">${esc(cleanName(s))}</span>
                    <span class="pill-badge id">${esc(s.staffId)}</span>
                    ${s.group.includes('BIZ') ? '<span class="pill-badge gold">Biz</span>' : ''}
                  </div>
                  <div class="staff-meta">${esc(s.group)} • Work ${st.work}d • Off ${st.off}d • Leave ${st.leave}d</div>
                </div>
              </div>
              <button type="button" class="btn-sm btn-outline" data-pin="${s.row}" title="Pin as My Profile">${isPin ? '★' : '☆'}</button>
            </div>
            <div class="cal-weekdays">
              ${BASE.weekdays.map((wd, i) => `<div class="cal-wd ${i >= 5 ? 'wknd' : ''}">${wd}</div>`).join('')}
            </div>
            ${WEEKS.map((wk) => `
              <div class="cal-week">
                ${wk.map((dIdx, ci) => {
                  if (dIdx === null) return '<div class="day-cell empty"></div>';
                  const dt = BASE.dates[dIdx];
                  const code = s.days[dIdx];
                  const hasNote = !!commentText(state.comments[coord(s.row, dIdx)]);
                  const hasOt = !!otText(state.otEntries[coord(s.row, dIdx)]);
                  const dim = filters.shift !== 'all' && !(
                    (filters.shift === 'WORKING' && isOnDuty(code)) ||
                    (filters.shift === 'LEAVE' && isLeave(code)) ||
                    code === filters.shift
                  );
                  return `
                    <div class="day-cell ${dt.event ? 'event' : ''} ${dIdx === todayIdx ? 'today' : ''} ${dim ? 'dim' : ''}" data-open-day="${s.row}:${dIdx}">
                      <div class="dot-row">${hasOt ? '<span class="dot ot"></span>' : ''}${hasNote ? '<span class="dot note"></span>' : ''}${dt.event ? '<span class="dot ev"></span>' : ''}</div>
                      <span class="day-num ${ci >= 5 ? 'wknd' : ''}">${dIdx + 1}</span>
                      <span class="shift-pill ${shiftClass(code)}">${esc(code)}</span>
                    </div>`;
                }).join('')}
              </div>`).join('')}
          </article>`;
      });
    }
    html += `</div>`;

    main.innerHTML = html;

    const searchEl = document.getElementById('search-input');
    searchEl.addEventListener('input', (e) => {
      const pos = e.target.selectionStart;
      filters.query = e.target.value;
      renderRoster(main);
      const next = document.getElementById('search-input');
      next.focus();
      next.setSelectionRange(pos, pos);
    });
    document.getElementById('group-select').addEventListener('change', (e) => { filters.group = e.target.value; render(); });
    document.getElementById('staff-select').addEventListener('change', (e) => { filters.staffRow = e.target.value ? Number(e.target.value) : null; render(); });
    main.querySelectorAll('[data-shift]').forEach((btn) => btn.addEventListener('click', () => { filters.shift = btn.dataset.shift; render(); }));
    main.querySelectorAll('[data-pin]').forEach((btn) => btn.addEventListener('click', () => {
      const r = Number(btn.dataset.pin);
      prefs.pinnedRow = prefs.pinnedRow === r ? null : r;
      savePrefs();
      showToast(prefs.pinnedRow ? 'Pinned as My Profile!' : 'Profile unpinned.');
      render();
    }));
    main.querySelectorAll('[data-open-day]').forEach((cell) => cell.addEventListener('click', () => {
      const [rowStr, dStr] = cell.dataset.openDay.split(':');
      openDayModal(Number(rowStr), Number(dStr));
    }));
  }

  function renderCalendar(main) {
    const dt = BASE.dates[calSelectedIdx];
    const todayIdx = detectTodayJan2027();
    const workingAll = allStaff().filter((s) => isOnDuty(s.days[calSelectedIdx]));
    const workingTls = workingAll.filter((s) => s.group === 'TL');
    const workingAgents = workingAll.filter((s) => s.group !== 'TL');
    const away = allStaff().filter((s) => !isOnDuty(s.days[calSelectedIdx]));
    const fms = floorManagersForDay(calSelectedIdx);

    const grouped = {};
    workingAgents.forEach((s) => {
      const sh = (s.days[calSelectedIdx] || '').trim();
      (grouped[sh] = grouped[sh] || []).push(s);
    });
    const shiftKeys = Object.keys(grouped).sort((a, b) => (SHIFT_ORDER.indexOf(a) === -1 ? 99 : SHIFT_ORDER.indexOf(a)) - (SHIFT_ORDER.indexOf(b) === -1 ? 99 : SHIFT_ORDER.indexOf(b)));

    main.innerHTML = `
      <div class="card col">
        <div class="row-between">
          <div>
            <div class="bold" style="font-size:16px;">January 2027 Team Calendar</div>
            <div class="tiny muted">Tap any day to see working Agents + TL</div>
          </div>
          ${todayIdx >= 0 ? `<button type="button" class="btn-sm btn-outline" id="cal-today-btn">Today</button>` : ''}
        </div>
        <div class="cal-weekdays">
          ${BASE.weekdays.map((wd, i) => `<div class="cal-wd ${i >= 5 ? 'wknd' : ''}">${wd}</div>`).join('')}
        </div>
        ${WEEKS.map((wk) => `
          <div class="cal-week">
            ${wk.map((dIdx, ci) => {
              if (dIdx === null) return '<div class="day-cell empty"></div>';
              const d = BASE.dates[dIdx];
              const w = allStaff().filter((s) => isOnDuty(s.days[dIdx]));
              const tCount = w.filter((s) => s.group === 'TL').length;
              const aCount = w.length - tCount;
              return `
                <div class="day-cell master-cell ${d.event ? 'event' : ''} ${dIdx === calSelectedIdx ? 'selected' : ''} ${dIdx === todayIdx ? 'today' : ''}" data-cal-day="${dIdx}">
                  <div class="dot-row">${d.event ? '<span class="dot ev"></span>' : ''}</div>
                  <span class="day-num ${ci >= 5 ? 'wknd' : ''}">${dIdx + 1}</span>
                  <span class="mc-count">${aCount}</span>
                  <span class="mc-tl">+${tCount} TL</span>
                </div>`;
            }).join('')}
          </div>`).join('')}
        <div class="tiny muted center">Green number = Agents/CCS working • "+TL" = Team Leaders working • Gold dot = Event</div>
      </div>

      <div class="card col">
        <div class="row-between wrap">
          <div>
            <div class="bold" style="font-size:16px;">${esc(dt.dateLabel)}-${BASE.year} (${esc(dt.dayOfWeek)}) ${dt.event ? `<span class="pill-badge gold">${esc(dt.event)}</span>` : ''}</div>
            <div class="small muted">On Duty: <strong>${workingAll.length}</strong> (${workingAgents.length} Agents/CCS + ${workingTls.length} TL)${fms.length ? ` • FM: <strong>${esc(fms.join(', '))}</strong>` : ''}</div>
          </div>
          <div class="row">
            <button type="button" class="btn-sm btn-green" id="copy-deploy-btn">Copy Lineup</button>
            <button type="button" class="btn-sm btn-primary" id="wa-deploy-btn">WhatsApp</button>
          </div>
        </div>
        <div class="sep"></div>
        ${workingTls.length ? `
          <div class="tiny bold" style="color:var(--gold);">TEAM LEADER (${workingTls.length})</div>
          ${workingTls.map((t) => `<div class="lineup-item"><span><strong>${esc(cleanName(t))}</strong> <span class="tiny muted">${esc(t.staffId)}</span></span><span class="shift-pill lg ${shiftClass(t.days[calSelectedIdx])}">${esc(t.days[calSelectedIdx])}</span></div>`).join('')}
        ` : ''}
        ${shiftKeys.map((sh) => `
          <div class="tiny bold" style="margin-top:6px;color:var(--text-muted);">${esc(sh)} (${grouped[sh].length})</div>
          ${grouped[sh].map((m) => {
            const ot = otText(state.otEntries[coord(m.row, calSelectedIdx)]);
            return `<div class="lineup-item"><span><strong>${esc(cleanName(m))}</strong> <span class="tiny muted">${esc(m.staffId)} • ${esc(m.group)}</span>${ot ? ` <span class="pill-badge" style="color:var(--teal);border-color:var(--teal-border);">OT ${esc(ot)}</span>` : ''}</span><span class="shift-pill lg ${shiftClass(sh)}">${esc(sh)}</span></div>`;
          }).join('')}
        `).join('')}
        ${away.length ? `
          <div class="tiny bold" style="margin-top:6px;color:var(--red-text);">OFF / LEAVE / PH (${away.length})</div>
          ${away.map((a) => `<div class="lineup-item"><span>${esc(cleanName(a))} <span class="tiny muted">${esc(a.staffId)} • ${esc(a.group)}</span></span><span class="shift-pill lg ${shiftClass(a.days[calSelectedIdx])}">${esc(a.days[calSelectedIdx])}</span></div>`).join('')}
        ` : ''}
      </div>`;

    document.getElementById('cal-today-btn')?.addEventListener('click', () => { calSelectedIdx = todayIdx; render(); });
    document.getElementById('copy-deploy-btn').addEventListener('click', () => copyText(buildDailyDeploymentText(calSelectedIdx), 'Daily deployment copied!'));
    document.getElementById('wa-deploy-btn').addEventListener('click', () => openWhatsApp(buildDailyDeploymentText(calSelectedIdx)));
    main.querySelectorAll('[data-cal-day]').forEach((c) => c.addEventListener('click', () => { calSelectedIdx = Number(c.dataset.calDay); render(); }));
  }

  function renderAdmin(main) {
    if (!admin.unlocked) {
      main.innerHTML = `
        <div class="card col" style="max-width:420px;margin:20px auto;">
          <div class="bold" style="font-size:17px;">Admin Mode Locked</div>
          <p class="small muted" style="margin:0;">Enter the roster PIN to edit shifts, manage leave notes, and build WhatsApp Leaders Reports. Edits save locally on this phone's browser.</p>
          <div>
            <label class="field-label" for="admin-pin-input">PIN</label>
            <input id="admin-pin-input" type="password" inputmode="numeric" placeholder="Enter PIN">
          </div>
          ${admin.lockError ? `<div class="tiny" style="color:var(--red-text);">${esc(admin.lockError)}</div>` : ''}
          <button type="button" class="btn-primary" id="admin-unlock-btn">Unlock Admin</button>
        </div>`;
      const unlock = () => {
        const val = document.getElementById('admin-pin-input').value.trim();
        if (val === ADMIN_PIN) {
          admin.unlocked = true;
          admin.lockError = '';
          refreshWaMessage();
          showToast('Admin unlocked!');
          render();
        } else {
          admin.lockError = 'Incorrect PIN.';
          render();
        }
      };
      document.getElementById('admin-unlock-btn').addEventListener('click', unlock);
      document.getElementById('admin-pin-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') unlock(); });
      return;
    }

    if (!admin.waMessage) refreshWaMessage();
    const staffAll = allStaff();
    const selStaff = staffAll.find((s) => s.row === admin.staffRow) || staffAll[0];
    const selCoord = coord(selStaff.row, admin.dayIdx);
    const curShift = selStaff.days[admin.dayIdx];
    const curNote = commentText(state.comments[selCoord]);
    const curOt = otText(state.otEntries[selCoord]);

    const cloudBanner = cloudStatus.isSignedIn
      ? (cloudStatus.isAdmin
        ? `<strong>Live Cloud Sync (Admin):</strong> ${esc(cloudStatus.userEmail)} • Edits sync instantly across Android &amp; iPhone.`
        : `<strong>Read-Only Cloud Account:</strong> ${esc(cloudStatus.userEmail)} • Viewing live roster; sign in as Admin to publish edits.`)
      : `<strong>Local mode:</strong> Tap <strong>Cloud Sync</strong> above to sign in with Google and sync live across Android &amp; iPhone.`;

    main.innerHTML = `
      <div class="notice-bar" style="${cloudStatus.isAdmin ? 'border-color:var(--green-border);background:var(--green-soft);color:#B9F6CA;' : ''}">${cloudBanner}</div>

      <div class="card col">
        <div class="row-between">
          <div class="bold" style="font-size:15px;">Quick Edit Shift, Note &amp; OT</div>
          <div class="row">
            <button type="button" class="btn-sm btn-outline" id="admin-reset-btn">Reset Jan</button>
            <button type="button" class="btn-sm btn-outline" id="admin-lock-btn">Lock</button>
          </div>
        </div>
        <div class="grid-2">
          <div>
            <label class="field-label" for="adm-staff">Staff</label>
            <select id="adm-staff">
              ${staffAll.map((s) => `<option value="${s.row}" ${s.row === selStaff.row ? 'selected' : ''}>${esc(cleanName(s))} (${esc(s.staffId)})</option>`).join('')}
            </select>
          </div>
          <div>
            <label class="field-label" for="adm-day">Date</label>
            <select id="adm-day">
              ${BASE.dates.map((d, i) => `<option value="${i}" ${i === admin.dayIdx ? 'selected' : ''}>${esc(d.dateLabel)} (${esc(d.dayOfWeek)})</option>`).join('')}
            </select>
          </div>
        </div>
        <div class="grid-2">
          <div>
            <label class="field-label" for="adm-shift">Shift Code</label>
            <select id="adm-shift">
              ${EDIT_SHIFTS.map((sh) => `<option value="${sh}" ${sh === curShift ? 'selected' : ''}>${sh}</option>`).join('')}
            </select>
          </div>
          <div>
            <label class="field-label" for="adm-ot">OT Time (Optional)</label>
            <input id="adm-ot" type="text" placeholder="e.g. 5pm-7pm" value="${esc(curOt)}">
          </div>
        </div>
        <div>
          <label class="field-label" for="adm-note">Reason / Cell Note (e.g. Fever)</label>
          <input id="adm-note" type="text" placeholder="Optional note for Leaders Report..." value="${esc(curNote)}">
        </div>
        <button type="button" class="btn-primary" id="adm-save-btn">Save Change</button>
      </div>

      <div class="card col" style="border-color: var(--green-border);">
        <div class="row-between">
          <div class="bold" style="font-size:15px;">${admin.waMode === 'leaders' ? 'WhatsApp Leaders Group Report' : 'WhatsApp Formal Reminder (ESS)'}</div>
          <span class="pill-badge ${admin.waMode === 'leaders' ? 'red' : 'green'}">${detectedUnplanned(admin.waDateIdx, admin.waType).length} staff</span>
        </div>
        <div class="seg">
          <button type="button" class="${admin.waMode === 'ess' ? 'active green' : ''}" data-wa-mode="ess">Staff ESS</button>
          <button type="button" class="${admin.waMode === 'leaders' ? 'active red' : ''}" data-wa-mode="leaders">Leaders Report</button>
        </div>
        ${admin.waMode === 'leaders' ? `
          <div class="row-between">
            <span class="small muted">Include headcount, Floor Mgr &amp; leave notes</span>
            <button type="button" class="btn-sm ${admin.waIncludeDetails ? 'btn-green' : 'btn-outline'}" id="wa-details-btn">${admin.waIncludeDetails ? 'Included' : 'Off'}</button>
          </div>
        ` : ''}
        <div class="grid-2">
          <div>
            <label class="field-label" for="wa-date">Date Scope</label>
            <select id="wa-date">
              <option value="" ${admin.waDateIdx === null ? 'selected' : ''}>All Dates (1–31 Jan)</option>
              ${BASE.dates.map((d, i) => `<option value="${i}" ${i === admin.waDateIdx ? 'selected' : ''}>${esc(d.dateLabel)} (${esc(d.dayOfWeek)})</option>`).join('')}
            </select>
          </div>
          <div>
            <label class="field-label" for="wa-type">Leave Type</label>
            <select id="wa-type">
              ${['ALL', 'MC', 'EL', 'CL', 'HL', 'MSR'].map((t) => `<option value="${t}" ${admin.waType === t ? 'selected' : ''}>${t === 'ALL' ? 'All Unplanned' : t}</option>`).join('')}
            </select>
          </div>
        </div>
        <div>
          <label class="field-label" for="wa-tl">${admin.waMode === 'leaders' ? 'Reported By' : 'Notify TL'}</label>
          <select id="wa-tl">
            ${['TL Mohd Ainol', 'TL Hazim', 'TL Zaidatul', 'Team Leader (TL)'].map((tl) => `<option value="${tl}" ${admin.waTl === tl ? 'selected' : ''}>${tl}</option>`).join('')}
          </select>
        </div>
        <textarea id="wa-msg">${esc(admin.waMessage)}</textarea>
        <div class="grid-3">
          <button type="button" class="btn-outline" id="wa-reset-btn">Reset</button>
          <button type="button" class="btn-green" id="wa-copy-btn">Copy</button>
          <button type="button" class="btn-primary" id="wa-send-btn">WhatsApp</button>
        </div>
      </div>

      ${state.logs.length ? `
        <div class="card col">
          <div class="bold" style="font-size:15px;">Recent Changes (${state.logs.length})</div>
          ${state.logs.slice(0, 15).map((l) => {
            const txt = typeof l === 'string'
              ? l
              : `${l.timeText || ''} • ${l.staff || ''} (${l.date || ''}): ${l.from || ''} → ${l.to || ''}${l.detail ? ` [${l.detail}]` : ''}`;
            return `<div class="lineup-item"><span class="small">${esc(txt)}</span></div>`;
          }).join('')}
        </div>
      ` : ''}`;

    document.getElementById('admin-lock-btn').addEventListener('click', () => { admin.unlocked = false; render(); });
    document.getElementById('admin-reset-btn').addEventListener('click', async () => {
      if (confirm('Restore all shifts and clear notes/OT back to January 2027 default?')) {
        localStorage.removeItem(STORAGE_KEY);
        Object.assign(state, loadState());
        saveState();
        refreshWaMessage();
        const pushed = await pushStateToCloud();
        showToast(pushed ? 'Roster reset & synced to cloud!' : 'Roster reset locally.');
        render();
      }
    });
    document.getElementById('adm-staff').addEventListener('change', (e) => { admin.staffRow = Number(e.target.value); render(); });
    document.getElementById('adm-day').addEventListener('change', (e) => { admin.dayIdx = Number(e.target.value); render(); });
    document.getElementById('adm-save-btn').addEventListener('click', async () => {
      const sh = document.getElementById('adm-shift').value;
      const note = document.getElementById('adm-note').value.trim();
      const ot = document.getElementById('adm-ot').value.trim();
      const target = allStaff().find((s) => s.row === admin.staffRow);
      const old = target.days[admin.dayIdx];
      target.days[admin.dayIdx] = sh;
      const k = coord(target.row, admin.dayIdx);
      const author = cloudStatus.userEmail || 'Web Admin';
      if (note) {
        state.comments[k] = {
          author: author.slice(0, 120),
          staff: `${cleanName(target)} (${BASE.dates[admin.dayIdx].dateLabel})`.slice(0, 120),
          text: note.slice(0, 500)
        };
      } else {
        delete state.comments[k];
      }
      if (ot) {
        state.otEntries[k] = {
          timeRange: ot.slice(0, 80),
          hours: parseOtHours(ot),
          updatedBy: author.slice(0, 120),
          note: ''
        };
      } else {
        delete state.otEntries[k];
      }
      const logText = `${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })} • ${cleanName(target)} (${BASE.dates[admin.dayIdx].dateLabel}): ${old} → ${sh}${note ? ` [${note}]` : ''}`;
      state.logs.unshift({
        timestamp: Date.now(),
        timeText: new Date().toLocaleString(),
        type: 'SHIFT',
        staff: cleanName(target),
        unit: target.group,
        date: `${BASE.dates[admin.dayIdx].dateLabel} (${BASE.dates[admin.dayIdx].dayOfWeek})`,
        from: old,
        to: sh,
        detail: note ? `Note: ${note}` : (ot ? `OT: ${ot}` : '')
      });
      state.logs = state.logs.slice(0, 100);
      saveState();
      refreshWaMessage();
      const pushed = await pushStateToCloud();
      showToast(pushed ? 'Saved & synced to all devices!' : 'Saved locally on this device.');
      render();
    });

    main.querySelectorAll('[data-wa-mode]').forEach((b) => b.addEventListener('click', () => { admin.waMode = b.dataset.waMode; refreshWaMessage(); render(); }));
    document.getElementById('wa-details-btn')?.addEventListener('click', () => { admin.waIncludeDetails = !admin.waIncludeDetails; refreshWaMessage(); render(); });
    document.getElementById('wa-date').addEventListener('change', (e) => { admin.waDateIdx = e.target.value === '' ? null : Number(e.target.value); refreshWaMessage(); render(); });
    document.getElementById('wa-type').addEventListener('change', (e) => { admin.waType = e.target.value; refreshWaMessage(); render(); });
    document.getElementById('wa-tl').addEventListener('change', (e) => { admin.waTl = e.target.value; refreshWaMessage(); render(); });
    document.getElementById('wa-msg').addEventListener('input', (e) => { admin.waMessage = e.target.value; });
    document.getElementById('wa-reset-btn').addEventListener('click', () => { refreshWaMessage(); showToast('Message regenerated.'); render(); });
    document.getElementById('wa-copy-btn').addEventListener('click', () => copyText(admin.waMessage, admin.waMode === 'leaders' ? 'Leaders Report copied!' : 'Reminder copied!'));
    document.getElementById('wa-send-btn').addEventListener('click', () => openWhatsApp(admin.waMessage));
  }

  function openDayModal(staffRow, dayIdx) {
    const staff = allStaff().find((s) => s.row === staffRow);
    if (!staff) return;
    const dt = BASE.dates[dayIdx];
    const code = staff.days[dayIdx];
    const note = commentText(state.comments[coord(staff.row, dayIdx)]);
    const ot = otText(state.otEntries[coord(staff.row, dayIdx)]);
    const fms = floorManagersForDay(dayIdx);
    const colleagues = allStaff().filter((s) => s.row !== staff.row && isOnDuty(s.days[dayIdx]));

    const root = document.getElementById('modal-root');
    root.innerHTML = `
      <div class="modal-backdrop" id="modal-bg">
        <div class="modal-sheet" role="dialog" aria-modal="true">
          <div class="row-between">
            <div>
              <div class="bold" style="font-size:16px;">${esc(cleanName(staff))} <span class="pill-badge id">${esc(staff.staffId)}</span></div>
              <div class="tiny" style="color:var(--gold);">${esc(staff.fullName)}</div>
            </div>
            <button type="button" class="btn-sm btn-outline" id="modal-close">✕</button>
          </div>
          <div class="sep"></div>
          <div class="row-between">
            <div>
              <div class="bold">${esc(dt.dateLabel)}-${BASE.year} (${esc(dt.dayOfWeek)})</div>
              <div class="tiny muted">${esc(staff.group)}${dt.event ? ` • ${esc(dt.event)}` : ''}</div>
            </div>
            <span class="shift-pill lg ${shiftClass(code)}">${esc(code)}</span>
          </div>
          ${fms.length ? `<div class="card-muted small"><strong>Floor Manager:</strong> ${esc(fms.join(', '))}</div>` : ''}
          ${ot ? `<div class="card-muted small" style="border-color:var(--teal-border);"><strong>OT:</strong> ${esc(ot)}</div>` : ''}
          ${note ? `<div class="card-muted small" style="border-color:var(--gold-border);"><strong>Note:</strong> ${esc(note)}</div>` : ''}
          <div class="tiny bold muted">WORKING SAME DAY (${colleagues.length})</div>
          <div class="card-muted" style="max-height:190px;overflow-y:auto;">
            ${colleagues.map((c) => `<div class="lineup-item"><span class="small">${esc(cleanName(c))} <span class="tiny muted">${esc(c.group)}</span></span><span class="shift-pill lg ${shiftClass(c.days[dayIdx])}">${esc(c.days[dayIdx])}</span></div>`).join('') || '<div class="small muted">No colleagues on duty.</div>'}
          </div>
          <div class="grid-2">
            <button type="button" class="btn-outline" id="modal-edit-btn">Edit in Admin</button>
            <button type="button" class="btn-primary" id="modal-ok-btn">Done</button>
          </div>
        </div>
      </div>`;
    const close = () => { root.innerHTML = ''; };
    document.getElementById('modal-close').addEventListener('click', close);
    document.getElementById('modal-ok-btn').addEventListener('click', close);
    document.getElementById('modal-bg').addEventListener('click', (e) => { if (e.target.id === 'modal-bg') close(); });
    document.getElementById('modal-edit-btn').addEventListener('click', () => {
      admin.staffRow = staff.row;
      admin.dayIdx = dayIdx;
      tab = 'admin';
      close();
      render();
    });
  }

  // Bottom nav
  document.querySelectorAll('.nav-btn').forEach((btn) => {
    btn.addEventListener('click', () => { tab = btn.dataset.tab; render(); });
  });

  // PWA install prompt
  const installBtn = document.getElementById('install-hint-btn');
  const isIosDevice = /iphone|ipad|ipod/i.test(navigator.userAgent);
  const isInstalled = window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone;
  if (isIosDevice && !isInstalled) {
    installBtn.hidden = false;
    installBtn.addEventListener('click', () => {
      alert('To install on iPhone/iPad:\n1. Open this link in Safari\n2. Tap the Share button\n3. Choose "Add to Home Screen"');
    });
  }
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    deferredPrompt = e;
    installBtn.hidden = false;
    installBtn.onclick = async () => {
      deferredPrompt.prompt();
      await deferredPrompt.userChoice;
      deferredPrompt = null;
      installBtn.hidden = true;
    };
  });

  function buildCloudPayload() {
    const cleanComments = {};
    Object.entries(state.comments || {}).slice(0, 500).forEach(([k, v]) => {
      if (typeof v === 'string') {
        if (v.trim()) cleanComments[k] = { author: 'Web Admin', staff: '', text: v.trim().slice(0, 500) };
      } else if (v && v.text) {
        cleanComments[k] = {
          author: String(v.author || 'Web Admin').slice(0, 120),
          staff: String(v.staff || '').slice(0, 120),
          text: String(v.text).slice(0, 500)
        };
      }
    });
    const cleanOt = {};
    Object.entries(state.otEntries || {}).slice(0, 500).forEach(([k, v]) => {
      if (typeof v === 'string') {
        if (v.trim()) cleanOt[k] = { timeRange: v.trim().slice(0, 80), hours: parseOtHours(v), updatedBy: 'Web Admin', note: '' };
      } else if (v && v.timeRange) {
        cleanOt[k] = {
          timeRange: String(v.timeRange).slice(0, 80),
          hours: Number(v.hours) || 0,
          updatedBy: String(v.updatedBy || 'Web Admin').slice(0, 120),
          note: String(v.note || '').slice(0, 300)
        };
      }
    });
    const normalizeStaff = (arr) => arr.map((s) => ({
      row: Number(s.row),
      group: String(s.group || '').slice(0, 40),
      name: String(s.name || '').slice(0, 120),
      days: (s.days || []).slice(0, 31).map((d) => String(d || 'OFF').slice(0, 20)),
      stats: (s.stats || []).slice(0, 25).map((n) => Number(n) || 0)
    }));
    const normalizeLogs = (state.logs || []).slice(0, 100).map((l) =>
      typeof l === 'string'
        ? { timestamp: Date.now(), timeText: '', type: 'SHIFT', staff: '', unit: '', date: '', from: '', to: '', detail: l.slice(0, 300) }
        : {
            timestamp: Number(l.timestamp) || Date.now(),
            timeText: String(l.timeText || '').slice(0, 60),
            type: String(l.type || 'SHIFT').slice(0, 24),
            staff: String(l.staff || '').slice(0, 120),
            unit: String(l.unit || '').slice(0, 40),
            date: String(l.date || '').slice(0, 60),
            from: String(l.from || '').slice(0, 40),
            to: String(l.to || '').slice(0, 40),
            detail: String(l.detail || '').slice(0, 300)
          }
    );
    return {
      mainRows: normalizeStaff(state.mainRows),
      ccsTlRows: normalizeStaff(state.ccsTlRows),
      floorManagerRows: (state.floorManagerRows || []).slice(0, 10).map((fm) => ({
        label: String(fm.label || '').slice(0, 80),
        days: (fm.days || []).slice(0, 31).map((d) => String(d || '').slice(0, 40))
      })),
      comments: cleanComments,
      otEntries: cleanOt,
      changeLogs: normalizeLogs
    };
  }

  async function pushStateToCloud() {
    if (!window.AGRO_CLOUD || !cloudStatus.isSignedIn || !cloudStatus.isAdmin) return false;
    const res = await window.AGRO_CLOUD.saveCloudRoster(buildCloudPayload());
    return !!(res && res.ok);
  }

  function applyRemoteRoster(remote) {
    if (!remote) return;
    const baseByRow = {};
    [...BASE.mainRows, ...BASE.ccsTlRows].forEach((b) => { baseByRow[b.row] = b; });
    const enrich = (arr) => (arr || []).map((r) => {
      const ref = baseByRow[r.row] || {};
      return {
        row: r.row,
        group: r.group || ref.group || '',
        name: r.name || ref.name || '',
        staffId: ref.staffId || '',
        fullName: ref.fullName || '',
        days: Array.isArray(r.days) ? r.days : (ref.days || []),
        stats: Array.isArray(r.stats) ? r.stats : (ref.stats || [])
      };
    });
    if (Array.isArray(remote.mainRows) && remote.mainRows.length) state.mainRows = enrich(remote.mainRows);
    if (Array.isArray(remote.ccsTlRows) && remote.ccsTlRows.length) state.ccsTlRows = enrich(remote.ccsTlRows);
    if (Array.isArray(remote.floorManagerRows) && remote.floorManagerRows.length) state.floorManagerRows = remote.floorManagerRows;
    state.comments = remote.comments || {};
    state.otEntries = remote.otEntries || {};
    state.logs = Array.isArray(remote.changeLogs) ? remote.changeLogs : [];
    saveState();
    refreshWaMessage();
    render();
  }

  function updateCloudButton() {
    const btn = document.getElementById('cloud-auth-btn');
    if (!btn) return;
    if (cloudStatus.isSignedIn) {
      btn.textContent = cloudStatus.isAdmin ? 'Admin ✓' : 'Synced ✓';
      btn.title = `${cloudStatus.userEmail} — ${cloudStatus.statusText} (Tap to sign out)`;
    } else {
      btn.textContent = 'Sign In';
      btn.title = 'Sign in with Google for live cloud sync';
    }
  }

  document.getElementById('cloud-auth-btn')?.addEventListener('click', async () => {
    if (!window.AGRO_CLOUD) {
      showToast('Cloud sync requires internet connection.');
      return;
    }
    if (cloudStatus.isSignedIn) {
      if (confirm(`Signed in as ${cloudStatus.userEmail}\nRole: ${cloudStatus.isAdmin ? 'Cloud Admin' : 'Read-Only Viewer'}\nStatus: ${cloudStatus.statusText}\n\nSign out?`)) {
        await window.AGRO_CLOUD.signOutGoogle();
        showToast('Signed out from cloud sync.');
      }
    } else {
      await window.AGRO_CLOUD.signInGoogle();
    }
  });

  function attachCloudSync() {
    if (!window.AGRO_CLOUD) return false;
    window.AGRO_CLOUD.init({
      onStatus(status) {
        cloudStatus = { ...cloudStatus, ...status };
        updateCloudButton();
        if (tab === 'admin') render();
      },
      onRemoteRoster(data) {
        applyRemoteRoster(data);
      }
    });
    return true;
  }

  if (!attachCloudSync()) {
    let retries = 0;
    const timer = setInterval(() => {
      if (attachCloudSync() || ++retries > 20) clearInterval(timer);
    }, 250);
  }

  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }

  render();
})();
