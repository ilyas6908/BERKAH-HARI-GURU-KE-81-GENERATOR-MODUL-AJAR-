(function (global) {
  "use strict";

  var S = global.SimStore;
  var I = global.SimIcons;
  var Core = global.SimCoreModules;
  var Ops = global.SimOpsModules;

  var APP_VERSION = "2.12.0";
  var APP_BUILD = 28;
  var APP_SERIES = "v" + APP_VERSION + " • Build " + APP_BUILD;
  var MAX_IMG_BYTES = 10 * 1024 * 1024;

  function isSafeImg(v) {
    return typeof v === "string" && /^data:image\/(png|jpeg|jpg|webp);base64,[A-Za-z0-9+/=]+$/i.test(v);
  }

  // =========================================================================
  // WORKSPACE CONTROLLER (10 LIVE MODULES COVERING ALL 44 MENUS)
  // =========================================================================
  var WS_TABS = [
    { id: "rpp", label: "RPP+ & Perangkat", ico: "sparkles" },
    { id: "students", label: "Siswa & Buku Induk", ico: "users" },
    { id: "attendance", label: "Presensi & QR", ico: "camera" },
    { id: "gradebook", label: "Nilai, Katrol & LJK", ico: "sliders" },
    { id: "questionbank", label: "Bank Soal & CBT", ico: "help" },
    { id: "habits_wali", label: "7 Kebiasaan, BK & Wali", ico: "sprout" },
    { id: "waka", label: "Waka Akademik", ico: "clock" },
    { id: "tu_ops", label: "GTK, Surat & Kas BOS", ico: "briefcase" },
    { id: "toolkit", label: "Alat Kelas", ico: "zap" },
    { id: "governance", label: "Tata Kelola & Backup", ico: "shield" }
  ];

  var wsCtx = {
    activeId: "rpp",
    subTab: "editor",
    editingId: null,
    cpDraft: null,
    attDate: S.todayIso(),
    habDate: S.todayIso(),
    ljkKey: "ABCDABCDAB",
    wheelPool: null,
    timerSec: 300,
    timerHandle: null,
    setSubTab: function (sub) {
      wsCtx.subTab = sub;
      renderWorkspace();
    },
    render: function () { renderWorkspace(); }
  };

  function openWorkspace(wsId, subTab, scrollToIt) {
    wsCtx.activeId = wsId || "rpp";
    if (subTab) wsCtx.subTab = subTab;
    else wsCtx.subTab = wsId === "rpp" ? "editor" : wsId === "attendance" ? "daily" : wsId === "gradebook" ? "rekap" : wsId === "habits_wali" ? "habits" : wsId === "waka" ? "jadwal" : wsId === "tu_ops" ? "gtk" : wsId === "toolkit" ? "wheel" : wsId === "governance" ? "exec" : "main";
    renderWorkspace();
    if (scrollToIt !== false) {
      var el = document.getElementById("workspace-aktif");
      if (el) el.scrollIntoView({ behavior: "smooth", block: "start" });
    }
  }

  function renderWorkspace() {
    var navEl = document.getElementById("wsNavStrip");
    var bodyEl = document.getElementById("wsBody");
    var titleEl = document.getElementById("wsActiveTitle");
    if (!navEl || !bodyEl) return;

    navEl.innerHTML = WS_TABS.map(function (t) {
      var act = t.id === wsCtx.activeId;
      return '<button type="button" class="ws-tab-btn ' + (act ? "is-active" : "") + '" data-ws-id="' + t.id + '">' +
        I.get(t.ico, 15) + ' <span>' + S.esc(t.label) + '</span></button>';
    }).join("");

    navEl.querySelectorAll("[data-ws-id]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        openWorkspace(btn.getAttribute("data-ws-id"), null, false);
      });
    });

    var activeTab = WS_TABS.find(function (t) { return t.id === wsCtx.activeId; }) || WS_TABS[0];
    if (titleEl) titleEl.textContent = activeTab.label;

    var renderer = Core[wsCtx.activeId] || Ops[wsCtx.activeId];
    if (renderer) renderer(bodyEl, wsCtx);
  }

  global.SimOpenWorkspace = openWorkspace;

  // =========================================================================
  // THEME & ACCENT
  // =========================================================================
  var htmlEl = document.documentElement;
  function applyTheme(theme) {
    var isDark = theme !== "light";
    htmlEl.setAttribute("data-theme", isDark ? "dark" : "light");
    var lbl = document.getElementById("themeToggleLabel");
    var cTit = document.getElementById("themeCardTitle");
    var cDesc = document.getElementById("themeCardDesc");
    var cBtn = document.getElementById("themeCardBtnLabel");
    if (lbl) lbl.textContent = isDark ? "Mode Terang" : "Mode Gelap";
    if (cTit) cTit.textContent = isDark ? "Mode Gelap Malam Aktif" : "Mode Terang Siang Aktif";
    if (cDesc) cDesc.textContent = isDark ? "Kontras rendah cahaya untuk kenyamanan menyusun perangkat ajar di malam hari." : "Tampilan bersih dan cerah seperti kertas editorial untuk aktivitas kerja siang hari.";
    if (cBtn) cBtn.textContent = isDark ? "Beralih ke Terang" : "Beralih ke Gelap";
    try { localStorage.setItem("ajarmerdeka_theme", isDark ? "dark" : "light"); } catch (e) {}
  }

  applyTheme((function () { try { return localStorage.getItem("ajarmerdeka_theme") || "light"; } catch (e) { return "light"; } })());
  htmlEl.setAttribute("data-accent", S.getState().accentTheme || "teal");

  [document.getElementById("themeToggleBtn"), document.getElementById("themeCardToggleBtn"), document.getElementById("overflowThemeBtn")].filter(Boolean).forEach(function (b) {
    b.addEventListener("click", function () {
      applyTheme(htmlEl.getAttribute("data-theme") === "dark" ? "light" : "dark");
    });
  });

  // Topbar Overflow Menu (Mobile-Friendly Smart Navigation)
  var overflowBtn = document.getElementById("navOverflowBtn");
  var overflowMenu = document.getElementById("navOverflowMenu");
  if (overflowBtn && overflowMenu) {
    overflowBtn.addEventListener("click", function (e) {
      e.stopPropagation();
      overflowMenu.classList.toggle("is-open");
    });
    document.addEventListener("click", function (e) {
      if (!overflowMenu.contains(e.target) && e.target !== overflowBtn) overflowMenu.classList.remove("is-open");
    });
    overflowMenu.querySelectorAll("a, button").forEach(function (item) {
      item.addEventListener("click", function () { overflowMenu.classList.remove("is-open"); });
    });
  }

  // Hero Typing Effect
  var phrases = [
    "RPP+ & LKPD Pro+ Deep Learning",
    "Buku Nilai KKTP & Katrol 5 Metode",
    "Ujian Online CBT & Koreksi LJK",
    "Presensi QR + Matriks 1–31 & WA Ortu",
    "Waka Akademik Anti-Bentrok 3-Arah",
    "Tata Usaha, Kas BOS & Surat Kop Resmi"
  ];
  var typingEl = document.getElementById("typingText");
  var pIdx = 0, cIdx = 0, deleting = false;
  function tickTyping() {
    if (!typingEl) return;
    var ph = phrases[pIdx];
    if (!deleting) {
      cIdx++;
      typingEl.textContent = ph.slice(0, cIdx);
      if (cIdx === ph.length) { deleting = true; setTimeout(tickTyping, 1600); return; }
      setTimeout(tickTyping, 62);
    } else {
      cIdx--;
      typingEl.textContent = ph.slice(0, cIdx);
      if (cIdx === 0) { deleting = false; pIdx = (pIdx + 1) % phrases.length; setTimeout(tickTyping, 280); return; }
      setTimeout(tickTyping, 34);
    }
  }
  tickTyping();

  // =========================================================================
  // MULTI-SCHOOL IDENTITY SYNC & AVATAR
  // =========================================================================
  var avatarInput = document.getElementById("avatarNameInput");
  var avatarBadge = document.getElementById("avatarBadge");
  var avatarDisplayName = document.getElementById("avatarDisplayName");
  var avatarMeta = document.getElementById("avatarMeta");
  var avatarPhotoInput = document.getElementById("avatarPhotoInput");
  var avatarPhotoRemoveBtn = document.getElementById("avatarPhotoRemoveBtn");
  var teacherPhoto = null;
  try {
    var storedP = localStorage.getItem(S.PHOTO_KEY);
    if (isSafeImg(storedP)) teacherPhoto = storedP;
  } catch (e) {}

  function computeInitials(name) {
    var parts = (name || "").split(/[\s,]+/).map(function (s) { return s.replace(/[^a-zA-Z0-9]/g, "").trim(); }).filter(Boolean);
    if (!parts.length) return "SM";
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
    return (parts[0][0] + parts[1][0]).toUpperCase();
  }

  function updateAvatar() {
    if (!avatarInput || !avatarBadge) return;
    var val = avatarInput.value.trim();
    var ini = computeInitials(val);
    if (avatarDisplayName) avatarDisplayName.textContent = val || "Nama Belum Diisi";
    avatarBadge.textContent = "";
    if (isSafeImg(teacherPhoto)) {
      var img = document.createElement("img");
      img.src = teacherPhoto;
      img.alt = "Foto Guru";
      img.style.width = "100%"; img.style.height = "100%"; img.style.objectFit = "cover";
      avatarBadge.appendChild(img);
      if (avatarMeta) avatarMeta.textContent = "Foto profil aktif • Inisial cadangan: " + ini;
      if (avatarPhotoRemoveBtn) avatarPhotoRemoveBtn.style.display = "inline-flex";
    } else {
      avatarBadge.textContent = ini;
      if (avatarMeta) avatarMeta.textContent = "Inisial otomatis: " + ini;
      if (avatarPhotoRemoveBtn) avatarPhotoRemoveBtn.style.display = "none";
    }
  }

  if (avatarPhotoInput) {
    avatarPhotoInput.addEventListener("change", function (e) {
      var file = e.target.files && e.target.files[0];
      if (!file || !file.type.startsWith("image/") || file.size > MAX_IMG_BYTES) return;
      var r = new FileReader();
      r.onload = function (ev) {
        var im = new Image();
        im.onload = function () {
          var size = 256, side = Math.min(im.width, im.height);
          var c = document.createElement("canvas"); c.width = size; c.height = size;
          c.getContext("2d").drawImage(im, (im.width - side) / 2, (im.height - side) / 2, side, side, 0, 0, size, size);
          teacherPhoto = c.toDataURL("image/jpeg", 0.86);
          try { localStorage.setItem(S.PHOTO_KEY, teacherPhoto); } catch (err) {}
          updateAvatar();
        };
        im.src = String(ev.target.result);
      };
      r.readAsDataURL(file);
    });
  }
  if (avatarPhotoRemoveBtn) {
    avatarPhotoRemoveBtn.addEventListener("click", function () {
      teacherPhoto = null;
      try { localStorage.removeItem(S.PHOTO_KEY); } catch (e) {}
      updateAvatar();
    });
  }
  if (avatarInput) avatarInput.addEventListener("input", updateAvatar);

  function refreshSchoolIdentity() {
    var st = S.getState();
    var sc = st.school || {};
    var schoolName = (sc.schoolName || "").trim();
    var npsn = (sc.npsn || "").trim();
    var teacherName = (sc.teacherName || "").trim();
    var principalName = (sc.principalName || "").trim();
    var hasSchool = Boolean(schoolName);
    var dynamicTitle = schoolName ? "SIM " + schoolName : (teacherName ? "SIM " + teacherName : "SIM Sekolah");

    var bt = document.querySelector(".brand-title"); if (bt) bt.textContent = dynamicTitle;
    var ht = document.querySelector(".gradient-text-hero"); if (ht) ht.textContent = dynamicTitle;
    var bs = document.getElementById("brandSub"); if (bs) bs.textContent = hasSchool ? (npsn ? schoolName + " • NPSN " + npsn : schoolName) : "MULTI-SEKOLAH • ATUR IDENTITAS SEKOLAH";
    document.title = dynamicTitle + " — Sistem Informasi Manajemen Sekolah";

    var logo = null;
    try { logo = localStorage.getItem(S.SCHOOL_LOGO_KEY); } catch (e) {}
    var logoImg = document.getElementById("brandLogoImg");
    var rmLogoBtn = document.getElementById("removeSchoolLogoBtn");
    if (logoImg) logoImg.src = isSafeImg(logo) ? logo : "icons/icon-192.png";
    if (rmLogoBtn) rmLogoBtn.style.display = isSafeImg(logo) ? "inline-flex" : "none";

    var heroSchoolText = document.getElementById("heroSchoolText");
    if (heroSchoolText) heroSchoolText.textContent = hasSchool ? schoolName : "semua satuan pendidikan di Indonesia (Multi-Sekolah)";

    var statSchoolLabel = document.getElementById("statSchoolLabel");
    var statSchoolNpsn = document.getElementById("statSchoolNpsn");
    var statSchoolNote = document.getElementById("statSchoolNote");
    if (statSchoolLabel) statSchoolLabel.textContent = hasSchool && npsn ? "NPSN Sekolah" : "Identitas Sekolah";
    if (statSchoolNpsn) statSchoolNpsn.textContent = hasSchool ? (npsn || "Aktif") : "Multi-Sekolah";
    if (statSchoolNote) statSchoolNote.textContent = hasSchool ? schoolName : "Klik untuk atur nama sekolah, NPSN & guru";

    var p1 = document.getElementById("partnerSchoolText1"), p2 = document.getElementById("partnerSchoolText2");
    if (p1) p1.textContent = schoolName || "Multi-Sekolah";
    if (p2) p2.textContent = schoolName || "Multi-Sekolah";

    var metaCode = document.getElementById("editorialMetaCode");
    if (metaCode) {
      metaCode.textContent = "";
      var lines = [
        "// Identitas Sekolah Aktif",
        '"sekolah": ' + JSON.stringify(schoolName || "Mode Multi-Sekolah") + ",",
        '"npsn": ' + JSON.stringify(npsn || "-") + ",",
        '"guru": ' + JSON.stringify(teacherName || "-") + ",",
        '"kepsek": ' + JSON.stringify(principalName || "-") + ",",
        '"modulAktif": ' + Ops.ALL_MENUS.length + ",",
        '"versi": ' + JSON.stringify(APP_SERIES)
      ];
      metaCode.textContent = lines.join("\n");
    }

    var footerAttr = document.getElementById("footerAttribution");
    if (footerAttr) footerAttr.textContent = "Developed by Ilyas Auliya Alqarany @" + new Date().getFullYear();
    var footerSchool = document.getElementById("footerSchoolLine");
    if (footerSchool) footerSchool.textContent = hasSchool ? (schoolName + (npsn ? " • NPSN: " + npsn : "") + (sc.address ? " • " + sc.address : "")) : "Platform Multi-Sekolah • Permendikdasmen No. 10 & 13/2025 • BSKAP No. 046/H/KR/2025";
    var footerTeacher = document.getElementById("footerTeacherLine");
    if (footerTeacher) {
      var parts = [];
      if (teacherName) parts.push("Guru: " + teacherName + (sc.teacherNip ? " (NIP. " + sc.teacherNip + ")" : ""));
      if (principalName) parts.push("Kepsek: " + principalName + (sc.principalNip ? " (NIP. " + sc.principalNip + ")" : ""));
      footerTeacher.textContent = parts.length ? parts.join(" • ") : "Klik 'Atur Sekolah' untuk mengatur nama sekolah, NPSN, guru & kepala sekolah.";
    }

    var waMsg = "Halo Admin SIM Sekolah (08315882350) [" + APP_SERIES + "]" + (hasSchool ? " dari " + schoolName : "") + ", saya ingin bertanya.";
    var waUrl = "https://wa.me/628315882350?text=" + encodeURIComponent(waMsg);
    var wa1 = document.getElementById("waAdminChipLink"), wa2 = document.getElementById("waSendLink");
    if (wa1) wa1.href = waUrl;
    if (wa2) wa2.href = waUrl;

    if (avatarInput && teacherName && !avatarInput.value.trim()) { avatarInput.value = teacherName; updateAvatar(); }
    else updateAvatar();

    // Update live dashboard counters
    var mTotal = document.getElementById("statTotalMenus"); if (mTotal) mTotal.textContent = String(Ops.ALL_MENUS.length);
    var hCta = document.getElementById("heroMenuCta"); if (hCta) hCta.textContent = "Jelajahi Semua Menu (" + Ops.ALL_MENUS.length + ")";
    var sStu = document.getElementById("statDataStudents"); if (sStu) sStu.textContent = String(st.students.length) + " Siswa • " + st.documents.length + " Dok";
  }

  global.SimAppRefreshIdentity = refreshSchoolIdentity;

  // School Identity Modal
  var schoolModal = document.getElementById("schoolModalBackdrop");
  function openSchoolModal() {
    var sc = S.getState().school || {};
    document.getElementById("inputSchoolName").value = sc.schoolName || "";
    document.getElementById("inputSchoolNpsn").value = sc.npsn || "";
    document.getElementById("inputSchoolAddress").value = sc.address || "";
    document.getElementById("inputTeacherName").value = sc.teacherName || "";
    document.getElementById("inputTeacherNip").value = sc.teacherNip || "";
    document.getElementById("inputPrincipalName").value = sc.principalName || "";
    document.getElementById("inputPrincipalNip").value = sc.principalNip || "";
    if (schoolModal) schoolModal.classList.add("is-open");
  }
  function closeSchoolModal() { if (schoolModal) schoolModal.classList.remove("is-open"); }

  [document.getElementById("openSchoolModalBtn"), document.getElementById("overflowSchoolBtn"), document.getElementById("brandSub"), document.getElementById("schoolStatCard")].filter(Boolean).forEach(function (el) {
    el.addEventListener("click", function (e) { e.preventDefault(); e.stopPropagation(); openSchoolModal(); });
    if (el.id === "schoolStatCard") {
      el.addEventListener("keydown", function (e) {
        if (e.key === "Enter" || e.key === " ") { e.preventDefault(); openSchoolModal(); }
      });
    }
  });
  document.getElementById("schoolModalClose")?.addEventListener("click", closeSchoolModal);
  document.getElementById("schoolIdentityForm")?.addEventListener("submit", function (e) {
    e.preventDefault();
    S.mutate(function (s) {
      s.school.schoolName = document.getElementById("inputSchoolName").value.trim();
      s.school.npsn = document.getElementById("inputSchoolNpsn").value.trim();
      s.school.address = document.getElementById("inputSchoolAddress").value.trim();
      s.school.teacherName = document.getElementById("inputTeacherName").value.trim();
      s.school.teacherNip = document.getElementById("inputTeacherNip").value.trim();
      s.school.principalName = document.getElementById("inputPrincipalName").value.trim();
      s.school.principalNip = document.getElementById("inputPrincipalNip").value.trim();
    }, "Perbarui Identitas Sekolah");
    closeSchoolModal();
  });
  document.getElementById("resetSchoolBtn")?.addEventListener("click", function () {
    try { localStorage.removeItem(S.SCHOOL_LOGO_KEY); } catch (e) {}
    S.mutate(function (s) {
      s.school.schoolName = ""; s.school.npsn = ""; s.school.address = "";
      s.school.teacherName = ""; s.school.teacherNip = ""; s.school.principalName = ""; s.school.principalNip = "";
    }, "Reset Mode Multi-Sekolah");
    closeSchoolModal();
  });
  document.getElementById("inputSchoolLogo")?.addEventListener("change", function (e) {
    var f = e.target.files && e.target.files[0];
    if (!f || !f.type.startsWith("image/") || f.size > MAX_IMG_BYTES) return;
    var r = new FileReader();
    r.onload = function (ev) {
      var im = new Image();
      im.onload = function () {
        var sz = 128, side = Math.min(im.width, im.height);
        var c = document.createElement("canvas"); c.width = sz; c.height = sz;
        c.getContext("2d").drawImage(im, (im.width - side) / 2, (im.height - side) / 2, side, side, 0, 0, sz, sz);
        try { localStorage.setItem(S.SCHOOL_LOGO_KEY, c.toDataURL("image/png")); } catch (err) {}
        refreshSchoolIdentity();
      };
      im.src = String(ev.target.result);
    };
    r.readAsDataURL(f);
  });
  document.getElementById("removeSchoolLogoBtn")?.addEventListener("click", function () {
    try { localStorage.removeItem(S.SCHOOL_LOGO_KEY); } catch (e) {}
    refreshSchoolIdentity();
  });

  // =========================================================================
  // 5-ROLE PORTAL HUB & 44 COMPLETE INTERACTIVE MENU CATALOG
  // =========================================================================
  var PORTALS = [
    { id: "ADMIN", ico: "shield", title: "Portal Admin Lembaga", shortLabel: "Admin", desc: "Kelola PIN 5 portal, Kode Pemulihan, Audit Log, Kesehatan Data, 8 SNP & Tutup Tahun.", requiresPin: true, filterCat: "Portal & Tata Kelola", ws: "governance", sub: "exec" },
    { id: "KEPALA_SEKOLAH", ico: "graduation", title: "Portal Kepala Sekolah", shortLabel: "Kepsek", desc: "Dasbor eksekutif GTK, siswa, kas BOS, supervisi PDF, akreditasi 8 SNP & arsip QR.", requiresPin: true, filterCat: "Portal & Tata Kelola", ws: "governance", sub: "exec" },
    { id: "TAS", ico: "briefcase", title: "Portal TAS / Tata Usaha", shortLabel: "TAS / TU", desc: "Direktori GTK, Buku Induk, surat resmi/disposisi, sarpras, kas BOS & kartu QR.", requiresPin: true, filterCat: "Operasional & TU", ws: "tu_ops", sub: "gtk" },
    { id: "GURU", ico: "book", title: "Portal Guru & Wali Kelas", shortLabel: "Guru", desc: "RPP+, LKPD, buku nilai, katrol, koreksi LJK, CBT, presensi QR & 7 Kebiasaan.", requiresPin: false, filterCat: "Pembelajaran & AI", ws: "rpp", sub: "editor" },
    { id: "SISWA_ORTU", ico: "users", title: "Portal Siswa & Orang Tua", shortLabel: "Siswa / Ortu", desc: "Cek nilai, kehadiran, 7 Kebiasaan & kirim izin/sakit online (NIS + Tgl Lahir).", requiresPin: false, studentLogin: true, filterCat: "Absensi Wajah & QR", ws: "governance", sub: "ortu" }
  ];

  var MENU_CATEGORIES = ["Semua", "Portal & Tata Kelola", "Absensi Wajah & QR", "Pembelajaran & AI", "Asesmen, LJK & CBT", "Kesiswaan & Wali", "Operasional & TU"];
  var portalState = S.safeParse(S.PORTAL_KEY, { activeRole: "GURU", pins: {} });
  if (!portalState.pins) portalState.pins = {};
  var activeCat = "Semua";
  var modalRole = null, pinBuf = "", isPinSetup = false;

  async function sha256Hex(txt) {
    if (window.crypto && crypto.subtle) {
      var buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(txt));
      return Array.from(new Uint8Array(buf)).map(function (b) { return b.toString(16).padStart(2, "0"); }).join("");
    }
    return txt;
  }

  function renderPortals() {
    var grid = document.getElementById("portalCardsGrid");
    var badge = document.getElementById("activePortalBadgeText");
    if (!grid) return;
    var actObj = PORTALS.find(function (p) { return p.id === portalState.activeRole; }) || PORTALS[3];
    if (badge) badge.textContent = "Portal Aktif: " + actObj.shortLabel;

    grid.innerHTML = PORTALS.map(function (p) {
      var isAct = p.id === portalState.activeRole;
      var hasPin = !!portalState.pins[p.id];
      var bTxt = p.studentLogin ? "NIS + Tgl Lahir" : (hasPin ? "PIN Aktif" : (p.requiresPin ? "Atur PIN" : "Akses Langsung"));
      var bCls = p.studentLogin || (!hasPin && !p.requiresPin) ? "portal-lock-badge open" : "portal-lock-badge";
      return '<button type="button" class="portal-card ' + (isAct ? "is-active" : "") + '" data-portal-id="' + p.id + '">' +
        '<div class="portal-card-top"><div class="portal-icon">' + I.get(p.ico, 20) + '</div><span class="' + bCls + '">' + bTxt + '</span></div>' +
        '<h3>' + S.esc(p.title) + '</h3><p>' + S.esc(p.desc) + '</p></button>';
    }).join("");

    grid.querySelectorAll("[data-portal-id]").forEach(function (btn) {
      btn.addEventListener("click", function () { openPortalModal(btn.getAttribute("data-portal-id")); });
    });
  }

  function renderMenuTabs() {
    var tabs = document.getElementById("menuCategoryTabs");
    if (!tabs) return;
    tabs.innerHTML = MENU_CATEGORIES.map(function (cat) {
      return '<button type="button" class="menu-tab-btn ' + (cat === activeCat ? "is-active" : "") + '" data-cat="' + S.esc(cat) + '">' + S.esc(cat) + '</button>';
    }).join("");
    tabs.querySelectorAll("[data-cat]").forEach(function (b) {
      b.addEventListener("click", function () { activeCat = b.getAttribute("data-cat"); renderMenuTabs(); renderAllMenus(); });
    });
  }

  function renderAllMenus() {
    var grid = document.getElementById("allMenusGrid");
    var qInp = document.getElementById("menuSearchInput");
    var cLbl = document.getElementById("menuCountLabel");
    if (!grid) return;
    var q = (qInp ? qInp.value : "").trim().toLowerCase();
    var filtered = Ops.ALL_MENUS.filter(function (m) {
      var matchC = activeCat === "Semua" || m.cat === activeCat;
      var hay = (m.name + " " + m.cat + " " + m.desc + " " + m.badge).toLowerCase();
      return matchC && (!q || hay.indexOf(q) >= 0);
    });
    if (cLbl) cLbl.textContent = "Menampilkan " + filtered.length + " dari " + Ops.ALL_MENUS.length + " menu aktif";
    if (!filtered.length) {
      grid.innerHTML = '<div class="sub-card" style="grid-column:1/-1;text-align:center;">Tidak ada menu cocok dengan kata kunci "' + S.esc(q) + '".</div>';
      return;
    }
    grid.innerHTML = filtered.map(function (m) {
      var idx = Ops.ALL_MENUS.indexOf(m);
      var btn = m.href
        ? '<a class="menu-item-btn" href="' + S.esc(m.href) + '">Buka Fitur ' + I.get("arrowRight", 13) + '</a>'
        : (m.action === "school"
          ? '<button type="button" class="menu-item-btn" data-menu-school="1">Atur Sekolah ' + I.get("arrowRight", 13) + '</button>'
          : '<button type="button" class="menu-item-btn" data-launch-menu="' + idx + '">Buka Menu ' + I.get("arrowRight", 13) + '</button>');
      return '<article class="menu-item-card">' +
        '<div class="menu-item-head"><div class="menu-item-ico">' + I.get(m.ico, 18) + '</div><span class="menu-item-badge ' + (m.isNew ? "new" : "") + '">' + S.esc(m.badge) + '</span></div>' +
        '<div class="menu-item-cat">' + S.esc(m.cat) + '</div>' +
        '<h3>' + S.esc(m.name) + '</h3><p>' + S.esc(m.desc) + '</p>' + btn + '</article>';
    }).join("");

    grid.querySelectorAll("[data-menu-school]").forEach(function (b) { b.addEventListener("click", openSchoolModal); });
    grid.querySelectorAll("[data-launch-menu]").forEach(function (b) {
      b.addEventListener("click", function () {
        var m = Ops.ALL_MENUS[Number(b.getAttribute("data-launch-menu"))];
        if (m && m.ws) openWorkspace(m.ws, m.sub || null, true);
      });
    });
  }

  document.getElementById("menuSearchInput")?.addEventListener("input", renderAllMenus);

  // Portal PIN Modal
  var portalBackdrop = document.getElementById("portalModalBackdrop");
  var portalPinArea = document.getElementById("portalPinArea");
  var portalPinDots = document.getElementById("portalPinDots");
  var portalPinErr = document.getElementById("portalPinError");
  var portalPinPad = document.getElementById("portalPinPad");
  var portalStudentForm = document.getElementById("portalStudentForm");

  function closePortalModal() { portalBackdrop?.classList.remove("is-open"); modalRole = null; pinBuf = ""; }
  function updatePinDots() {
    if (!portalPinDots) return;
    var h = "";
    for (var i = 0; i < 6; i++) h += '<span class="pin-dot ' + (i < pinBuf.length ? "filled" : "") + '"></span>';
    portalPinDots.innerHTML = h;
  }

  function activatePortalRole(p) {
    portalState.activeRole = p.id;
    try { localStorage.setItem(S.PORTAL_KEY, JSON.stringify(portalState)); } catch (e) {}
    activeCat = p.filterCat;
    renderPortals();
    renderMenuTabs();
    renderAllMenus();
    openWorkspace(p.ws, p.sub, true);
  }

  function openPortalModal(roleId) {
    var p = PORTALS.find(function (x) { return x.id === roleId; });
    if (!p || !portalBackdrop) return;
    modalRole = p; pinBuf = "";
    document.getElementById("portalModalTitle").textContent = p.title;
    if (portalPinErr) portalPinErr.textContent = "";
    if (p.studentLogin) {
      document.getElementById("portalModalDesc").textContent = "Masuk menggunakan NIS/NISN & Tanggal Lahir, atau buka langsung Portal Siswa di Workspace.";
      portalPinArea.style.display = "none";
      portalStudentForm.style.display = "flex";
    } else {
      var hasPin = !!portalState.pins[p.id];
      if (!hasPin && !p.requiresPin) { activatePortalRole(p); return; }
      isPinSetup = !hasPin;
      document.getElementById("portalModalDesc").textContent = isPinSetup
        ? "Buat PIN keamanan 6 digit untuk " + p.shortLabel + " (hash SHA-256)."
        : "Masukkan 6 digit PIN untuk masuk ke " + p.title + ".";
      portalStudentForm.style.display = "none";
      portalPinArea.style.display = "block";
      updatePinDots();
    }
    portalBackdrop.classList.add("is-open");
  }

  if (portalPinPad) {
    ["1","2","3","4","5","6","7","8","9","C","0","←"].forEach(function (k) {
      var btn = document.createElement("button");
      btn.type = "button"; btn.className = "pin-key-btn"; btn.textContent = k;
      btn.addEventListener("click", async function () {
        if (!modalRole) return;
        if (k === "C") { pinBuf = ""; if (portalPinErr) portalPinErr.textContent = ""; updatePinDots(); return; }
        if (k === "←") { pinBuf = pinBuf.slice(0, -1); updatePinDots(); return; }
        if (pinBuf.length >= 6) return;
        pinBuf += k; updatePinDots();
        if (pinBuf.length === 6) {
          var hashed = await sha256Hex("SIM:" + modalRole.id + ":" + pinBuf);
          if (isPinSetup) {
            portalState.pins[modalRole.id] = hashed;
            var target = modalRole;
            closePortalModal();
            activatePortalRole(target);
          } else if (portalState.pins[modalRole.id] === hashed) {
            var target2 = modalRole;
            closePortalModal();
            activatePortalRole(target2);
          } else {
            if (portalPinErr) portalPinErr.textContent = "PIN salah. Coba lagi.";
            pinBuf = ""; updatePinDots();
          }
        }
      });
      portalPinPad.appendChild(btn);
    });
  }

  document.getElementById("portalPinResetBtn")?.addEventListener("click", function () {
    if (!modalRole) return;
    isPinSetup = true; pinBuf = "";
    if (portalPinErr) portalPinErr.textContent = "";
    document.getElementById("portalModalDesc").textContent = "Masukkan 6 digit PIN baru untuk " + modalRole.shortLabel + ".";
    updatePinDots();
  });
  document.getElementById("portalModalClose")?.addEventListener("click", closePortalModal);
  portalStudentForm?.addEventListener("submit", function (e) {
    e.preventDefault();
    var p = PORTALS.find(function (x) { return x.id === "SISWA_ORTU"; });
    closePortalModal();
    activatePortalRole(p);
  });

  // =========================================================================
  // INTERACTIVE CALENDAR + AGENDA
  // =========================================================================
  var monthNames = ["Januari","Februari","Maret","April","Mei","Juni","Juli","Agustus","September","Oktober","November","Desember"];
  var today = new Date(), viewY = today.getFullYear(), viewM = today.getMonth(), selectedIso = S.todayIso();
  var agendas = S.safeParse(S.AGENDA_KEY, []);
  var editAgendaId = null;

  function saveAgendas() { try { localStorage.setItem(S.AGENDA_KEY, JSON.stringify(agendas)); } catch (e) {} }
  function renderCalendar() {
    var titleEl = document.getElementById("calMonthTitle"), grid = document.getElementById("calDaysGrid");
    if (!titleEl || !grid) return;
    titleEl.textContent = monthNames[viewM] + " " + viewY;
    grid.innerHTML = "";
    var firstDay = new Date(viewY, viewM, 1).getDay(), daysInM = new Date(viewY, viewM + 1, 0).getDate();
    var todayIso = S.todayIso(), eventSet = new Set(agendas.map(function (a) { return a.date; }));
    for (var i = 0; i < firstDay; i++) { var emp = document.createElement("div"); emp.className = "cal-day-btn is-empty"; grid.appendChild(emp); }
    for (var d = 1; d <= daysInM; d++) {
      (function (dayNum) {
        var iso = viewY + "-" + String(viewM + 1).padStart(2, "0") + "-" + String(dayNum).padStart(2, "0");
        var btn = document.createElement("button");
        btn.type = "button";
        btn.className = "cal-day-btn" + (iso === todayIso ? " is-today" : "") + (iso === selectedIso ? " is-selected" : "");
        btn.textContent = String(dayNum);
        if (eventSet.has(iso)) { var dot = document.createElement("span"); dot.className = "cal-event-dot"; btn.appendChild(dot); }
        btn.addEventListener("click", function () { selectedIso = iso; renderCalendar(); renderAgendas(); });
        grid.appendChild(btn);
      })(d);
    }
  }
  function renderAgendas() {
    var lbl = document.getElementById("selectedDateLabel"), list = document.getElementById("agendaList"), cnt = document.getElementById("statAgendaCount");
    if (lbl) lbl.textContent = selectedIso;
    if (cnt) cnt.textContent = String(agendas.length);
    if (!list) return;
    list.innerHTML = "";
    if (!agendas.length) {
      list.innerHTML = '<p style="font-size:0.84rem;color:var(--text-muted);">Belum ada agenda tercatat. Pilih tanggal dan tambahkan catatan.</p>';
      return;
    }
    agendas.slice().sort(function (a, b) { return a.date === selectedIso ? -1 : b.date === selectedIso ? 1 : a.date.localeCompare(b.date); }).forEach(function (item) {
      var row = document.createElement("div"); row.className = "agenda-item";
      row.innerHTML = '<div><span class="agenda-badge ' + (item.type === "pengumuman" ? "pengumuman" : "agenda") + '">' + S.esc(item.type) + '</span>' +
        '<div style="font-weight:700;font-size:0.88rem;">' + S.esc(item.title) + '</div>' +
        '<div style="font-size:0.76rem;color:var(--text-muted);">' + S.esc(item.date + (item.note ? " • " + item.note : "")) + '</div></div>' +
        '<div class="action-row"><button type="button" class="btn-outline btn-sm" data-ag-edit="1">Edit</button><button type="button" class="btn-danger btn-sm" data-ag-del="1">Hapus</button></div>';
      row.querySelector("[data-ag-edit]").addEventListener("click", function () {
        SimUI.openEditModal({
          title: "Edit Agenda / Pengumuman",
          fields: [
            { id: "date", label: "Tanggal", type: "date", value: item.date, required: true },
            { id: "type", label: "Jenis", type: "select", value: item.type, options: [["agenda", "Agenda"], ["pengumuman", "Pengumuman"]] },
            { id: "title", label: "Judul Agenda", value: item.title, required: true, full: true },
            { id: "note", label: "Keterangan Singkat", type: "textarea", value: item.note || "", full: true }
          ],
          onSave: function (v) {
            agendas = agendas.map(function (a) {
              return a.id === item.id ? { id: a.id, date: v.date || item.date, type: v.type, title: v.title, note: v.note } : a;
            });
            selectedIso = v.date || selectedIso;
            saveAgendas(); renderCalendar(); renderAgendas();
            SimUI.toast("Agenda Diperbarui", v.title);
          }
        });
      });
      row.querySelector("[data-ag-del]").addEventListener("click", function () {
        SimUI.confirm("Hapus Agenda?", "Hapus agenda \"" + item.title + "\" (" + item.date + ")?", function () {
          agendas = agendas.filter(function (a) { return a.id !== item.id; });
          if (editAgendaId === item.id) editAgendaId = null;
          saveAgendas(); renderCalendar(); renderAgendas();
          SimUI.toast("Agenda Dihapus", item.title);
        });
      });
      list.appendChild(row);
    });
  }
  document.getElementById("prevMonthBtn")?.addEventListener("click", function () { viewM--; if (viewM < 0) { viewM = 11; viewY--; } renderCalendar(); });
  document.getElementById("nextMonthBtn")?.addEventListener("click", function () { viewM++; if (viewM > 11) { viewM = 0; viewY++; } renderCalendar(); });
  document.getElementById("agendaForm")?.addEventListener("submit", function (e) {
    e.preventDefault();
    var tInp = document.getElementById("agendaTitleInput"), nInp = document.getElementById("agendaNoteInput"), ty = document.getElementById("agendaTypeSelect");
    var t = tInp.value.trim(); if (!t) return;
    if (editAgendaId) {
      agendas = agendas.map(function (a) { return a.id === editAgendaId ? { id: a.id, date: selectedIso, type: ty.value, title: t, note: nInp.value.trim() } : a; });
      editAgendaId = null;
      var subBtn = document.querySelector("#agendaForm button[type=submit]");
      if (subBtn) subBtn.textContent = "Simpan Agenda";
    } else {
      agendas.push({ id: S.uid("evt"), date: selectedIso, type: ty.value, title: t, note: nInp.value.trim() });
    }
    saveAgendas(); tInp.value = ""; nInp.value = ""; renderCalendar(); renderAgendas();
  });

  // =========================================================================
  // DRAGGABLE FLOATING WHATSAPP ADMIN (08315882350)
  // =========================================================================
  var waWidget = document.getElementById("waWidget"), waFabWrap = document.getElementById("waFabWrap"), waFabBtn = document.getElementById("waFabBtn");
  var waOX = 0, waOY = 0, dragWa = false, movedWa = false, spX = 0, spY = 0, soX = 0, soY = 0;
  function updateWaOrient() {
    if (!waFabWrap || !waWidget) return;
    var r = waFabWrap.getBoundingClientRect();
    waWidget.classList.toggle("is-left", r.left < 250);
    waWidget.classList.toggle("is-below", r.top < 270);
  }
  waFabBtn?.addEventListener("pointerdown", function (e) {
    dragWa = true; movedWa = false; spX = e.clientX; spY = e.clientY; soX = waOX; soY = waOY;
    waFabBtn.setPointerCapture(e.pointerId);
  });
  waFabBtn?.addEventListener("pointermove", function (e) {
    if (!dragWa) return;
    var dx = e.clientX - spX, dy = e.clientY - spY;
    if (!movedWa && Math.hypot(dx, dy) > 6) movedWa = true;
    if (movedWa) {
      waOX = Math.min(10, Math.max(-(window.innerWidth - 80), soX + dx));
      waOY = Math.min(10, Math.max(-(window.innerHeight - 90), soY + dy));
      waWidget.style.transform = "translate3d(" + waOX + "px," + waOY + "px,0)";
      updateWaOrient();
    }
  });
  function endWa(e) {
    dragWa = false;
    if (e && e.pointerId != null && waFabBtn.hasPointerCapture(e.pointerId)) waFabBtn.releasePointerCapture(e.pointerId);
  }
  waFabBtn?.addEventListener("pointerup", endWa);
  waFabBtn?.addEventListener("pointercancel", endWa);
  waFabBtn?.addEventListener("click", function (e) {
    if (movedWa) { movedWa = false; e.preventDefault(); return; }
    waWidget.classList.toggle("is-open"); updateWaOrient();
  });
  document.getElementById("waCloseBtn")?.addEventListener("click", function () { waWidget?.classList.remove("is-open"); });

  // =========================================================================
  // UNIVERSAL MODALS (EDIT + CONFIRM + TOAST) — ANTI-ALERT SANDBOX SAFE
  // =========================================================================
  var toastTimer = null;
  var updateToast = document.getElementById("updateToast");
  function showToast(badge, title, msg) {
    if (!updateToast) return;
    document.getElementById("updateToastBadge").textContent = badge || APP_SERIES;
    document.getElementById("updateToastTitle").textContent = title || "Info";
    document.getElementById("updateToastMsg").textContent = msg || "";
    updateToast.classList.add("is-visible");
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { updateToast.classList.remove("is-visible"); }, 5000);
  }

  var crudBackdrop = document.getElementById("crudEditModalBackdrop");
  var crudFieldsEl = document.getElementById("crudEditFields");
  var crudErrorEl = document.getElementById("crudEditError");
  var crudFormEl = document.getElementById("crudEditForm");
  var crudSaveHandler = null;

  function closeEditModal() {
    if (crudBackdrop) crudBackdrop.classList.remove("is-open");
    if (crudErrorEl) { crudErrorEl.style.display = "none"; crudErrorEl.textContent = ""; }
    crudSaveHandler = null;
  }

  document.getElementById("crudEditModalClose")?.addEventListener("click", closeEditModal);
  document.getElementById("crudEditCancelBtn")?.addEventListener("click", closeEditModal);
  crudBackdrop?.addEventListener("click", function (e) { if (e.target === crudBackdrop) closeEditModal(); });
  crudFormEl?.addEventListener("submit", function (e) {
    e.preventDefault();
    if (!crudSaveHandler) return;
    var vals = {};
    crudFieldsEl.querySelectorAll("[data-cf-id]").forEach(function (inp) {
      var fid = inp.getAttribute("data-cf-id");
      vals[fid] = inp.type === "checkbox" ? !!inp.checked : inp.value.trim();
    });
    function setErr(msg) {
      if (crudErrorEl) { crudErrorEl.textContent = msg; crudErrorEl.style.display = "block"; }
    }
    var res = crudSaveHandler(vals, setErr);
    if (res !== false) closeEditModal();
  });

  var confBackdrop = document.getElementById("confirmModalBackdrop");
  var confCallback = null;
  function closeConfirmModal() {
    if (confBackdrop) confBackdrop.classList.remove("is-open");
    confCallback = null;
  }
  document.getElementById("confirmModalClose")?.addEventListener("click", closeConfirmModal);
  document.getElementById("confirmCancelBtn")?.addEventListener("click", closeConfirmModal);
  confBackdrop?.addEventListener("click", function (e) { if (e.target === confBackdrop) closeConfirmModal(); });
  document.getElementById("confirmOkBtn")?.addEventListener("click", function () {
    var cb = confCallback;
    closeConfirmModal();
    if (typeof cb === "function") cb();
  });

  var SimUI = {
    toast: function (title, msg, badge) {
      showToast(badge || APP_SERIES, title, msg);
    },
    confirm: function (title, msg, onOk, okLabel) {
      if (!confBackdrop) {
        if (typeof confirm !== "function" || confirm(msg || title)) onOk();
        return;
      }
      document.getElementById("confirmModalTitle").textContent = title || "Konfirmasi";
      document.getElementById("confirmModalMsg").textContent = msg || "";
      var okBtn = document.getElementById("confirmOkBtn");
      if (okBtn) okBtn.textContent = okLabel || "Ya, Lanjutkan";
      confCallback = onOk;
      confBackdrop.classList.add("is-open");
    },
    openEditModal: function (opts) {
      if (!crudBackdrop || !crudFieldsEl) return;
      document.getElementById("crudEditModalTitle").textContent = (opts && opts.title) || "Edit Data";
      if (crudErrorEl) { crudErrorEl.style.display = "none"; crudErrorEl.textContent = ""; }
      var html = (opts.fields || []).map(function (f) {
        var wrapCls = "school-form-field" + (f.full ? " full" : "");
        var ctrl = "";
        if (f.type === "select") {
          ctrl = '<select class="select" data-cf-id="' + S.esc(f.id) + '">' +
            (f.options || []).map(function (opt) {
              var ov = Array.isArray(opt) ? opt[0] : opt;
              var ol = Array.isArray(opt) ? opt[1] : opt;
              return '<option value="' + S.esc(ov) + '" ' + (String(f.value) === String(ov) ? "selected" : "") + '>' + S.esc(ol) + '</option>';
            }).join("") + '</select>';
        } else if (f.type === "textarea") {
          ctrl = '<textarea class="textarea" rows="3" data-cf-id="' + S.esc(f.id) + '" ' + (f.required ? "required" : "") + ' placeholder="' + S.esc(f.placeholder || "") + '">' + S.esc(f.value || "") + '</textarea>';
        } else if (f.type === "checkbox") {
          ctrl = '<label style="display:flex;align-items:center;gap:8px;font-size:0.84rem;padding:8px 0;cursor:pointer;"><input type="checkbox" data-cf-id="' + S.esc(f.id) + '" ' + (f.value ? "checked" : "") + ' /> <span>' + S.esc(f.checkLabel || f.label) + '</span></label>';
        } else {
          ctrl = '<input class="input" type="' + S.esc(f.type || "text") + '" data-cf-id="' + S.esc(f.id) + '" value="' + S.esc(f.value != null ? f.value : "") + '"' +
            (f.required ? " required" : "") +
            (f.min != null ? ' min="' + f.min + '"' : "") +
            (f.max != null ? ' max="' + f.max + '"' : "") +
            (f.placeholder ? ' placeholder="' + S.esc(f.placeholder) + '"' : "") + ' />';
        }
        return '<div class="' + wrapCls + '">' + (f.type === "checkbox" ? "" : '<label>' + S.esc(f.label) + '</label>') + ctrl + '</div>';
      }).join("");
      crudFieldsEl.innerHTML = html;
      crudSaveHandler = opts.onSave || null;
      crudBackdrop.classList.add("is-open");
      var firstInp = crudFieldsEl.querySelector("input, select, textarea");
      if (firstInp) setTimeout(function () { try { firstInp.focus(); } catch (e) {} }, 40);
    }
  };
  global.SimUI = SimUI;

  // =========================================================================
  // PWA INSTALL, AUTO-UPDATE SW & VERSION TOAST
  // =========================================================================
  if ("serviceWorker" in navigator && (location.protocol === "https:" || location.hostname === "localhost" || location.hostname === "127.0.0.1")) {
    window.addEventListener("load", function () {
      navigator.serviceWorker.register("sw.js").then(function (reg) {
        if (reg && reg.waiting) reg.waiting.postMessage({ type: "SKIP_WAITING" });
        reg.addEventListener("updatefound", function () {
          var nw = reg.installing;
          if (!nw) return;
          nw.addEventListener("statechange", function () {
            if (nw.state === "installed" && navigator.serviceWorker.controller) {
              nw.postMessage({ type: "SKIP_WAITING" });
            }
          });
        });
      }).catch(function () {});
    });
    navigator.serviceWorker.addEventListener("message", function (ev) {
      if (ev.data && ev.data.type === "SW_UPDATED") {
        showToast("v" + ev.data.version, "Pembaruan Siap", "Versi terbaru " + ev.data.version + " aktif.");
      }
    });
  }
  var deferredPrompt = null;
  window.addEventListener("beforeinstallprompt", function (e) { e.preventDefault(); deferredPrompt = e; });
  var installBackdrop = document.getElementById("installModalBackdrop");
  function openInstall() {
    var steps = document.getElementById("installModalSteps");
    if (steps) {
      steps.innerHTML = [
        "Android HP/Tablet: Ketuk menu (⋮) di Chrome/Edge → Instal aplikasi / Tambahkan ke Layar utama.",
        "Windows / Mac (Chrome & Edge): Klik ikon Instal (+) di kanan bilah alamat browser.",
        "iPhone / iPad (Safari): Ketuk Bagikan (Share) → Tambah ke Layar Utama (Add to Home Screen)."
      ].map(function (t) { return "<li>" + S.esc(t) + "</li>"; }).join("");
    }
    installBackdrop?.classList.add("is-open");
  }
  [document.getElementById("installHeroBtn"), document.getElementById("installSectionBtn"), document.getElementById("overflowInstallBtn")].filter(Boolean).forEach(function (b) {
    b.addEventListener("click", async function () {
      if (deferredPrompt) { deferredPrompt.prompt(); try { await deferredPrompt.userChoice; } catch (e) {} deferredPrompt = null; }
      else openInstall();
    });
  });
  document.getElementById("installModalClose")?.addEventListener("click", function () { installBackdrop?.classList.remove("is-open"); });
  document.getElementById("installModalDone")?.addEventListener("click", function () { installBackdrop?.classList.remove("is-open"); });

  document.getElementById("updateToastCloseBtn")?.addEventListener("click", function () { updateToast?.classList.remove("is-visible"); });
  document.getElementById("footerVersionLabel").textContent = APP_SERIES;
  document.getElementById("checkUpdateFooterBtn")?.addEventListener("click", function () {
    fetch("version.json?t=" + Date.now(), { cache: "no-store" })
      .then(function (r) { return r.json(); })
      .then(function (d) { showToast("v" + (d.version || APP_VERSION), "Status Versi Aplikasi", d.notes || "Anda menjalankan " + APP_SERIES); })
      .catch(function () { showToast(APP_SERIES, "Versi Aktif", "Aplikasi berjalan offline/lokal di " + APP_SERIES); });
  });

  // =========================================================================
  // HEADER WORKSPACE SAMPLE BUTTON & REACTIVE SUBSCRIPTION
  // =========================================================================
  document.getElementById("btnLoadDemoData")?.addEventListener("click", function () {
    S.loadDemoSample();
    showToast("Data Contoh", "Data Sekolah Contoh Dimuat", "Siswa, GTK, RPP+, Nilai KKTP, Presensi, Soal CBT & Kas BOS siap diuji.");
  });

  S.subscribe(function () {
    refreshSchoolIdentity();
    renderWorkspace();
  });

  refreshSchoolIdentity();
  renderPortals();
  renderMenuTabs();
  renderAllMenus();
  renderCalendar();
  renderAgendas();
  renderWorkspace();
})(window);
