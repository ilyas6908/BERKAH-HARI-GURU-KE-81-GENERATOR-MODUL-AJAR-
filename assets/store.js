(function (global) {
  "use strict";

  var STORE_KEY = "simsekolah_unified_v2";
  var SCHOOL_KEY = "ajarmerdeka_school_identity_v1";
  var SCHOOL_LOGO_KEY = "ajarmerdeka_school_logo_v1";
  var PHOTO_KEY = "ajarmerdeka_teacher_photo_v1";
  var AGENDA_KEY = "ajarmerdeka_agenda_v1";
  var PORTAL_KEY = "simsekolah_web_portal_v2";
  var CBT_LAUNCH_KEY = "simsekolah_cbt_launch_pkg";
  var CBT_RESULTS_KEY = "simsekolah_cbt_results_v1";

  var CP_BANK = [
    { id: "cp-paud", fase: "Fondasi (PAUD)", mapel: "Nilai Agama, Jati Diri & Literasi-STEAM", cp: "Anak mengenal nilai agama, budi pekerti, jati diri, kesehatan fisik, serta dasar literasi, matematika, sains, teknologi, rekayasa, dan seni melalui bermain bermakna." },
    { id: "cp-a-bind", fase: "Fase A (SD 1-2)", mapel: "Bahasa Indonesia", cp: "Peserta didik mampu bersikap menjadi pendengar yang penuh perhatian, memahami pesan lisan, membaca teks sederhana, serta menulis kalimat pendek dengan ejaan yang tepat." },
    { id: "cp-b-mat", fase: "Fase B (SD 3-4)", mapel: "Matematika", cp: "Peserta didik menunjukkan pemahaman dan intuisi bilangan cacah sampai 10.000, operasi hitung, pecahan senilai, serta pengukuran panjang dan luas." },
    { id: "cp-c-ipas", fase: "Fase C (SD 5-6)", mapel: "IPAS", cp: "Peserta didik melakukan simulasi pemanfaatan energi, mengenal tata surya, sistem organ manusia, keragaman budaya, dan kegiatan ekonomi masyarakat sekitar." },
    { id: "cp-d-ipa", fase: "Fase D (SMP 7-9)", mapel: "IPA", cp: "Peserta didik mampu melakukan pengukuran, memahami sifat zat dan perubahannya, sistem organisasi kehidupan, interaksi ekosistem, gerak dan gaya, serta energi ramah lingkungan." },
    { id: "cp-d-bind", fase: "Fase D (SMP 7-9)", mapel: "Bahasa Indonesia", cp: "Peserta didik memahami informasi dari teks deskripsi, narasi, prosedur, dan eksplanasi, serta mempresentasikan gagasan secara kritis, santun, dan logis." },
    { id: "cp-d-mat", fase: "Fase D (SMP 7-9)", mapel: "Matematika", cp: "Peserta didik membaca, menulis, dan membandingkan bilangan rasional, menerapkan aljabar linier, teorema Pythagoras, serta menyajikan data statistika." },
    { id: "cp-d-kka", fase: "Fase D (SMP 7-9)", mapel: "Koding & Kecerdasan Artifisial (KKA)", cp: "Peserta didik menerapkan berpikir komputasional (dekomposisi, pola, abstraksi, algoritma), menyusun program blok/teks sederhana, serta memahami etika, bias, dan keamanan penggunaan Kecerdasan Artifisial sesuai Kepmendikdasmen No. 127/P/2025." },
    { id: "cp-e-inf", fase: "Fase E (SMA/SMK 10)", mapel: "Informatika & KKA", cp: "Peserta didik mampu merancang algoritma terstruktur, mengelola data, memahami jaringan komputer, serta mengaudit keandalan dan etika model Kecerdasan Artifisial." },
    { id: "cp-f-ppkn", fase: "Fase F (SMA/SMK 11-12)", mapel: "Pendidikan Pancasila", cp: "Peserta didik menganalisis dinamika Pancasila dalam kehidupan berbangsa, konstitusi UUD 1945, hak dan kewajiban warga negara, serta praktik demokrasi berkeadaban." }
  ];

  var ACCENT_OPTIONS = [
    { id: "teal", label: "Merdeka Teal" },
    { id: "blue", label: "Biru Nusantara" },
    { id: "green", label: "Hijau Madrasah" },
    { id: "indigo", label: "Indigo Akademik" },
    { id: "gold", label: "Emas Pramuka" },
    { id: "maroon", label: "Maroon Elegan" }
  ];

  function todayIso() {
    var d = new Date();
    return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
  }

  function esc(val) {
    return String(val == null ? "" : val).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
    });
  }

  function uid(prefix) {
    return (prefix || "id") + "_" + Date.now().toString(36) + "_" + Math.random().toString(36).slice(2, 6);
  }

  function defaultWakaBell() {
    return {
      startHm: "07:00",
      jpMinutes: 40,
      totalPeriods: 8,
      break1After: 4,
      break1Min: 15,
      break2After: 6,
      break2Min: 15,
      includeCeremony: true,
      fridayStartHm: "07:00",
      fridayJpMin: 35,
      fridayTotalPeriods: 5,
      fridayBreakAfter: 2,
      fridayBreakMin: 15,
      saturdayStartHm: "07:00",
      saturdayJpMin: 35,
      saturdayTotalPeriods: 6,
      saturdayBreakAfter: 3,
      saturdayBreakMin: 15,
      ramadanEnabled: false,
      ramadanStartHm: "07:30",
      ramadanJpMin: 30,
      ramadanBreakMin: 15,
      fiveDayWeek: false,
      classesList: ["VII-A", "VII-B", "VIII-A"],
      mode: "Normal"
    };
  }

  function defaultState() {
    return {
      version: "2.12.0",
      build: 28,
      accentTheme: "teal",
      kktpThreshold: 75,
      weights: { formatif: 25, tugas: 15, praktik: 15, sts: 20, sas: 20, proyek: 5 },
      school: {
        schoolName: "",
        npsn: "",
        address: "",
        teacherName: "",
        teacherNip: "",
        principalName: "",
        principalNip: "",
        academicYear: "2026/2027",
        semester: "Ganjil",
        schoolStartHm: "07:00"
      },
      students: [],
      staff: [],
      documents: [],
      attendance: [],
      leaveRequests: [],
      habits: [],
      formativeSessions: [],
      grades: [],
      ljkSessions: [],
      questions: [],
      bkPoints: [],
      anecdotes: [],
      journals: [],
      dispositions: [],
      outgoingMailSeq: 1,
      financeEntries: [],
      sarpras: [],
      wakaBell: defaultWakaBell(),
      wakaSchedule: [],
      wakaLoads: [],
      wakaUnavailabilities: [],
      substitutes: [],
      wakaConfig: { minJtm: 24, maxJtm: 40, skNumber: "" },
      announcements: [],
      archives: [],
      auditLogs: [],
      effectiveWeeks: { totalWeeks: 20, holidayWeeks: 3, jpPerWeek: 4 }
    };
  }

  function safeParse(key, fallback) {
    try {
      var raw = localStorage.getItem(key);
      if (!raw) return fallback;
      var parsed = JSON.parse(raw);
      return parsed != null ? parsed : fallback;
    } catch (e) {
      return fallback;
    }
  }

  var state = loadState();
  var listeners = [];

  function loadState() {
    var base = defaultState();
    var saved = safeParse(STORE_KEY, null);
    if (saved && typeof saved === "object") {
      Object.keys(base).forEach(function (k) {
        if (saved[k] !== undefined) {
          if (k === "wakaBell" && saved[k] && typeof saved[k] === "object") {
            base.wakaBell = Object.assign(defaultWakaBell(), saved[k]);
          } else if (k === "wakaConfig" && saved[k] && typeof saved[k] === "object") {
            base.wakaConfig = Object.assign({ minJtm: 24, maxJtm: 40, skNumber: "" }, saved[k]);
          } else {
            base[k] = saved[k];
          }
        }
      });
    }
    base.version = "2.12.0";
    base.build = 28;
    if (base.wakaBell && base.wakaBell.mode === "Mode Ramadan") base.wakaBell.ramadanEnabled = true;
    ["students", "staff", "documents", "attendance", "leaveRequests", "habits", "formativeSessions", "grades", "ljkSessions", "questions", "bkPoints", "anecdotes", "journals", "dispositions", "financeEntries", "sarpras", "wakaSchedule", "wakaLoads", "wakaUnavailabilities", "substitutes", "announcements"].forEach(function (colKey) {
      if (!Array.isArray(base[colKey])) base[colKey] = [];
      var seenIds = {};
      base[colKey].forEach(function (item, idx) {
        if (!item || typeof item !== "object") return;
        if (!item.id || seenIds[item.id]) item.id = uid(colKey.slice(0, 3) + "_" + idx);
        seenIds[item.id] = true;
      });
    });
    var legacySchool = safeParse(SCHOOL_KEY, null);
    if (legacySchool && typeof legacySchool === "object") {
      base.school.schoolName = legacySchool.schoolName || base.school.schoolName;
      base.school.npsn = legacySchool.npsn || base.school.npsn;
      base.school.address = legacySchool.address || base.school.address;
      base.school.teacherName = legacySchool.teacherName || base.school.teacherName;
      base.school.teacherNip = legacySchool.teacherNip || base.school.teacherNip;
      base.school.principalName = legacySchool.principalName || base.school.principalName;
      base.school.principalNip = legacySchool.principalNip || base.school.principalNip;
    }
    return base;
  }

  function persist() {
    try { localStorage.setItem(STORE_KEY, JSON.stringify(state)); } catch (e) {}
    try {
      localStorage.setItem(SCHOOL_KEY, JSON.stringify({
        schoolName: state.school.schoolName,
        npsn: state.school.npsn,
        address: state.school.address,
        teacherName: state.school.teacherName,
        teacherNip: state.school.teacherNip,
        principalName: state.school.principalName,
        principalNip: state.school.principalNip
      }));
    } catch (e) {}
  }

  function emit() {
    persist();
    listeners.forEach(function (fn) {
      try { fn(state); } catch (e) {}
    });
  }

  function subscribe(fn) {
    listeners.push(fn);
    return function () {
      listeners = listeners.filter(function (x) { return x !== fn; });
    };
  }

  function getState() { return state; }

  function addAudit(actorRole, action, detail) {
    state.auditLogs.unshift({
      id: uid("aud"),
      at: new Date().toISOString(),
      role: actorRole || "USER",
      action: action,
      detail: detail
    });
    if (state.auditLogs.length > 120) state.auditLogs.length = 120;
  }

  function mutate(mutator, auditAction, auditDetail, actorRole) {
    mutator(state);
    if (auditAction) addAudit(actorRole || getActiveRole(), auditAction, auditDetail || "");
    emit();
  }

  function getActiveRole() {
    var p = safeParse(PORTAL_KEY, { activeRole: "GURU" });
    return p.activeRole || "GURU";
  }

  function computeWeightedFinal(entry) {
    var w = state.weights || { formatif: 25, tugas: 15, praktik: 15, sts: 20, sas: 20, proyek: 5 };
    var sumW = Number(w.formatif) + Number(w.tugas) + Number(w.praktik) + Number(w.sts) + Number(w.sas) + Number(w.proyek);
    if (!sumW) sumW = 100;
    var raw = (
      (Number(entry.formatif || 0) * Number(w.formatif || 0)) +
      (Number(entry.tugas || 0) * Number(w.tugas || 0)) +
      (Number(entry.praktik || 0) * Number(w.praktik || 0)) +
      (Number(entry.sts || 0) * Number(w.sts || 0)) +
      (Number(entry.sas || 0) * Number(w.sas || 0)) +
      (Number(entry.proyek || 0) * Number(w.proyek || 0))
    ) / sumW;
    if (entry.curved != null && entry.curved !== "") return Number(entry.curved);
    return Math.round(raw * 10) / 10;
  }

  function computeRawFinal(entry) {
    var w = state.weights || { formatif: 25, tugas: 15, praktik: 15, sts: 20, sas: 20, proyek: 5 };
    var sumW = Number(w.formatif) + Number(w.tugas) + Number(w.praktik) + Number(w.sts) + Number(w.sas) + Number(w.proyek) || 100;
    var raw = (
      (Number(entry.formatif || 0) * Number(w.formatif || 0)) +
      (Number(entry.tugas || 0) * Number(w.tugas || 0)) +
      (Number(entry.praktik || 0) * Number(w.praktik || 0)) +
      (Number(entry.sts || 0) * Number(w.sts || 0)) +
      (Number(entry.sas || 0) * Number(w.sas || 0)) +
      (Number(entry.proyek || 0) * Number(w.proyek || 0))
    ) / sumW;
    return Math.round(raw * 10) / 10;
  }

  function syncStudentsToModules() {
    var existingGrades = {};
    state.grades.forEach(function (g) { existingGrades[String(g.studentId || g.name).toLowerCase()] = g; });
    state.students.forEach(function (s) {
      var key = String(s.id).toLowerCase();
      if (!existingGrades[key]) {
        state.grades.push({
          id: uid("grd"),
          studentId: s.id,
          name: s.name,
          nis: s.nis,
          className: s.className,
          subject: state.school.defaultSubject || "Mata Pelajaran",
          formatif: 0, tugas: 0, praktik: 0, sts: 0, sas: 0, proyek: 0, curved: null
        });
      } else {
        existingGrades[key].name = s.name;
        existingGrades[key].nis = s.nis;
        existingGrades[key].className = s.className;
      }
    });
  }

  function updateStudentCascade(studentId, nextStu) {
    state.grades.forEach(function (g) {
      if (g.studentId === studentId) {
        g.name = nextStu.name;
        g.nis = nextStu.nis;
        g.className = nextStu.className;
      }
    });
    state.attendance.forEach(function (a) {
      if (a.studentId === studentId) {
        a.name = nextStu.name;
        a.nis = nextStu.nis;
        a.className = nextStu.className;
      }
    });
    state.habits.forEach(function (h) {
      if (h.studentId === studentId) {
        h.name = nextStu.name;
        h.className = nextStu.className;
      }
    });
    state.bkPoints.forEach(function (p) {
      if (p.studentId === studentId) {
        p.studentName = nextStu.name;
        p.className = nextStu.className;
      }
    });
    state.ljkSessions.forEach(function (l) {
      if (l.studentId === studentId) {
        l.studentName = nextStu.name;
        l.className = nextStu.className;
      }
    });
    syncStudentsToModules();
  }

  function updateStaffCascade(oldName, nextStaff) {
    if (oldName && nextStaff && nextStaff.name && oldName !== nextStaff.name) {
      var low = oldName.trim().toLowerCase();
      state.wakaSchedule.forEach(function (w) { if (w.teacher && w.teacher.trim().toLowerCase() === low) w.teacher = nextStaff.name; });
      state.wakaLoads.forEach(function (l) { if (l.teacher && l.teacher.trim().toLowerCase() === low) l.teacher = nextStaff.name; });
      state.wakaUnavailabilities.forEach(function (u) { if (u.teacher && u.teacher.trim().toLowerCase() === low) u.teacher = nextStaff.name; });
    }
  }

  function parseDelimitedText(text) {
    var lines = String(text || "").split(/\r?\n/).filter(function (l) { return l.trim().length > 0; });
    if (!lines.length) return [];
    var first = lines[0];
    var sep = first.indexOf("\t") >= 0 ? "\t" : (first.indexOf(";") >= 0 ? ";" : ",");
    return lines.map(function (ln) {
      var out = [], cur = "", inQ = false;
      for (var i = 0; i < ln.length; i++) {
        var ch = ln[i];
        if (ch === '"') {
          if (inQ && ln[i + 1] === '"') { cur += '"'; i++; }
          else inQ = !inQ;
        } else if (ch === sep && !inQ) {
          out.push(cur.trim()); cur = "";
        } else {
          cur += ch;
        }
      }
      out.push(cur.trim());
      return out;
    });
  }

  function looksLikeClassCode(v) {
    var s = String(v || "").trim();
    if (!s || s.length > 16 || /^\d+$/.test(s)) return false;
    if (/^KELAS\s+[0-9IVX]+/i.test(s)) return true;
    if (/^(?:XII|XI|IX|VIII|VII|VI|IV|III|II)(?:[-\s.]+[A-Z0-9]+(?:\s+[A-Z0-9]+)?|[A-Z0-9])$/i.test(s)) return true;
    if (/^(?:X|V|I)(?:[-\s.]+[A-Z0-9]+(?:\s+[A-Z0-9]+)?|\d+[A-Z]?)$/i.test(s)) return true;
    return /^(?:1[0-2]|[1-9])(?:[-\s.]+[A-Z0-9]+(?:\s+[A-Z0-9]+)?|[A-Z][A-Z0-9-]{0,5})$/i.test(s);
  }

  function parseStudentRows(rows) {
    if (!Array.isArray(rows) || !rows.length) return { students: [], skipped: 0 };
    var first = rows[0].map(function (c) { return String(c || "").trim().toLowerCase(); });
    var hasHeader = first.some(function (h) { return /nama|name|nis|nisn|kelas|rombel|kelamin|\bjk\b|no\b/.test(h); });
    var idxMap = { nis: -1, nisn: -1, name: -1, gender: -1, className: -1, birthDate: -1, parentPhone: -1, status: -1 };
    if (hasHeader) {
      first.forEach(function (h, i) {
        if (idxMap.nisn < 0 && /nisn/.test(h)) idxMap.nisn = i;
        else if (idxMap.nis < 0 && /(\bnis\b|induk|nomor_induk)/.test(h)) idxMap.nis = i;
        else if (idxMap.name < 0 && /(nama|name|peserta)/.test(h)) idxMap.name = i;
        else if (idxMap.gender < 0 && /(kelamin|gender|\bl\/p\b|\blp\b|\bjk\b|^sex$)/.test(h)) idxMap.gender = i;
        else if (idxMap.className < 0 && /(kelas|rombel|class)/.test(h)) idxMap.className = i;
        else if (idxMap.birthDate < 0 && /(lahir|dob|ttl|birth)/.test(h)) idxMap.birthDate = i;
        else if (idxMap.parentPhone < 0 && /(wa|hp|telp|phone|ortu|wali)/.test(h)) idxMap.parentPhone = i;
        else if (idxMap.status < 0 && /status|ket/.test(h)) idxMap.status = i;
      });
    }
    var students = [], skipped = 0;
    for (var r = hasHeader ? 1 : 0; r < rows.length; r++) {
      var raw = (rows[r] || []).map(function (c) { return String(c == null ? "" : c).replace(/^"|"$/g, "").trim(); });
      if (!raw.length || raw.every(function (c) { return !c; })) continue;
      var nis = "", nisn = "", name = "", gender = "L", className = "VII-A", birthDate = "", parentPhone = "", status = "Aktif";
      if (hasHeader && idxMap.name >= 0) {
        nis = idxMap.nis >= 0 ? (raw[idxMap.nis] || "") : "";
        nisn = idxMap.nisn >= 0 ? (raw[idxMap.nisn] || "") : "";
        name = raw[idxMap.name] || "";
        var gRaw = idxMap.gender >= 0 ? (raw[idxMap.gender] || "L").toUpperCase() : "L";
        gender = gRaw.indexOf("P") === 0 || gRaw.indexOf("W") === 0 ? "P" : "L";
        className = idxMap.className >= 0 ? (raw[idxMap.className] || "VII-A") : "VII-A";
        birthDate = idxMap.birthDate >= 0 ? (raw[idxMap.birthDate] || "") : "";
        parentPhone = idxMap.parentPhone >= 0 ? (raw[idxMap.parentPhone] || "") : "";
        status = idxMap.status >= 0 ? (raw[idxMap.status] || "Aktif") : "Aktif";
      } else {
        // Smart headerless detection (prevents NIS / Nama / Kelas shifting!)
        var cols = raw.slice();
        if (cols.length > 3 && /^\d{1,3}$/.test(cols[0]) && /^\d{4,}$/.test(cols[1])) cols.shift();
        cols.forEach(function (val) {
          if (!val) return;
          if (/^(aktif|ppdb|pindah|lulus)/i.test(val)) { status = val; return; }
          if (/^(l|p|laki.*|perempuan)$/i.test(val)) { gender = val.toUpperCase().indexOf("P") === 0 ? "P" : "L"; return; }
          if (/^(\+?62|0)8\d{6,}$/.test(val.replace(/[\s-]/g, ""))) { parentPhone = val; return; }
          if (/^\d{2,4}[-/]\d{1,2}[-/]\d{2,4}$/.test(val)) { birthDate = val; return; }
          if (looksLikeClassCode(val) && className === "VII-A") { className = val; return; }
          if (/^\d{10,}$/.test(val)) { if (!nisn) nisn = val; else if (!nis) nis = val; return; }
          if (/^\d{3,9}$/.test(val)) { if (!nis) nis = val; else if (!nisn) nisn = val; return; }
          if (/[a-zA-Z]{2,}/.test(val) && !name) { name = val; return; }
        });
        if (!name) name = cols.find(function (c) { return /[a-zA-Z]{2,}/.test(c); }) || cols[0] || "";
        if (!nis) nis = String(Date.now() + r).slice(-6);
      }
      if (!name || !/[a-zA-Z]/.test(name)) { skipped++; continue; }
      students.push({
        id: uid("stu_" + r),
        nis: nis || String(Date.now() + r).slice(-6),
        nisn: /[a-zA-Z]{3,}/.test(nisn) ? "" : nisn,
        name: name,
        gender: gender === "P" ? "P" : "L",
        className: className || "VII-A",
        birthDate: birthDate,
        parentPhone: parentPhone,
        status: status || "Aktif"
      });
    }
    return { students: students, skipped: skipped };
  }

  function parseStudentsCsv(text) {
    return parseStudentRows(parseDelimitedText(text));
  }

  function sampleStudentCsvTemplate() {
    return "NIS;NISN;Nama;LP;Kelas;TglLahir;WAOrtu;Status\n" +
      "10007;0091200007;ANANDA LOVEY ANGGREINI;P;IX-D;15-08-2011;081234500007;Aktif\n" +
      "10008;0091200008;BAGAS PRATAMA;L;VII-A;21-03-2013;081234500008;Aktif\n";
  }

  function isMalformedStudent(stu) {
    if (!stu) return false;
    var nisnHasWords = stu.nisn && /[a-zA-Z]{3,}/.test(stu.nisn);
    var nameIsClass = looksLikeClassCode(stu.name);
    var badGender = stu.gender && stu.gender !== "L" && stu.gender !== "P";
    return Boolean(nisnHasWords || nameIsClass || badGender);
  }

  function countMalformedStudents() {
    return (state.students || []).filter(isMalformedStudent).length;
  }

  function fixMalformedStudentsCascade() {
    var fixed = 0;
    state.students.forEach(function (stu) {
      if (!isMalformedStudent(stu)) return;
      var changed = false;
      if (stu.nisn && /[a-zA-Z]{3,}/.test(stu.nisn) && looksLikeClassCode(stu.name)) {
        var realName = stu.nisn.trim();
        var realCls = stu.name.trim();
        stu.name = realName;
        stu.className = realCls;
        stu.nisn = "";
        changed = true;
      } else if (stu.nisn && /[a-zA-Z]{3,}/.test(stu.nisn) && (!stu.name || stu.name === stu.nis)) {
        stu.name = stu.nisn.trim();
        stu.nisn = "";
        changed = true;
      }
      if (stu.gender && stu.gender !== "L" && stu.gender !== "P") {
        var g = String(stu.gender).trim().toUpperCase();
        stu.gender = g.indexOf("P") === 0 ? "P" : "L";
        changed = true;
      }
      if (changed) {
        updateStudentCascade(stu.id, stu);
        fixed++;
      }
    });
    return fixed;
  }

  function parseStaffRows(rows) {
    if (!Array.isArray(rows) || !rows.length) return { staff: [], skipped: 0 };
    var first = rows[0].map(function (c) { return String(c || "").trim().toLowerCase(); });
    var hasHeader = first.some(function (h) { return /nama|name|nip|nuptk|peran|jabatan|role|mapel|wali/.test(h); });
    var m = { name: 0, nip: 1, role: 2, subject: 3, classWali: 4, phone: 5 };
    if (hasHeader) {
      var found = { name: -1, nip: -1, role: -1, subject: -1, classWali: -1, phone: -1 };
      first.forEach(function (h, i) {
        if (found.name < 0 && /(nama|name)/.test(h)) found.name = i;
        else if (found.nip < 0 && /(nip|nuptk|nik)/.test(h)) found.nip = i;
        else if (found.role < 0 && /(peran|jabatan|role|tugas)/.test(h)) found.role = i;
        else if (found.subject < 0 && /(mapel|unit|bidang)/.test(h)) found.subject = i;
        else if (found.classWali < 0 && /(wali|kelas)/.test(h)) found.classWali = i;
        else if (found.phone < 0 && /(wa|hp|telp|phone)/.test(h)) found.phone = i;
      });
      if (found.name >= 0) m = found;
    }
    var list = [], skipped = 0;
    for (var r = hasHeader ? 1 : 0; r < rows.length; r++) {
      var row = rows[r] || [];
      var g = function (idx) { return idx >= 0 && row[idx] != null ? String(row[idx]).replace(/^"|"$/g, "").trim() : ""; };
      var nm = g(m.name);
      if (!nm || !/[a-zA-Z]/.test(nm)) { skipped++; continue; }
      list.push({
        id: uid("gtk_" + r),
        name: nm,
        nip: g(m.nip),
        role: g(m.role) || "Guru Mapel",
        subject: g(m.subject),
        classWali: g(m.classWali) || "-",
        phone: g(m.phone)
      });
    }
    return { staff: list, skipped: skipped };
  }

  function parseStaffCsv(text) {
    return parseStaffRows(parseDelimitedText(text));
  }

  function sampleStaffCsvTemplate() {
    return "Nama;NIP;Peran;Mapel;WaliKelas;WA\n" +
      "Ilyas, S.Pd.;196908052007011026;Guru Mapel;IPA;VII-A;08315882350\n" +
      "Hendra Wijaya, S.E.;198807192015021002;TAS / Tendik;Tata Usaha;-;081300000004\n";
  }

  // =========================================================================
  // WAKA AKADEMIK ENGINE: BELL PRESETS (SEN-KAM / JUMAT / SABTU / RAMADAN),
  // 3-WAY CONFLICT DETECTION, AUTO-SOLVER, JTM VALIDATION, ASC IMPORTER, XLSX
  // =========================================================================
  function parseHmMin(hm) {
    var parts = String(hm || "07:00").trim().replace(".", ":").split(":");
    var h = Math.min(23, Math.max(0, Number(String(parts[0] || "7").replace(/\D/g, "")) || 7));
    var m = Math.min(59, Math.max(0, Number(String(parts[1] || "0").replace(/\D/g, "")) || 0));
    return h * 60 + m;
  }

  function formatMinHm(total) {
    var wrapped = ((total % 1440) + 1440) % 1440;
    return String(Math.floor(wrapped / 60)).padStart(2, "0") + ":" + String(wrapped % 60).padStart(2, "0");
  }

  function activeWakaDays(wb) {
    var b = wb || state.wakaBell || defaultWakaBell();
    return b.fiveDayWeek ? ["Senin", "Selasa", "Rabu", "Kamis", "Jumat"] : ["Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"];
  }

  function buildBellSlotList(opts) {
    var safeLesson = Math.min(60, Math.max(20, Number(opts.lessonMin) || 40));
    var safeTotal = Math.min(12, Math.max(3, Number(opts.totalPeriods) || 8));
    var cursor = parseHmMin(opts.startHm || "07:00");
    var slots = [];
    if (opts.includeCeremony) {
      var cEnd = cursor + 30;
      slots.push({ period: 0, label: opts.ceremonyLabel || "Upacara / Pembiasaan", startHm: formatMinHm(cursor), endHm: formatMinHm(cEnd), timeRange: formatMinHm(cursor) + "–" + formatMinHm(cEnd), type: "UPACARA" });
      cursor = cEnd;
    }
    for (var p = 1; p <= safeTotal; p++) {
      var end = cursor + safeLesson;
      slots.push({ period: p, label: "Jam ke-" + p, startHm: formatMinHm(cursor), endHm: formatMinHm(end), timeRange: formatMinHm(cursor) + "–" + formatMinHm(end), type: "PELAJARAN" });
      cursor = end;
      var b1a = Number(opts.break1After) || 0, b1m = Number(opts.break1Min) || 0;
      var b2a = Number(opts.break2After) || 0, b2m = Number(opts.break2Min) || 0;
      if (b1m > 0 && p === b1a && p < safeTotal) {
        var b1e = cursor + Math.min(45, Math.max(5, b1m));
        slots.push({ period: 0, label: "Istirahat 1", startHm: formatMinHm(cursor), endHm: formatMinHm(b1e), timeRange: formatMinHm(cursor) + "–" + formatMinHm(b1e), type: "ISTIRAHAT" });
        cursor = b1e;
      }
      if (b2m > 0 && p === b2a && b2a !== b1a && p < safeTotal) {
        var b2e = cursor + Math.min(45, Math.max(5, b2m));
        slots.push({ period: 0, label: "Istirahat 2", startHm: formatMinHm(cursor), endHm: formatMinHm(b2e), timeRange: formatMinHm(cursor) + "–" + formatMinHm(b2e), type: "ISTIRAHAT" });
        cursor = b2e;
      }
    }
    return slots;
  }

  function bellSlotsForPreset(wb, preset) {
    var b = Object.assign(defaultWakaBell(), wb || state.wakaBell || {});
    if (preset === "jumat") {
      var fLesson = b.ramadanEnabled ? Math.min(Number(b.ramadanJpMin) || 30, Number(b.fridayJpMin) || 35) : (Number(b.fridayJpMin) || 35);
      var fBrk = b.ramadanEnabled ? (Number(b.ramadanBreakMin) || 15) : (Number(b.fridayBreakMin) || 15);
      return buildBellSlotList({ startHm: b.fridayStartHm, lessonMin: fLesson, totalPeriods: b.fridayTotalPeriods, break1After: b.fridayBreakAfter, break1Min: fBrk, includeCeremony: false });
    }
    if (preset === "sabtu") {
      var sLesson = b.ramadanEnabled ? Math.min(Number(b.ramadanJpMin) || 30, Number(b.saturdayJpMin) || 35) : (Number(b.saturdayJpMin) || 35);
      var sBrk = b.ramadanEnabled ? (Number(b.ramadanBreakMin) || 15) : (Number(b.saturdayBreakMin) || 15);
      return buildBellSlotList({ startHm: b.saturdayStartHm, lessonMin: sLesson, totalPeriods: b.saturdayTotalPeriods, break1After: b.saturdayBreakAfter, break1Min: sBrk, includeCeremony: false });
    }
    if (preset === "ramadan") {
      return buildBellSlotList({ startHm: b.ramadanStartHm, lessonMin: b.ramadanJpMin, totalPeriods: b.totalPeriods, break1After: b.break1After, break1Min: b.ramadanBreakMin, includeCeremony: false });
    }
    return buildBellSlotList({ startHm: b.startHm, lessonMin: b.jpMinutes, totalPeriods: b.totalPeriods, break1After: b.break1After, break1Min: b.break1Min, break2After: b.break2After, break2Min: b.break2Min, includeCeremony: b.includeCeremony });
  }

  function bellSlotsForDay(wb, day) {
    var b = Object.assign(defaultWakaBell(), wb || state.wakaBell || {});
    if (day === "Jumat") return bellSlotsForPreset(b, "jumat");
    if (day === "Sabtu") return bellSlotsForPreset(b, "sabtu");
    if (b.ramadanEnabled) return bellSlotsForPreset(b, "ramadan");
    return bellSlotsForPreset(b, "normal");
  }

  function maxPeriodsForDay(wb, day) {
    var b = Object.assign(defaultWakaBell(), wb || state.wakaBell || {});
    if (day === "Jumat") return Math.min(12, Math.max(3, Number(b.fridayTotalPeriods) || 5));
    if (day === "Sabtu") return Math.min(12, Math.max(3, Number(b.saturdayTotalPeriods) || 6));
    return Math.min(12, Math.max(4, Number(b.totalPeriods) || 8));
  }

  function timeRangeForWakaEntry(entry, wb) {
    var slots = bellSlotsForDay(wb, entry.day);
    var pStart = Number(entry.period) || 1;
    var pEnd = pStart + Math.max(1, Number(entry.jp) || 1) - 1;
    var s1 = slots.find(function (x) { return x.type === "PELAJARAN" && x.period === pStart; });
    var s2 = slots.find(function (x) { return x.type === "PELAJARAN" && x.period === pEnd; });
    if (s1 && s2) return s1.startHm + "–" + s2.endHm;
    if (s1) return s1.timeRange;
    return "JP " + pStart + (pEnd > pStart ? "–" + pEnd : "");
  }

  function expandedWakaPeriods(entry) {
    var start = Number(entry.period) || 1;
    var count = Math.min(6, Math.max(1, Number(entry.jp) || 1));
    var arr = [];
    for (var k = 0; k < count; k++) arr.push(start + k);
    return arr;
  }

  function detectScheduleConflicts(entries) {
    var list = entries || [];
    var conflicts = [];
    var seen = {};
    for (var i = 0; i < list.length; i++) {
      var a = list[i];
      var rA = expandedWakaPeriods(a);
      for (var j = i + 1; j < list.length; j++) {
        var b = list[j];
        if (a.day !== b.day) continue;
        var rB = expandedWakaPeriods(b);
        var overlap = rA.find(function (p) { return rB.indexOf(p) >= 0; });
        if (overlap == null) continue;
        if (a.teacher && b.teacher && a.teacher.trim().toLowerCase() === b.teacher.trim().toLowerCase()) {
          var kt = "T|" + a.day + "|" + overlap + "|" + a.id + "|" + b.id;
          if (!seen[kt]) { seen[kt] = 1; conflicts.push("Bentrok Guru: " + a.teacher + " pada " + a.day + " JP " + overlap + " (" + a.className + " & " + b.className + ")"); }
        }
        if (a.className && b.className && a.className.trim().toLowerCase() === b.className.trim().toLowerCase()) {
          var kc = "C|" + a.day + "|" + overlap + "|" + a.id + "|" + b.id;
          if (!seen[kc]) { seen[kc] = 1; conflicts.push("Bentrok Kelas: " + a.className + " pada " + a.day + " JP " + overlap + " (" + a.subject + " & " + b.subject + ")"); }
        }
        if (a.room && b.room && a.room.trim().toLowerCase() === b.room.trim().toLowerCase()) {
          var kr = "R|" + a.day + "|" + overlap + "|" + a.id + "|" + b.id;
          if (!seen[kr]) { seen[kr] = 1; conflicts.push("Bentrok Ruang: " + a.room + " pada " + a.day + " JP " + overlap + " (" + a.className + " & " + b.className + ")"); }
        }
      }
    }
    return conflicts;
  }

  function conflictsForCandidate(candidate, existing) {
    var pool = (existing || []).filter(function (x) { return x.id !== candidate.id; }).concat([candidate]);
    var conflicts = [];
    for (var i = 0; i < pool.length - 1; i++) {
      var other = pool[i];
      if (other.day !== candidate.day) continue;
      var rA = expandedWakaPeriods(other);
      var rB = expandedWakaPeriods(candidate);
      var overlap = rA.find(function (p) { return rB.indexOf(p) >= 0; });
      if (overlap == null) continue;
      if (other.teacher && candidate.teacher && other.teacher.trim().toLowerCase() === candidate.teacher.trim().toLowerCase()) {
        conflicts.push("Bentrok Guru: " + candidate.teacher + " (" + candidate.day + " JP " + overlap + " dengan " + other.className + ")");
      }
      if (other.className && candidate.className && other.className.trim().toLowerCase() === candidate.className.trim().toLowerCase()) {
        conflicts.push("Bentrok Kelas: " + candidate.className + " (" + candidate.day + " JP " + overlap + " dengan " + other.subject + ")");
      }
      if (other.room && candidate.room && other.room.trim().toLowerCase() === candidate.room.trim().toLowerCase()) {
        conflicts.push("Bentrok Ruang: " + candidate.room + " (" + candidate.day + " JP " + overlap + " dipakai " + other.className + ")");
      }
    }
    return conflicts;
  }

  function solveWakaTimetable(loads, keepLocked) {
    var wb = state.wakaBell || defaultWakaBell();
    var days = activeWakaDays(wb);
    var unav = state.wakaUnavailabilities || [];
    var placed = keepLocked ? (state.wakaSchedule || []).filter(function (e) { return !!e.locked; }).map(function (e) { return Object.assign({}, e); }) : [];

    var teacherTot = {};
    (loads || []).forEach(function (l) {
      var k = String(l.teacher || "").trim().toLowerCase();
      teacherTot[k] = (teacherTot[k] || 0) + Math.max(1, Number(l.totalJp) || 2);
    });

    var blocks = [];
    (loads || []).forEach(function (l) {
      if (!l.teacher || !l.subject || !l.className) return;
      var rem = Math.min(20, Math.max(1, Number(l.totalJp) || 2));
      var bSize = Math.min(4, Math.max(1, Number(l.blockSize) || 2));
      var tTot = teacherTot[l.teacher.trim().toLowerCase()] || rem;
      while (rem > 0) {
        var chunk = Math.min(bSize, rem);
        blocks.push({ load: l, jp: chunk, teacherTotal: tTot });
        rem -= chunk;
      }
    });

    blocks.sort(function (a, b) {
      if (b.jp !== a.jp) return b.jp - a.jp;
      if (b.teacherTotal !== a.teacherTotal) return b.teacherTotal - a.teacherTotal;
      return String(a.load.className).localeCompare(String(b.load.className));
    });

    function isUnavailable(teacher, day, pStart, jp) {
      var tLow = String(teacher || "").trim().toLowerCase();
      return unav.some(function (u) {
        if (String(u.teacher || "").trim().toLowerCase() !== tLow || u.day !== day) return false;
        var up = Number(u.period) || 0;
        return up === 0 || (up >= pStart && up <= pStart + jp - 1);
      });
    }

    function tryPlace(block, pool) {
      var best = null, bestScore = 1e9;
      days.forEach(function (d) {
        var maxP = maxPeriodsForDay(wb, d);
        var sameDay = pool.filter(function (e) {
          return e.day === d && e.className.toLowerCase() === block.load.className.trim().toLowerCase() && e.subject.toLowerCase() === block.load.subject.trim().toLowerCase();
        }).length;
        var tLoadDay = pool.filter(function (e) { return e.day === d && e.teacher.toLowerCase() === block.load.teacher.trim().toLowerCase(); })
          .reduce(function (acc, e) { return acc + (Number(e.jp) || 1); }, 0);
        var cLoadDay = pool.filter(function (e) { return e.day === d && e.className.toLowerCase() === block.load.className.trim().toLowerCase(); })
          .reduce(function (acc, e) { return acc + (Number(e.jp) || 1); }, 0);
        for (var p = 1; p <= maxP - block.jp + 1; p++) {
          if (isUnavailable(block.load.teacher, d, p, block.jp)) continue;
          var cand = {
            id: uid("auto"),
            day: d,
            period: p,
            jp: block.jp,
            teacher: block.load.teacher.trim(),
            subject: block.load.subject.trim(),
            className: block.load.className.trim(),
            room: (block.load.room || "").trim(),
            locked: false
          };
          if (conflictsForCandidate(cand, pool).length === 0) {
            var score = sameDay * 100 + tLoadDay * 8 + cLoadDay * 4 + p;
            if (score < bestScore) { bestScore = score; best = cand; }
          }
        }
      });
      return best;
    }

    var unplaced = [], placedCount = 0;
    blocks.forEach(function (b) {
      var slot = tryPlace(b, placed);
      if (slot) {
        placed.push(slot);
        placedCount++;
      } else {
        var repaired = false;
        for (var idx = 0; idx < placed.length; idx++) {
          var blk = placed[idx];
          if (blk.locked) continue;
          var without = placed.filter(function (_, k) { return k !== idx; });
          var candSlot = tryPlace(b, without);
          if (!candSlot) continue;
          var movedBlk = tryPlace({ load: { teacher: blk.teacher, subject: blk.subject, className: blk.className, room: blk.room }, jp: blk.jp, teacherTotal: blk.jp }, without.concat([candSlot]));
          if (movedBlk) {
            placed[idx] = Object.assign({}, movedBlk, { id: blk.id });
            placed.push(candSlot);
            placedCount++;
            repaired = true;
            break;
          }
        }
        if (!repaired) unplaced.push(b.load.subject + " (" + b.load.className + ", " + b.load.teacher + ", " + b.jp + " JP)");
      }
    });

    var dayOrd = { Senin: 1, Selasa: 2, Rabu: 3, Kamis: 4, Jumat: 5, Sabtu: 6 };
    placed.sort(function (a, b) {
      return (dayOrd[a.day] || 9) - (dayOrd[b.day] || 9) || Number(a.period) - Number(b.period) || String(a.className).localeCompare(String(b.className));
    });
    return { generatedEntries: placed, placedBlocks: placedCount, totalBlocks: blocks.length, unplacedLoads: unplaced };
  }

  function buildJtmSummaries() {
    var byTeacher = {};
    var staffByName = {};
    (state.staff || []).forEach(function (s) {
      if (s.name) staffByName[s.name.trim().toLowerCase()] = s;
    });
    (state.wakaSchedule || []).forEach(function (w) {
      if (!w.teacher) return;
      var k = w.teacher.trim().toLowerCase();
      if (!byTeacher[k]) {
        var meta = staffByName[k] || {};
        byTeacher[k] = { teacher: w.teacher.trim(), nip: meta.nip || "", phone: meta.phone || "", totalJp: 0, classes: [], subjects: [] };
      }
      byTeacher[k].totalJp += Number(w.jp) || 1;
      if (w.className && byTeacher[k].classes.indexOf(w.className) < 0) byTeacher[k].classes.push(w.className);
      if (w.subject && byTeacher[k].subjects.indexOf(w.subject) < 0) byTeacher[k].subjects.push(w.subject);
    });
    return Object.keys(byTeacher).map(function (k) {
      var item = byTeacher[k];
      item.classes.sort();
      item.subjects.sort();
      return item;
    }).sort(function (a, b) { return b.totalJp - a.totalJp; });
  }

  function findFreeTeachersForSlot(day, startPeriod, jpCount, excludeTeacher, targetSubject) {
    var endPeriod = Number(startPeriod) + Math.max(1, Number(jpCount) || 1) - 1;
    var busy = {};
    (state.wakaSchedule || []).forEach(function (w) {
      if (w.day !== day) return;
      var overlap = expandedWakaPeriods(w).some(function (p) { return p >= startPeriod && p <= endPeriod; });
      if (overlap && w.teacher) busy[w.teacher.trim().toLowerCase()] = true;
    });
    var roster = {};
    (state.staff || []).forEach(function (st) {
      if (st.name) roster[st.name.trim().toLowerCase()] = { teacher: st.name.trim(), phone: st.phone || "", subject: st.subject || "", role: st.role || "Guru" };
    });
    (state.wakaSchedule || []).forEach(function (w) {
      if (w.teacher) {
        var k = w.teacher.trim().toLowerCase();
        if (!roster[k]) roster[k] = { teacher: w.teacher.trim(), phone: "", subject: w.subject || "", role: "Guru Mapel" };
      }
    });
    var exclLow = String(excludeTeacher || "").trim().toLowerCase();
    var subLow = String(targetSubject || "").trim().toLowerCase();
    return Object.keys(roster)
      .filter(function (k) { return k !== exclLow && !busy[k]; })
      .map(function (k) {
        var r = roster[k];
        return {
          teacher: r.teacher,
          phone: r.phone,
          subject: r.subject,
          role: r.role,
          sameSubject: Boolean(subLow && r.subject.toLowerCase().indexOf(subLow) >= 0)
        };
      })
      .sort(function (a, b) {
        if (b.sameSubject !== a.sameSubject) return b.sameSubject ? 1 : -1;
        return a.teacher.localeCompare(b.teacher);
      });
  }

  function normalizeWakaDay(raw) {
    var v = String(raw || "").trim().toLowerCase();
    if (/^(sen|mon|1$)/.test(v) || v.indexOf("senin") >= 0 || v.indexOf("monday") >= 0) return "Senin";
    if (/^(sel|tue|2$)/.test(v) || v.indexOf("selasa") >= 0 || v.indexOf("tuesday") >= 0) return "Selasa";
    if (/^(rab|wed|3$)/.test(v) || v.indexOf("rabu") >= 0 || v.indexOf("wednesday") >= 0) return "Rabu";
    if (/^(kam|thu|4$)/.test(v) || v.indexOf("kamis") >= 0 || v.indexOf("thursday") >= 0) return "Kamis";
    if (/^(jum|fri|5$)/.test(v) || v.indexOf("jumat") >= 0 || v.indexOf("jum'at") >= 0 || v.indexOf("friday") >= 0) return "Jumat";
    if (/^(sab|sat|6$)/.test(v) || v.indexOf("sabtu") >= 0 || v.indexOf("saturday") >= 0) return "Sabtu";
    return null;
  }

  function parseWakaScheduleRows(rows) {
    if (!Array.isArray(rows) || !rows.length) return { entries: [], skipped: 0 };
    var first = rows[0].map(function (c) { return String(c || "").trim().toLowerCase(); });
    var hasHeader = first.some(function (h) { return /hari|day|guru|teacher|mapel|subject|kelas|class|jam|period/.test(h); });
    var colMap = { day: 0, period: 1, jp: 2, className: 3, subject: 4, teacher: 5, room: 6 };
    if (hasHeader) {
      var found = { day: -1, period: -1, jp: -1, className: -1, subject: -1, teacher: -1, room: -1 };
      first.forEach(function (h, i) {
        if (found.day < 0 && /(hari|day)/.test(h)) found.day = i;
        else if (found.period < 0 && /(jam|period|ke)/.test(h) && !/jumlah|jp/.test(h)) found.period = i;
        else if (found.jp < 0 && /(^jp$|jumlah|durasi|lessons)/.test(h)) found.jp = i;
        else if (found.className < 0 && /(kelas|class|rombel)/.test(h)) found.className = i;
        else if (found.subject < 0 && /(mapel|pelajaran|subject)/.test(h)) found.subject = i;
        else if (found.teacher < 0 && /(guru|pengampu|teacher)/.test(h)) found.teacher = i;
        else if (found.room < 0 && /(ruang|room|lab)/.test(h)) found.room = i;
      });
      if (found.day >= 0 && found.teacher >= 0) colMap = found;
    }
    var entries = [], skipped = 0;
    for (var r = hasHeader ? 1 : 0; r < rows.length; r++) {
      var row = rows[r];
      if (!row || row.every(function (c) { return !String(c || "").trim(); })) continue;
      var get = function (idx) { return idx >= 0 && row[idx] != null ? String(row[idx]).replace(/^"|"$/g, "").trim() : ""; };
      var day = normalizeWakaDay(get(colMap.day));
      var teacher = get(colMap.teacher);
      var className = get(colMap.className);
      var subject = get(colMap.subject);
      if (!day || !teacher || (!className && !subject)) { skipped++; continue; }
      var rawP = get(colMap.period) || "1";
      var nums = rawP.match(/\d+/g) || ["1"];
      var pStart = Math.min(12, Math.max(1, Number(nums[0]) || 1));
      var rawJp = Number(get(colMap.jp));
      var jp = rawJp > 0 ? Math.min(6, rawJp) : (nums.length >= 2 && Number(nums[1]) >= pStart ? Math.min(6, Number(nums[1]) - pStart + 1) : 1);
      entries.push({
        id: uid("imp"),
        day: day,
        period: pStart,
        jp: jp,
        className: className || "Umum",
        subject: subject || "Mata Pelajaran",
        teacher: teacher,
        room: get(colMap.room),
        locked: false
      });
    }
    return { entries: entries, skipped: skipped };
  }

  function parseWakaScheduleCsv(text) {
    var lines = String(text || "").split(/\r?\n/).filter(function (l) { return l.trim().length > 0; });
    if (!lines.length) return { entries: [], skipped: 0 };
    var sep = lines[0].indexOf("\t") >= 0 ? "\t" : (lines[0].indexOf(";") >= 0 ? ";" : ",");
    var rows = lines.map(function (ln) {
      var out = [], cur = "", inQ = false;
      for (var i = 0; i < ln.length; i++) {
        var ch = ln[i];
        if (ch === '"') { inQ = !inQ; continue; }
        if (ch === sep && !inQ) { out.push(cur.trim()); cur = ""; }
        else cur += ch;
      }
      out.push(cur.trim());
      return out;
    });
    return parseWakaScheduleRows(rows);
  }

  function sampleWakaCsvTemplate() {
    return "Hari;Jam;JP;Kelas;Mapel;Guru;Ruang\n" +
      "Senin;1;2;VII-A;IPA;Ilyas, S.Pd.;Lab IPA\n" +
      "Senin;3;2;VII-B;Bahasa Indonesia;Siti Aminah, S.Pd.;R. VII-B\n" +
      "Jumat;1;2;VII-A;KKA;Ilyas, S.Pd.;Lab Komputer\n";
  }

  async function readXlsxRowsFromArrayBuffer(buf) {
    var u8 = new Uint8Array(buf);
    var dv = new DataView(buf);
    var entries = {};
    var pos = -1;
    for (var i = u8.length - 22; i >= Math.max(0, u8.length - 65536); i--) {
      if (u8[i] === 0x50 && u8[i + 1] === 0x4b && u8[i + 2] === 0x05 && u8[i + 3] === 0x06) { pos = i; break; }
    }
    if (pos < 0) throw new Error("Berkas bukan arsip ZIP/.xlsx yang valid.");
    var cdOffset = dv.getUint32(pos + 16, true);
    var totalEntries = dv.getUint16(pos + 10, true);
    var ptr = cdOffset;
    var dec = new TextDecoder("utf-8");
    for (var k = 0; k < totalEntries && ptr + 46 <= u8.length; k++) {
      if (dv.getUint32(ptr, true) !== 0x02014b50) break;
      var compMethod = dv.getUint16(ptr + 10, true);
      var compSize = dv.getUint32(ptr + 20, true);
      var nameLen = dv.getUint16(ptr + 28, true);
      var extraLen = dv.getUint16(ptr + 30, true);
      var cmtLen = dv.getUint16(ptr + 32, true);
      var lhOff = dv.getUint32(ptr + 42, true);
      var name = dec.decode(u8.subarray(ptr + 46, ptr + 46 + nameLen));
      ptr += 46 + nameLen + extraLen + cmtLen;
      var lhNameLen = dv.getUint16(lhOff + 26, true);
      var lhExtraLen = dv.getUint16(lhOff + 28, true);
      var dataStart = lhOff + 30 + lhNameLen + lhExtraLen;
      entries[name] = { method: compMethod, bytes: u8.subarray(dataStart, dataStart + compSize) };
    }
    async function extractText(entry) {
      if (!entry) return "";
      if (entry.method === 0) return dec.decode(entry.bytes);
      if (entry.method === 8) {
        if (typeof DecompressionStream !== "function") throw new Error("Browser ini belum mendukung dekompresi .xlsx langsung. Simpan sebagai .csv dari Excel/aSc Timetables lalu impor ulang.");
        var ds = new DecompressionStream("deflate-raw");
        var w = ds.writable.getWriter();
        w.write(entry.bytes);
        w.close();
        var ab = await new Response(ds.readable).arrayBuffer();
        return dec.decode(ab);
      }
      throw new Error("Metode kompresi ZIP (" + entry.method + ") tidak didukung.");
    }
    var sstXml = await extractText(entries["xl/sharedStrings.xml"]);
    var shared = [];
    if (sstXml) {
      var sis = sstXml.match(/<si[\s\S]*?<\/si>/g) || [];
      shared = sis.map(function (si) {
        return (si.match(/<t[^>]*>([\s\S]*?)<\/t>/g) || []).map(function (t) {
          return t.replace(/<[^>]+>/g, "").replace(/&amp;/g, "&").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, '"');
        }).join("");
      });
    }
    var sheetName = Object.keys(entries).filter(function (n) { return /^xl\/worksheets\/sheet\d+\.xml$/i.test(n); }).sort()[0];
    if (!sheetName) throw new Error("Worksheet tidak ditemukan dalam file .xlsx.");
    var shXml = await extractText(entries[sheetName]);
    var rowMatches = shXml.match(/<row[\s\S]*?<\/row>/g) || [];
    return rowMatches.map(function (rm) {
      var cells = [], cMatches = rm.match(/<c\b[\s\S]*?(?:<\/c>|\/>)/g) || [];
      cMatches.forEach(function (cm) {
        var refM = cm.match(/\br="([A-Z]+)\d+"/);
        var colIdx = cells.length;
        if (refM) {
          colIdx = 0;
          for (var ci = 0; ci < refM[1].length; ci++) colIdx = colIdx * 26 + (refM[1].charCodeAt(ci) - 64);
          colIdx -= 1;
        }
        var typeM = cm.match(/\bt="([^"]+)"/);
        var tp = typeM ? typeM[1] : "";
        var val = "";
        if (tp === "s") {
          var vm = cm.match(/<v>([^<]*)<\/v>/);
          val = vm ? (shared[Number(vm[1])] || "") : "";
        } else if (tp === "inlineStr") {
          var tm = cm.match(/<t[^>]*>([\s\S]*?)<\/t>/);
          val = tm ? tm[1] : "";
        } else {
          var vm2 = cm.match(/<v>([^<]*)<\/v>/);
          val = vm2 ? vm2[1] : "";
        }
        while (cells.length <= colIdx) cells.push("");
        cells[colIdx] = val.replace(/&amp;/g, "&").replace(/&lt;/g, "<").replace(/&gt;/g, ">");
      });
      return cells;
    });
  }

  // Offline Native OpenXML Multi-Sheet .xlsx Builder (PKZIP Store Method 0)
  var CRC_TABLE = null;
  function crc32Bytes(u8) {
    if (!CRC_TABLE) {
      CRC_TABLE = new Uint32Array(256);
      for (var n = 0; n < 256; n++) {
        var c = n;
        for (var k = 0; k < 8; k++) c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
        CRC_TABLE[n] = c >>> 0;
      }
    }
    var crc = 0xffffffff;
    for (var i = 0; i < u8.length; i++) crc = CRC_TABLE[(crc ^ u8[i]) & 0xff] ^ (crc >>> 8);
    return (crc ^ 0xffffffff) >>> 0;
  }

  function buildZipStoreBytes(files) {
    var enc = new TextEncoder();
    var locals = [], centrals = [], offset = 0;
    files.forEach(function (f) {
      var nb = enc.encode(f.name);
      var db = typeof f.content === "string" ? enc.encode(f.content) : f.content;
      var crc = crc32Bytes(db);
      var lh = new Uint8Array(30 + nb.length);
      var ldv = new DataView(lh.buffer);
      ldv.setUint32(0, 0x04034b50, true); ldv.setUint16(4, 20, true); ldv.setUint16(6, 0x0800, true);
      ldv.setUint16(8, 0, true); ldv.setUint16(10, 0, true); ldv.setUint16(12, 0x5421, true);
      ldv.setUint32(14, crc, true); ldv.setUint32(18, db.length, true); ldv.setUint32(22, db.length, true);
      ldv.setUint16(26, nb.length, true); ldv.setUint16(28, 0, true);
      lh.set(nb, 30);
      locals.push(lh, db);

      var ch = new Uint8Array(46 + nb.length);
      var cdv = new DataView(ch.buffer);
      cdv.setUint32(0, 0x02014b50, true); cdv.setUint16(4, 20, true); cdv.setUint16(6, 20, true);
      cdv.setUint16(8, 0x0800, true); cdv.setUint16(10, 0, true); cdv.setUint16(12, 0, true);
      cdv.setUint16(14, 0x5421, true); cdv.setUint32(16, crc, true); cdv.setUint32(20, db.length, true);
      cdv.setUint32(24, db.length, true); cdv.setUint16(28, nb.length, true);
      cdv.setUint32(42, offset, true);
      ch.set(nb, 46);
      centrals.push(ch);
      offset += lh.length + db.length;
    });
    var cdSize = centrals.reduce(function (a, b) { return a + b.length; }, 0);
    var eocd = new Uint8Array(22);
    var edv = new DataView(eocd.buffer);
    edv.setUint32(0, 0x06054b50, true);
    edv.setUint16(8, files.length, true); edv.setUint16(10, files.length, true);
    edv.setUint32(12, cdSize, true); edv.setUint32(16, offset, true);
    var total = offset + cdSize + 22;
    var out = new Uint8Array(total), p = 0;
    locals.forEach(function (a) { out.set(a, p); p += a.length; });
    centrals.forEach(function (a) { out.set(a, p); p += a.length; });
    out.set(eocd, p);
    return out;
  }

  function xlsxCol(n) {
    var s = "";
    while (n > 0) { var m = (n - 1) % 26; s = String.fromCharCode(65 + m) + s; n = Math.floor((n - 1) / 26); }
    return s;
  }

  function xlsxEsc(s) {
    return String(s == null ? "" : s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
  }

  function buildWorksheetXml(title, rows, widths) {
    var xml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols>' +
      (widths || [14, 10, 16, 22, 22, 22, 22]).map(function (w, i) {
        return '<col min="' + (i + 1) + '" max="' + (i + 1) + '" width="' + w + '" customWidth="1"/>';
      }).join("") +
      '</cols><sheetData>' +
      '<row r="1"><c r="A1" t="inlineStr" s="2"><is><t>' + xlsxEsc(title) + '</t></is></c></row>';
    rows.forEach(function (rVals, idx) {
      var rNum = idx + 3;
      var styleId = idx === 0 ? 1 : 3;
      xml += '<row r="' + rNum + '">';
      rVals.forEach(function (val, cIdx) {
        var ref = xlsxCol(cIdx + 1) + rNum;
        if (typeof val === "number" && isFinite(val) && idx > 0) {
          xml += '<c r="' + ref + '" s="' + styleId + '"><v>' + val + '</v></c>';
        } else {
          var txt = String(val == null ? "" : val);
          if (/^[=+\-@\t\r]/.test(txt)) txt = "'" + txt;
          xml += '<c r="' + ref + '" t="inlineStr" s="' + styleId + '"><is><t>' + xlsxEsc(txt) + '</t></is></c>';
        }
      });
      xml += '</row>';
    });
    return xml + '</sheetData></worksheet>';
  }

  function buildWakaXlsxBytes() {
    var sc = state.school || {};
    var schoolName = sc.schoolName || "SIM Sekolah";
    var wb = state.wakaBell || defaultWakaBell();
    var days = activeWakaDays(wb);
    var entries = state.wakaSchedule || [];
    var clsSet = {};
    (wb.classesList || []).forEach(function (c) { if (c) clsSet[c] = true; });
    entries.forEach(function (e) { if (e.className) clsSet[e.className] = true; });
    var classes = Object.keys(clsSet).sort();
    if (!classes.length) classes = ["VII-A"];
    var jtm = buildJtmSummaries();
    var teachers = jtm.map(function (t) { return t.teacher; });
    var cfg = state.wakaConfig || { minJtm: 24, maxJtm: 40 };

    // Sheet 1: Matriks Per Kelas
    var s1Rows = [["Hari", "Jam", "Waktu"].concat(classes)];
    days.forEach(function (d) {
      var maxP = maxPeriodsForDay(wb, d);
      var slots = bellSlotsForDay(wb, d);
      for (var p = 1; p <= maxP; p++) {
        var sl = slots.find(function (x) { return x.type === "PELAJARAN" && x.period === p; });
        var row = [d, "JP " + p, sl ? sl.timeRange : "-"];
        classes.forEach(function (cls) {
          var match = entries.find(function (e) {
            return e.day === d && e.className.toLowerCase() === cls.toLowerCase() && p >= Number(e.period) && p <= Number(e.period) + (Number(e.jp) || 1) - 1;
          });
          row.push(match ? (match.subject + " (" + match.teacher + (match.room ? " - " + match.room : "") + ")") : "-");
        });
        s1Rows.push(row);
      }
    });

    // Sheet 2: Matriks Per Guru
    var tHeaders = teachers.length ? teachers : [sc.teacherName || "Guru"];
    var s2Rows = [["Hari", "Jam", "Waktu"].concat(tHeaders)];
    days.forEach(function (d) {
      var maxP = maxPeriodsForDay(wb, d);
      var slots = bellSlotsForDay(wb, d);
      for (var p = 1; p <= maxP; p++) {
        var sl = slots.find(function (x) { return x.type === "PELAJARAN" && x.period === p; });
        var row = [d, "JP " + p, sl ? sl.timeRange : "-"];
        tHeaders.forEach(function (tName) {
          var match = entries.find(function (e) {
            return e.day === d && e.teacher.toLowerCase() === tName.toLowerCase() && p >= Number(e.period) && p <= Number(e.period) + (Number(e.jp) || 1) - 1;
          });
          row.push(match ? (match.className + " • " + match.subject + (match.room ? " [" + match.room + "]" : "")) : "-");
        });
        s2Rows.push(row);
      }
    });

    // Sheet 3: Rekap JTM Guru
    var s3Rows = [["No", "Nama Guru", "NIP", "Total JTM", "Status (" + cfg.minJtm + "-" + cfg.maxJtm + " JP)", "Kelas Diampu", "Mata Pelajaran"]];
    jtm.forEach(function (item, idx) {
      var stTxt = item.totalJp < cfg.minJtm ? "Kurang" : item.totalJp > cfg.maxJtm ? "Kelebihan" : "Ideal";
      s3Rows.push([idx + 1, item.teacher, item.nip || "-", item.totalJp, stTxt, item.classes.join(", "), item.subjects.join(", ")]);
    });

    // Sheet 4: Preset Bel
    var s4Rows = [["Preset Hari", "Waktu", "Kegiatan / Jam", "Jenis"]];
    [
      ["Senin–Kamis (Normal)", bellSlotsForPreset(wb, "normal")],
      ["Khusus Jumat", bellSlotsForPreset(wb, "jumat")],
      ["Khusus Sabtu", bellSlotsForPreset(wb, "sabtu")]
    ].concat(wb.ramadanEnabled ? [["Mode Ramadan", bellSlotsForPreset(wb, "ramadan")]] : []).forEach(function (pair) {
      pair[1].forEach(function (sl) { s4Rows.push([pair[0], sl.timeRange, sl.label, sl.type]); });
    });

    var sheets = [
      { name: "Matriks Per Kelas", xml: buildWorksheetXml("MATRIKS JADWAL PER KELAS — " + schoolName, s1Rows, [12, 8, 14].concat(classes.map(function () { return 24; }))) },
      { name: "Matriks Per Guru", xml: buildWorksheetXml("MATRIKS JADWAL PER GURU — " + schoolName, s2Rows, [12, 8, 14].concat(tHeaders.map(function () { return 24; }))) },
      { name: "Rekap JTM Guru", xml: buildWorksheetXml("REKAP BEBAN JTM GURU — " + schoolName, s3Rows, [6, 26, 20, 12, 18, 22, 24]) },
      { name: "Preset Bel", xml: buildWorksheetXml("STRUKTUR BEL PER HARI — " + schoolName, s4Rows, [22, 15, 26, 14]) }
    ];

    var contentTypes = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">' +
      '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>' +
      '<Default Extension="xml" ContentType="application/xml"/>' +
      '<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>' +
      '<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>' +
      sheets.map(function (_, i) { return '<Override PartName="/xl/worksheets/sheet' + (i + 1) + '.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>'; }).join("") +
      '</Types>';

    var rootRels = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">' +
      '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>' +
      '</Relationships>';

    var wbXml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>' +
      sheets.map(function (sh, i) { return '<sheet name="' + xlsxEsc(sh.name) + '" sheetId="' + (i + 1) + '" r:id="rId' + (i + 1) + '"/>'; }).join("") +
      '</sheets></workbook>';

    var wbRels = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">' +
      sheets.map(function (_, i) { return '<Relationship Id="rId' + (i + 1) + '" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet' + (i + 1) + '.xml"/>'; }).join("") +
      '<Relationship Id="rId' + (sheets.length + 1) + '" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>' +
      '</Relationships>';

    var stylesXml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
      '<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">' +
      '<fonts count="3"><font><sz val="10"/><name val="Calibri"/></font><font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font><font><b/><sz val="12"/><color rgb="FF0D6E66"/><name val="Calibri"/></font></fonts>' +
      '<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF0D6E66"/></patternFill></fill></fills>' +
      '<borders count="2"><border/><border><left style="thin"><color rgb="FFCBD5E1"/></left><right style="thin"><color rgb="FFCBD5E1"/></right><top style="thin"><color rgb="FFCBD5E1"/></top><bottom style="thin"><color rgb="FFCBD5E1"/></bottom></border></borders>' +
      '<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>' +
      '<cellXfs count="4">' +
      '<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>' +
      '<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>' +
      '<xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>' +
      '<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>' +
      '</cellXfs></styleSheet>';

    var zipFiles = [
      { name: "[Content_Types].xml", content: contentTypes },
      { name: "_rels/.rels", content: rootRels },
      { name: "xl/workbook.xml", content: wbXml },
      { name: "xl/_rels/workbook.xml.rels", content: wbRels },
      { name: "xl/styles.xml", content: stylesXml }
    ].concat(sheets.map(function (sh, i) { return { name: "xl/worksheets/sheet" + (i + 1) + ".xml", content: sh.xml }; }));

    return buildZipStoreBytes(zipFiles);
  }

  function exportWakaXlsx() {
    var bytes = buildWakaXlsxBytes();
    var schoolSafe = String((state.school && state.school.schoolName) || "SIM_Sekolah").replace(/[^A-Za-z0-9_-]/g, "_").slice(0, 28);
    downloadBlob("Matriks_Jadwal_" + schoolSafe + "_" + todayIso() + ".xlsx", bytes, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
  }

  function computeDataHealth() {
    var issues = [];
    var seenNis = {}, seenNisn = {}, seenNip = {};
    state.students.forEach(function (s) {
      if (!s.className) issues.push({ sev: "WARN", cat: "Siswa", msg: s.name + " belum memiliki kelas." });
      if (!s.birthDate) issues.push({ sev: "WARN", cat: "Siswa", msg: s.name + " belum memiliki tanggal lahir (login Portal Ortu)." });
      if (s.nis) {
        if (seenNis[s.nis]) issues.push({ sev: "CRITICAL", cat: "Duplikat NIS", msg: "NIS " + s.nis + " dipakai oleh " + seenNis[s.nis] + " dan " + s.name });
        seenNis[s.nis] = s.name;
      }
      if (s.nisn) {
        if (seenNisn[s.nisn]) issues.push({ sev: "CRITICAL", cat: "Duplikat NISN", msg: "NISN " + s.nisn + " ganda pada " + seenNisn[s.nisn] + " & " + s.name });
        seenNisn[s.nisn] = s.name;
      }
    });
    state.staff.forEach(function (st) {
      if (!st.phone) issues.push({ sev: "WARN", cat: "GTK", msg: st.name + " belum memiliki nomor WhatsApp." });
      if (st.nip) {
        if (seenNip[st.nip]) issues.push({ sev: "CRITICAL", cat: "Duplikat NIP", msg: "NIP " + st.nip + " ganda pada " + seenNip[st.nip] + " & " + st.name });
        seenNip[st.nip] = st.name;
      }
    });
    detectScheduleConflicts(state.wakaSchedule).forEach(function (c) {
      issues.push({ sev: "CRITICAL", cat: "Jadwal Waka", msg: c });
    });
    var totalChecked = state.students.length + state.staff.length + state.grades.length + state.wakaSchedule.length;
    var crit = issues.filter(function (i) { return i.sev === "CRITICAL"; }).length;
    var warn = issues.filter(function (i) { return i.sev === "WARN"; }).length;
    var score = totalChecked === 0 ? 100 : Math.max(0, 100 - crit * 18 - warn * 5);
    return { totalChecked: totalChecked, critical: crit, warning: warn, score: score, issues: issues };
  }

  function computeAccreditation8Snp() {
    return [
      { code: "SNP-1", name: "Standar Isi", evidence: "Dokumen RPP+, CP/ATP, KKA", ready: Math.min(8, state.documents.length), target: 8 },
      { code: "SNP-2", name: "Standar Proses", evidence: "Jurnal Mengajar, Jadwal & Presensi", ready: Math.min(8, state.journals.length + state.wakaSchedule.length + (state.attendance.length > 0 ? 2 : 0)), target: 8 },
      { code: "SNP-3", name: "Standar Kompetensi Lulusan", evidence: "Jurnal 7 Kebiasaan & E-Poin BK", ready: Math.min(8, state.habits.length + state.bkPoints.length), target: 8 },
      { code: "SNP-4", name: "Standar Penilaian", evidence: "Buku Nilai KKTP, LJK & Bank Soal", ready: Math.min(10, state.grades.length + state.questions.length + state.ljkSessions.length), target: 10 },
      { code: "SNP-5", name: "Standar GTK / Tendik", evidence: "Direktori GTK & Pembagian Tugas", ready: Math.min(6, state.staff.length), target: 6 },
      { code: "SNP-6", name: "Standar Sarpras", evidence: "Data Sarpras & Buku Induk Siswa", ready: Math.min(8, state.sarpras.length + state.students.length), target: 8 },
      { code: "SNP-7", name: "Standar Pengelolaan", evidence: "Disposisi, Pengumuman & Arsip Tahun", ready: Math.min(6, state.dispositions.length + state.announcements.length + state.archives.length), target: 6 },
      { code: "SNP-8", name: "Standar Pembiayaan", evidence: "Buku Kas Umum (BOS / Komite)", ready: Math.min(6, state.financeEntries.length), target: 6 }
    ];
  }

  function formatRupiah(n) {
    var num = Number(n || 0);
    return "Rp " + num.toLocaleString("id-ID");
  }

  function terbilang(n) {
    var num = Math.floor(Math.abs(Number(n || 0)));
    if (num === 0) return "nol rupiah";
    var words = ["", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan", "sembilan", "sepuluh", "sebelas"];
    function rec(x) {
      if (x < 12) return words[x];
      if (x < 20) return rec(x - 10) + " belas";
      if (x < 100) return rec(Math.floor(x / 10)) + " puluh" + (x % 10 ? " " + rec(x % 10) : "");
      if (x < 200) return "seratus" + (x - 100 ? " " + rec(x - 100) : "");
      if (x < 1000) return rec(Math.floor(x / 100)) + " ratus" + (x % 100 ? " " + rec(x % 100) : "");
      if (x < 2000) return "seribu" + (x - 1000 ? " " + rec(x - 1000) : "");
      if (x < 1000000) return rec(Math.floor(x / 1000)) + " ribu" + (x % 1000 ? " " + rec(x % 1000) : "");
      if (x < 1000000000) return rec(Math.floor(x / 1000000)) + " juta" + (x % 1000000 ? " " + rec(x % 1000000) : "");
      return rec(Math.floor(x / 1000000000)) + " miliar" + (x % 1000000000 ? " " + rec(x % 1000000000) : "");
    }
    return (rec(num) + " rupiah").replace(/\s+/g, " ").trim();
  }

  function buildQrMatrixSvg(seed, px) {
    var size = px || 76;
    var cells = 15;
    var hash = 2166136261;
    for (var i = 0; i < seed.length; i++) {
      hash ^= seed.charCodeAt(i);
      hash = (hash * 16777619) >>> 0;
    }
    var rects = "";
    function isFinder(r, c) {
      return (r < 4 && c < 4) || (r < 4 && c >= cells - 4) || (r >= cells - 4 && c < 4);
    }
    for (var r = 0; r < cells; r++) {
      for (var c = 0; c < cells; c++) {
        var fill = false;
        if (isFinder(r, c)) {
          var lr = r >= cells - 4 ? r - (cells - 4) : r;
          var lc = c >= cells - 4 ? c - (cells - 4) : c;
          fill = lr === 0 || lr === 3 || lc === 0 || lc === 3 || ((lr === 1 || lr === 2) && (lc === 1 || lc === 2) && !(lr === 1 && lc === 2) ? true : (lr >= 1 && lr <= 2 && lc >= 1 && lc <= 2));
        } else {
          var v = ((hash ^ (r * 31 + c * 17)) >>> ((r + c) % 16)) & 1;
          fill = v === 1;
        }
        if (fill) {
          rects += '<rect x="' + c + '" y="' + r + '" width="1" height="1" fill="#0f172a"/>';
        }
      }
    }
    return '<svg width="' + size + '" height="' + size + '" viewBox="0 0 ' + cells + ' ' + cells + '" xmlns="http://www.w3.org/2000/svg">' +
      '<rect width="' + cells + '" height="' + cells + '" fill="#ffffff"/>' + rects + '</svg>';
  }

  function openPrintReport(opts) {
    var sc = state.school || {};
    var schoolName = sc.schoolName || "SMPN 1 GONDANG KAB. MOJOKERTO";
    var npsn = sc.npsn || "-";
    var addr = sc.address || "Jalan Raya Karangkuten, Kec. Gondang, Kab. Mojokerto";
    var tName = sc.teacherName || "Ilyas, S.Pd.";
    var tNip = sc.teacherNip || "-";
    var pName = sc.principalName || "Subai, S.Pd.";
    var pNip = sc.principalNip || "-";
    var logoData = null;
    try { logoData = localStorage.getItem(SCHOOL_LOGO_KEY); } catch (e) {}
    var year = new Date().getFullYear();
    var qrPayload = opts.qrPayload || ("SIMSEKOLAH|DOK:" + (opts.docType || "RESMI") + "|NPSN:" + npsn + "|TA:" + (sc.academicYear || "2026/2027"));
    var wm = opts.watermarkText || schoolName;
    var metaHtml = "";
    if (Array.isArray(opts.metaRows) && opts.metaRows.length) {
      metaHtml = '<table class="meta-tbl"><tbody>' + opts.metaRows.map(function (row) {
        return "<tr><th>" + esc(row[0]) + "</th><td>" + esc(row[1]) + "</td></tr>";
      }).join("") + "</tbody></table>";
    }
    var win = window.open("", "_blank", "width=900,height=780");
    if (!win) { alert("Izinkan popup browser untuk membuka pratinjau cetak PDF."); return; }
    var docHtml = '<!DOCTYPE html><html lang="id"><head><meta charset="UTF-8"><title>' + esc(opts.title || "Dokumen") + '</title>' +
      '<style>' +
      '@page{size:A4 ' + (opts.landscape ? "landscape" : "portrait") + ';margin:16mm}' +
      'body{font-family:"Plus Jakarta Sans",Arial,sans-serif;color:#0f172a;font-size:11.5pt;line-height:1.5;position:relative}' +
      '.wm{position:fixed;top:45%;left:50%;transform:translate(-50%,-50%) rotate(-28deg);font-size:44pt;font-weight:800;color:rgba(15,23,42,0.045);white-space:nowrap;pointer-events:none;z-index:0}' +
      '.wrap{position:relative;z-index:1}' +
      '.kop{display:flex;align-items:center;gap:14px;border-bottom:3px double #0d6e66;padding-bottom:10px;margin-bottom:14px}' +
      '.kop img{width:62px;height:62px;object-fit:contain}' +
      '.kop-txt{flex:1;text-align:center}' +
      '.kop-txt h1{font-size:14pt;margin:0;text-transform:uppercase;color:#0d6e66}' +
      '.kop-txt p{font-size:9.5pt;margin:2px 0 0;color:#334155}' +
      '.doc-title{text-align:center;margin:10px 0 12px}' +
      '.doc-title span{display:inline-block;font-size:8.5pt;font-weight:700;padding:2px 10px;border-radius:999px;background:#e6f4f2;color:#0d6e66;text-transform:uppercase}' +
      '.doc-title h2{font-size:13pt;margin:6px 0 0}' +
      '.meta-tbl{width:100%;border-collapse:collapse;margin-bottom:12px;font-size:10pt}' +
      '.meta-tbl th,.meta-tbl td{border:1px solid #cbd5e1;padding:5px 8px;text-align:left}' +
      '.meta-tbl th{width:28%;background:#f8fafc;color:#334155}' +
      'table.rpt{width:100%;border-collapse:collapse;margin:10px 0;font-size:10pt}' +
      'table.rpt th,table.rpt td{border:1px solid #cbd5e1;padding:6px 8px;text-align:left}' +
      'table.rpt th{background:#0d6e66;color:#fff}' +
      '.sig-grid{display:grid;grid-template-columns:1fr 1fr;gap:24px;margin-top:24px;page-break-inside:avoid}' +
      '.sig-box p{margin:2px 0}' +
      '.sig-space{height:52px}' +
      '.qr-strip{display:flex;align-items:center;gap:12px;margin-top:16px;padding:10px;border:1px solid #cbd5e1;border-radius:8px;background:#f8fafc;page-break-inside:avoid}' +
      '.foot{margin-top:16px;border-top:1px solid #cbd5e1;padding-top:8px;font-size:8.5pt;color:#475569;text-align:center}' +
      '.no-print{text-align:right;margin-bottom:10px}' +
      '@media print{.no-print{display:none}}' +
      '</style></head><body>' +
      '<div class="wm">' + esc(wm) + '</div>' +
      '<div class="wrap">' +
      '<div class="no-print"><button onclick="window.print()" style="padding:8px 16px;background:#0d6e66;color:#fff;border:none;border-radius:8px;font-weight:700;cursor:pointer">Cetak / Simpan PDF</button></div>' +
      '<div class="kop">' + (logoData ? '<img src="' + logoData + '" alt="Logo">' : "") +
      '<div class="kop-txt"><h1>' + esc(schoolName) + '</h1><p>NPSN: ' + esc(npsn) + ' • ' + esc(addr) + '</p></div></div>' +
      '<div class="doc-title"><span>' + esc(opts.docType || "Dokumen Resmi") + '</span><h2>' + esc(opts.title || "") + '</h2></div>' +
      metaHtml + (opts.bodyHtml || "") +
      '<div class="sig-grid">' +
      '<div class="sig-box"><p>Mengetahui,</p><p>Kepala ' + esc(schoolName) + '</p><div class="sig-space"></div><p><strong>' + esc(pName) + '</strong></p><p>NIP. ' + esc(pNip) + '</p></div>' +
      '<div class="sig-box"><p>' + esc(todayIso()) + '</p><p>Guru / Petugas Penyusun</p><div class="sig-space"></div><p><strong>' + esc(tName) + '</strong></p><p>NIP. ' + esc(tNip) + '</p></div>' +
      '</div>' +
      '<div class="qr-strip">' + buildQrMatrixSvg(qrPayload, 64) +
      '<div style="font-size:8.5pt"><strong>Verifikasi Keaslian Dokumen (QR)</strong><br><code style="font-size:8pt">' + esc(qrPayload) + '</code><br>Cek validitas melalui halaman <em>cek.html</em> SIM Sekolah.</div></div>' +
      '<div class="foot"><strong>Developed by Ilyas Auliya Alqarany @' + year + '</strong> • SIM ' + esc(schoolName) + ' v' + state.version + '</div>' +
      '</div></body></html>';
    win.document.open();
    win.document.write(docHtml);
    win.document.close();
  }

  function exportWordDoc(filename, title, bodyHtml) {
    var sc = state.school || {};
    var year = new Date().getFullYear();
    var html = '<html xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:w="urn:schemas-microsoft-com:office:word" xmlns="http://www.w3.org/TR/REC-html40"><head><meta charset="utf-8"><title>' + esc(title) + '</title>' +
      '<style>body{font-family:Calibri,Arial,sans-serif;font-size:11pt}table{border-collapse:collapse;width:100%}th,td{border:1px solid #94a3b8;padding:6px}th{background:#0d6e66;color:#fff}</style></head><body>' +
      '<h2>' + esc(sc.schoolName || "Satuan Pendidikan") + '</h2><p>NPSN: ' + esc(sc.npsn || "-") + ' • ' + esc(sc.address || "-") + '</p><hr>' +
      '<h3>' + esc(title) + '</h3>' + bodyHtml +
      '<p><br>Guru: <strong>' + esc(sc.teacherName || "-") + '</strong> | Kepala Sekolah: <strong>' + esc(sc.principalName || "-") + '</strong></p>' +
      '<p style="font-size:9pt;color:#64748b">Developed by Ilyas Auliya Alqarany @' + year + '</p></body></html>';
    downloadBlob(filename.endsWith(".doc") ? filename : filename + ".doc", html, "application/msword");
  }

  function exportCsv(filename, headers, rows) {
    var escCsv = function (cell) {
      var s = String(cell == null ? "" : cell);
      if (/^[=+\-@\t\r]/.test(s)) s = "'" + s;
      return '"' + s.replace(/"/g, '""') + '"';
    };
    var lines = [headers.map(escCsv).join(",")].concat(rows.map(function (r) { return r.map(escCsv).join(","); }));
    downloadBlob(filename.endsWith(".csv") ? filename : filename + ".csv", "\uFEFF" + lines.join("\r\n"), "text/csv;charset=utf-8");
  }

  function downloadBlob(filename, content, mimeType) {
    var blob = new Blob([content], { type: mimeType || "application/octet-stream" });
    var a = document.createElement("a");
    a.href = URL.createObjectURL(blob);
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    setTimeout(function () { URL.revokeObjectURL(a.href); a.remove(); }, 400);
  }

  async function encryptTextAesGcm(plainText, password) {
    var enc = new TextEncoder();
    var salt = crypto.getRandomValues(new Uint8Array(16));
    var iv = crypto.getRandomValues(new Uint8Array(12));
    var keyMat = await crypto.subtle.importKey("raw", enc.encode(password), "PBKDF2", false, ["deriveKey"]);
    var key = await crypto.subtle.deriveKey({ name: "PBKDF2", salt: salt, iterations: 100000, hash: "SHA-256" }, keyMat, { name: "AES-GCM", length: 256 }, false, ["encrypt"]);
    var cipher = await crypto.subtle.encrypt({ name: "AES-GCM", iv: iv }, key, enc.encode(plainText));
    function b64(buf) {
      var bytes = new Uint8Array(buf);
      var bin = "";
      for (var i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
      return btoa(bin);
    }
    return JSON.stringify({ format: "simsekolah_aes256_v1", salt: b64(salt), iv: b64(iv), data: b64(cipher) });
  }

  async function decryptTextAesGcm(payloadStr, password) {
    var obj = JSON.parse(payloadStr);
    if (!obj || obj.format !== "simsekolah_aes256_v1") throw new Error("Format enkripsi tidak dikenali.");
    function unb64(s) {
      var bin = atob(s);
      var arr = new Uint8Array(bin.length);
      for (var i = 0; i < bin.length; i++) arr[i] = bin.charCodeAt(i);
      return arr;
    }
    var enc = new TextEncoder();
    var keyMat = await crypto.subtle.importKey("raw", enc.encode(password), "PBKDF2", false, ["deriveKey"]);
    var key = await crypto.subtle.deriveKey({ name: "PBKDF2", salt: unb64(obj.salt), iterations: 100000, hash: "SHA-256" }, keyMat, { name: "AES-GCM", length: 256 }, false, ["decrypt"]);
    var plain = await crypto.subtle.decrypt({ name: "AES-GCM", iv: unb64(obj.iv) }, key, unb64(obj.data));
    return new TextDecoder().decode(plain);
  }

  function loadDemoSample() {
    mutate(function (s) {
      if (!s.school.schoolName) s.school.schoolName = "SMPN 1 GONDANG KAB. MOJOKERTO";
      if (!s.school.npsn) s.school.npsn = "20502646";
      if (!s.school.address) s.school.address = "Jalan Raya Karangkuten, Kec. Gondang, Kab. Mojokerto, 61372";
      if (!s.school.teacherName) s.school.teacherName = "Ilyas, S.Pd.";
      if (!s.school.teacherNip) s.school.teacherNip = "196908052007011026";
      if (!s.school.principalName) s.school.principalName = "Subai, S.Pd.";
      if (!s.school.principalNip) s.school.principalNip = "196812071997031003";

      if (s.students.length === 0) {
        s.students = [
          { id: "stu_1", nis: "2401001", nisn: "0091200001", name: "Aisyah Rahmawati", gender: "P", className: "VII-A", birthDate: "15-08-2013", parentPhone: "081234500001", status: "Aktif" },
          { id: "stu_2", nis: "2401002", nisn: "0091200002", name: "Bagas Pratama", gender: "L", className: "VII-A", birthDate: "21-03-2013", parentPhone: "081234500002", status: "Aktif" },
          { id: "stu_3", nis: "2401003", nisn: "0091200003", name: "Citra Kusuma", gender: "P", className: "VII-A", birthDate: "09-11-2013", parentPhone: "081234500003", status: "Aktif" },
          { id: "stu_4", nis: "2401004", nisn: "0091200004", name: "Dimas Saputra", gender: "L", className: "VII-A", birthDate: "04-06-2013", parentPhone: "081234500004", status: "Aktif" },
          { id: "stu_5", nis: "2401005", nisn: "0091200005", name: "Eka Wulandari", gender: "P", className: "VII-B", birthDate: "12-01-2013", parentPhone: "081234500005", status: "Aktif" },
          { id: "stu_6", nis: "2401006", nisn: "0091200006", name: "Fajar Nugroho", gender: "L", className: "VII-B", birthDate: "27-09-2013", parentPhone: "081234500006", status: "Aktif" }
        ];
      }
      if (s.staff.length === 0) {
        s.staff = [
          { id: "gtk_1", name: "Subai, S.Pd.", nip: "196812071997031003", role: "Kepala Sekolah", subject: "Manajemen", classWali: "-", phone: "081300000001" },
          { id: "gtk_2", name: "Ilyas, S.Pd.", nip: "196908052007011026", role: "Guru Mapel / Wali Kelas", subject: "IPA & KKA", classWali: "VII-A", phone: "08315882350" },
          { id: "gtk_3", name: "Siti Aminah, S.Pd.", nip: "198204102010012011", role: "Wali Kelas", subject: "Bahasa Indonesia", classWali: "VII-B", phone: "081300000003" },
          { id: "gtk_4", name: "Hendra Wijaya, S.E.", nip: "198807192015021002", role: "TAS / Bendahara BOS", subject: "Tata Usaha", classWali: "-", phone: "081300000004" }
        ];
      }
      if (s.documents.length === 0) {
        s.documents = [
          {
            id: "doc_1", type: "MODUL_AJAR", title: "RPP+ Ekosistem & Konservasi Lingkungan", fase: "Fase D (SMP 7-9)", subject: "IPA", className: "VII-A", duration: "2 x 40 Menit",
            dimensions: ["Keimanan & Ketakwaan", "Penalaran Kritis", "Kolaborasi", "Kemandirian"],
            objectives: "Peserta didik mampu menganalisis interaksi antar komponen ekosistem dan merancang solusi pelestarian lingkungan sekitar.",
            steps: "Memahami: Observasi ekosistem sekolah -> Mengaplikasi: Peta interaksi rantai makanan -> Merefleksi: Komitmen aksi hijau.",
            assessment: "Rubrik KKTP: Observasi (40%), Produk Poster (40%), Refleksi (20%).",
            createdAt: todayIso()
          }
        ];
      }
      if (s.questions.length === 0) {
        s.questions = [
          { id: "q_1", type: "PG", subject: "IPA", level: "C4 (Analisis)", prompt: "Dalam ekosistem sawah, apabila populasi ular menurun drastis akibat perburuan, dampak paling cepat yang terjadi adalah...", options: ["Populasi elang meningkat", "Populasi tikus meningkat pesat", "Hasil panen padi meningkat", "Populasi katak punah seketika"], answer: "B" },
          { id: "q_2", type: "PG", subject: "KKA", level: "C3 (Aplikasi)", prompt: "Manakah praktik penggunaan Kecerdasan Artifisial (AI) yang sesuai etika pembelajaran?", options: ["Menyalin tugas 100% tanpa membaca", "Memakai AI sebagai mitra diskusi & memverifikasi fakta", "Mengunggah data pribadi siswa ke situs publik", "Meniru karya teman tanpa izin"], answer: "B" },
          { id: "q_3", type: "BENAR_SALAH", subject: "IPA", level: "C2 (Pemahaman)", prompt: "Tumbuhan hijau berperan sebagai produsen dalam rantai makanan karena mampu berfotosintesis.", options: ["Benar", "Salah"], answer: "Benar" }
        ];
      }
      if (s.grades.length === 0) {
        s.grades = [
          { id: "grd_1", studentId: "stu_1", name: "Aisyah Rahmawati", nis: "2401001", className: "VII-A", subject: "IPA", formatif: 88, tugas: 90, praktik: 86, sts: 85, sas: 89, proyek: 92, curved: null },
          { id: "grd_2", studentId: "stu_2", name: "Bagas Pratama", nis: "2401002", className: "VII-A", subject: "IPA", formatif: 72, tugas: 74, praktik: 75, sts: 68, sas: 70, proyek: 78, curved: null },
          { id: "grd_3", studentId: "stu_3", name: "Citra Kusuma", nis: "2401003", className: "VII-A", subject: "IPA", formatif: 82, tugas: 84, praktik: 80, sts: 79, sas: 83, proyek: 85, curved: null },
          { id: "grd_4", studentId: "stu_4", name: "Dimas Saputra", nis: "2401004", className: "VII-A", subject: "IPA", formatif: 64, tugas: 68, praktik: 70, sts: 60, sas: 65, proyek: 72, curved: null },
          { id: "grd_5", studentId: "stu_5", name: "Eka Wulandari", nis: "2401005", className: "VII-B", subject: "IPA", formatif: 91, tugas: 92, praktik: 90, sts: 88, sas: 94, proyek: 90, curved: null },
          { id: "grd_6", studentId: "stu_6", name: "Fajar Nugroho", nis: "2401006", className: "VII-B", subject: "IPA", formatif: 76, tugas: 78, praktik: 80, sts: 74, sas: 77, proyek: 80, curved: null }
        ];
      }
      if (s.attendance.length === 0) {
        var dt = todayIso();
        s.attendance = s.students.map(function (st, idx) {
          return { id: "att_" + idx, date: dt, studentId: st.id, name: st.name, nis: st.nis, className: st.className, status: idx === 3 ? "T" : "H", note: idx === 3 ? "Terlambat 5 mnt" : "" };
        });
      }
      if (s.habits.length === 0) {
        var dt2 = todayIso();
        s.habits = s.students.slice(0, 4).map(function (st, i) {
          return { id: "hbt_" + i, date: dt2, studentId: st.id, name: st.name, className: st.className, done: [0, 1, 2, 3, 5] };
        });
      }
      if (s.wakaSchedule.length === 0) {
        s.wakaSchedule = [
          { id: "wk_1", day: "Senin", period: 1, teacher: "Ilyas, S.Pd.", subject: "IPA", className: "VII-A", room: "Lab IPA", jp: 2, locked: false },
          { id: "wk_2", day: "Selasa", period: 2, teacher: "Siti Aminah, S.Pd.", subject: "Bahasa Indonesia", className: "VII-B", room: "R. VII-B", jp: 2, locked: false },
          { id: "wk_3", day: "Rabu", period: 1, teacher: "Ilyas, S.Pd.", subject: "KKA", className: "VII-A", room: "Lab Komputer", jp: 2, locked: false }
        ];
      }
      if (s.wakaLoads.length === 0) {
        s.wakaLoads = [
          { id: "ld_1", teacher: "Ilyas, S.Pd.", subject: "IPA", className: "VII-A", totalJp: 4, blockSize: 2, room: "Lab IPA" },
          { id: "ld_2", teacher: "Siti Aminah, S.Pd.", subject: "Bahasa Indonesia", className: "VII-B", totalJp: 4, blockSize: 2, room: "R. VII-B" }
        ];
      }
      if (s.financeEntries.length === 0) {
        s.financeEntries = [
          { id: "fin_1", date: todayIso(), type: "MASUK", category: "Dana BOS", desc: "Pencairan BOS Tahap 1", party: "Bendahara Daerah", amount: 25000000 },
          { id: "fin_2", date: todayIso(), type: "KELUAR", category: "ATK & Perangkat Ajar", desc: "Pengadaan Kertas A4 & LJK", party: "Toko Jaya Abadi", amount: 1850000 }
        ];
      }
      if (s.announcements.length === 0) {
        s.announcements = [
          { id: "ann_1", date: todayIso(), title: "Persiapan Supervisi & Pengesahan Perangkat Ajar", body: "Mohon Bapak/Ibu GTK melengkapi RPP+ Deep Learning dan Buku Nilai KKTP sebelum akhir pekan.", audience: "Semua Warga Sekolah", pinned: true }
        ];
      }
    }, "Muat Data Contoh", "Memuat data sekolah contoh lintas modul ke SimStore.");
  }

  function exportAllJson() {
    return JSON.stringify({
      format: "simsekolah_web_backup_v2",
      exportedAt: new Date().toISOString(),
      data: state,
      agendas: safeParse(AGENDA_KEY, [])
    }, null, 2);
  }

  function importAllJson(rawText) {
    var parsed = JSON.parse(rawText);
    var payload = parsed && parsed.data ? parsed.data : parsed;
    if (!payload || typeof payload !== "object" || !payload.school) {
      throw new Error("Berkas JSON cadangan tidak valid.");
    }
    mutate(function (s) {
      Object.keys(defaultState()).forEach(function (k) {
        if (payload[k] !== undefined) s[k] = payload[k];
      });
    }, "Impor Backup", "Memulihkan seluruh data aplikasi dari file cadangan JSON.");
    if (Array.isArray(parsed.agendas)) {
      try { localStorage.setItem(AGENDA_KEY, JSON.stringify(parsed.agendas)); } catch (e) {}
    }
  }

  global.SimStore = {
    CP_BANK: CP_BANK,
    ACCENT_OPTIONS: ACCENT_OPTIONS,
    SCHOOL_KEY: SCHOOL_KEY,
    SCHOOL_LOGO_KEY: SCHOOL_LOGO_KEY,
    PHOTO_KEY: PHOTO_KEY,
    AGENDA_KEY: AGENDA_KEY,
    PORTAL_KEY: PORTAL_KEY,
    CBT_LAUNCH_KEY: CBT_LAUNCH_KEY,
    CBT_RESULTS_KEY: CBT_RESULTS_KEY,
    todayIso: todayIso,
    esc: esc,
    uid: uid,
    getState: getState,
    mutate: mutate,
    subscribe: subscribe,
    getActiveRole: getActiveRole,
    computeRawFinal: computeRawFinal,
    computeWeightedFinal: computeWeightedFinal,
    syncStudentsToModules: syncStudentsToModules,
    updateStudentCascade: updateStudentCascade,
    updateStaffCascade: updateStaffCascade,
    parseStudentRows: parseStudentRows,
    parseStudentsCsv: parseStudentsCsv,
    sampleStudentCsvTemplate: sampleStudentCsvTemplate,
    countMalformedStudents: countMalformedStudents,
    fixMalformedStudentsCascade: fixMalformedStudentsCascade,
    parseStaffRows: parseStaffRows,
    parseStaffCsv: parseStaffCsv,
    sampleStaffCsvTemplate: sampleStaffCsvTemplate,
    activeWakaDays: activeWakaDays,
    bellSlotsForPreset: bellSlotsForPreset,
    bellSlotsForDay: bellSlotsForDay,
    maxPeriodsForDay: maxPeriodsForDay,
    timeRangeForWakaEntry: timeRangeForWakaEntry,
    detectScheduleConflicts: detectScheduleConflicts,
    conflictsForCandidate: conflictsForCandidate,
    solveWakaTimetable: solveWakaTimetable,
    buildJtmSummaries: buildJtmSummaries,
    findFreeTeachersForSlot: findFreeTeachersForSlot,
    parseWakaScheduleRows: parseWakaScheduleRows,
    parseWakaScheduleCsv: parseWakaScheduleCsv,
    sampleWakaCsvTemplate: sampleWakaCsvTemplate,
    readXlsxRowsFromArrayBuffer: readXlsxRowsFromArrayBuffer,
    buildWakaXlsxBytes: buildWakaXlsxBytes,
    exportWakaXlsx: exportWakaXlsx,
    computeDataHealth: computeDataHealth,
    computeAccreditation8Snp: computeAccreditation8Snp,
    formatRupiah: formatRupiah,
    terbilang: terbilang,
    buildQrMatrixSvg: buildQrMatrixSvg,
    openPrintReport: openPrintReport,
    exportWordDoc: exportWordDoc,
    exportCsv: exportCsv,
    downloadBlob: downloadBlob,
    encryptTextAesGcm: encryptTextAesGcm,
    decryptTextAesGcm: decryptTextAesGcm,
    loadDemoSample: loadDemoSample,
    exportAllJson: exportAllJson,
    importAllJson: importAllJson,
    safeParse: safeParse
  };
})(window);
