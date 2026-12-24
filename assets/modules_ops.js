(function (global) {
  "use strict";

  function getStore() { return global.SimStore; }
  function ico(n, s) { return global.SimIcons ? global.SimIcons.get(n, s || 16) : ""; }

  var SEVEN_HABITS = [
    "Bangun Pagi",
    "Beribadah",
    "Berolahraga",
    "Makan Sehat & Bergizi",
    "Gemar Belajar",
    "Bermasyarakat",
    "Tidur Cepat"
  ];

  var OpsModules = {};

  // =========================================================================
  // 6. JURNAL 7 KEBIASAAN, E-POIN BK, WALI KELAS, E-RAPOR & JURNAL MENGAJAR
  // =========================================================================
  OpsModules.habits_wali = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var sub = ctx.subTab || "habits";
    var dateIso = ctx.habDate || S.todayIso();

    var html = '<div class="ws-subtabs">' +
      '<button type="button" class="ws-subtab ' + (sub === "habits" ? "is-active" : "") + '" data-sub="habits">7 Kebiasaan Anak Hebat</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "wali" ? "is-active" : "") + '" data-sub="wali">Wali Kelas &amp; Narasi e-Rapor</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "bk" ? "is-active" : "") + '" data-sub="bk">E-Poin BK &amp; Surat Ortu</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "jurnal" ? "is-active" : "") + '" data-sub="jurnal">Jurnal Mengajar Harian (SKP)</button>' +
      '</div>';

    if (sub === "wali") {
      var rows = st.students.map(function (stu) {
        var grd = st.grades.find(function (g) { return g.studentId === stu.id; });
        var score = grd ? S.computeWeightedFinal(grd) : 0;
        var att = st.attendance.filter(function (a) { return a.studentId === stu.id; });
        var attPct = att.length ? Math.round((att.filter(function (a) { return a.status === "H" || a.status === "T"; }).length * 100) / att.length) : 100;
        var hab = st.habits.filter(function (h) { return h.studentId === stu.id; });
        var habPct = hab.length ? Math.round((hab[0].done.length * 100) / 7) : 0;
        var warn = (attPct < 85 || (grd && score < st.kktpThreshold));
        var narasi = stu.name + " menunjukkan capaian kompetensi " + (score >= 88 ? "sangat baik" : score >= st.kktpThreshold ? "baik dan tuntas" : "perlu bimbingan lanjutan") +
          " (nilai akhir " + score + ") dengan kehadiran " + attPct + "% serta pembiasaan karakter " + habPct + "%.";
        return { stu: stu, score: score, attPct: attPct, habPct: habPct, warn: warn, narasi: narasi };
      }).sort(function (a, b) { return b.score - a.score; });

      html += '<div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:12px;">' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintLeger">' + ico("printer", 14) + ' Cetak Leger &amp; Deskripsi e-Rapor PDF</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnCsvErapor">Ekspor Deskripsi e-Rapor CSV</button>' +
        '</div>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Peringkat &amp; Siswa</th><th>Nilai</th><th>Hadir</th><th>7 Kebiasaan</th><th>Status Early Warning</th><th>Draf Narasi e-Rapor</th><th>Aksi</th></tr></thead><tbody>' +
        (rows.length ? rows.map(function (r, idx) {
          return '<tr><td>#' + (idx + 1) + ' <strong>' + S.esc(r.stu.name) + '</strong><br><small>' + S.esc(r.stu.className) + '</small></td>' +
            '<td><strong>' + r.score + '</strong></td><td>' + r.attPct + '%</td><td>' + r.habPct + '%</td>' +
            '<td><span class="badge ' + (r.warn ? "badge-danger" : "badge-ok") + '">' + (r.warn ? "Perlu Pantauan" : "Aman") + '</span></td>' +
            '<td style="font-size:0.78em;max-width:260px;">' + S.esc(r.narasi) + '</td>' +
            '<td><button type="button" class="btn-outline btn-sm" data-wa-progress="' + S.esc(r.stu.id) + '">' + ico("message", 13) + ' WA Ortu</button></td></tr>';
        }).join("") : '<tr><td colspan="7" style="text-align:center;padding:16px;">Belum ada siswa.</td></tr>') +
        '</tbody></table></div>';
    } else if (sub === "bk") {
      var bkByStu = {};
      st.bkPoints.forEach(function (p) {
        var k = p.studentName + "|" + p.className;
        if (!bkByStu[k]) bkByStu[k] = { name: p.studentName, cls: p.className, pos: 0, neg: 0 };
        if (p.type === "PRESTASI") bkByStu[k].pos += Number(p.points || 0);
        else bkByStu[k].neg += Number(p.points || 0);
      });
      html += '<div class="grid-2" style="margin-bottom:14px;">' +
        '<form id="bkForm" class="panel-card"><h4>Catat E-Poin BK (Prestasi &amp; Pelanggaran)</h4>' +
        '<div class="grid-2">' +
        '<div class="field-group"><label class="field-label">Siswa</label><select id="bkStu" class="select">' +
        st.students.map(function (stu) { return '<option value="' + S.esc(stu.id) + '">' + S.esc(stu.name + " (" + stu.className + ")") + '</option>'; }).join("") +
        '</select></div>' +
        '<div class="field-group"><label class="field-label">Jenis</label><select id="bkType" class="select"><option value="PRESTASI">Prestasi (+)</option><option value="PELANGGARAN">Pelanggaran (-)</option></select></div>' +
        '<div class="field-group"><label class="field-label">Poin</label><input id="bkPts" type="number" class="input" value="15" min="1" max="100" /></div>' +
        '<div class="field-group"><label class="field-label">Kategori</label><input id="bkCat" class="input" value="Kedisiplinan / Akademik" /></div>' +
        '</div>' +
        '<div class="field-group"><label class="field-label">Keterangan</label><input id="bkDesc" class="input" required placeholder="Uraian prestasi atau kejadian..." /></div>' +
        '<button type="submit" class="btn-primary btn-sm">' + ico("plus", 14) + ' Simpan Poin BK</button></form>' +
        '<div class="panel-card"><h4>Rekap Ambang Peringatan</h4>' +
        (Object.keys(bkByStu).length ? Object.keys(bkByStu).map(function (k) {
          var v = bkByStu[k];
          var lvl = v.neg >= 75 ? "Panggilan Ortu" : v.neg >= 50 ? "Peringatan SP-1" : v.neg >= 25 ? "Pembinaan Wali" : "Baik / Aman";
          return '<div class="sub-card" style="margin-bottom:8px;display:flex;justify-content:space-between;align-items:center;gap:8px;">' +
            '<div><strong>' + S.esc(v.name) + '</strong> (' + S.esc(v.cls) + ')<br><small>+' + v.pos + ' / -' + v.neg + ' • <b>' + lvl + '</b></small></div>' +
            (v.neg >= 25 ? '<button type="button" class="btn-outline btn-sm" data-print-sp="' + S.esc(v.name) + '">Surat Panggilan PDF</button>' : "") +
            '</div>';
        }).join("") : '<div class="sub-card">Belum ada catatan poin BK.</div>') +
        '</div></div>';
    } else if (sub === "jurnal") {
      html += '<form id="jurnalForm" class="sub-card" style="margin-bottom:12px;">' +
        '<h4>Jurnal Mengajar Harian Guru (Terhubung ke SKP &amp; Supervisi)</h4>' +
        '<div class="grid-3">' +
        '<div class="field-group"><label class="field-label">Tanggal</label><input id="jDate" type="date" class="input" value="' + S.todayIso() + '" /></div>' +
        '<div class="field-group"><label class="field-label">Kelas &amp; Jam Ke-</label><input id="jCls" class="input" value="VII-A (Jam 1-2)" /></div>' +
        '<div class="field-group"><label class="field-label">Mata Pelajaran</label><input id="jSubj" class="input" value="' + S.esc(st.school.defaultSubject || "IPA") + '" /></div>' +
        '</div>' +
        '<div class="field-group"><label class="field-label">Materi &amp; TP yang Diajarkan</label><input id="jTopic" class="input" required placeholder="Contoh: Ekosistem & Interaksi Makhluk Hidup" /></div>' +
        '<div class="field-group"><label class="field-label">Catatan Kendala &amp; Refleksi Kelas</label><textarea id="jNote" class="textarea" rows="2"></textarea></div>' +
        '<div style="display:flex;gap:8px;flex-wrap:wrap;">' +
        '<button type="submit" class="btn-primary btn-sm">' + ico("plus", 14) + ' Simpan Jurnal</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintJurnal">' + ico("printer", 14) + ' Cetak Laporan Kinerja Jurnal PDF</button>' +
        '</div></form>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Tanggal</th><th>Kelas</th><th>Mapel &amp; Materi</th><th>Refleksi</th><th>Aksi</th></tr></thead><tbody>' +
        (st.journals.length ? st.journals.map(function (j) {
          return '<tr><td>' + S.esc(j.date) + '</td><td>' + S.esc(j.className) + '</td><td><strong>' + S.esc(j.subject) + '</strong><br>' + S.esc(j.topic) + '</td><td>' + S.esc(j.note || "-") + '</td>' +
            '<td><button type="button" class="btn-danger btn-sm" data-del-jrn="' + S.esc(j.id) + '">Hapus</button></td></tr>';
        }).join("") : '<tr><td colspan="5" style="text-align:center;padding:16px;">Belum ada jurnal mengajar.</td></tr>') +
        '</tbody></table></div>';
    } else {
      html += '<div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;margin-bottom:12px;">' +
        '<input type="date" id="habDatePick" class="input" style="width:170px;" value="' + S.esc(dateIso) + '" />' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintHabits">' + ico("printer", 14) + ' Cetak Rekap 7 Kebiasaan PDF</button>' +
        '</div>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Siswa</th>' +
        SEVEN_HABITS.map(function (h, i) { return '<th title="' + S.esc(h) + '">' + (i + 1) + '. ' + S.esc(h.split(" ")[0]) + '</th>'; }).join("") +
        '<th>%</th></tr></thead><tbody>' +
        (st.students.length ? st.students.map(function (stu) {
          var rec = st.habits.find(function (h) { return h.studentId === stu.id && h.date === dateIso; });
          var done = rec ? rec.done : [];
          var pct = Math.round((done.length / 7) * 100);
          var boxes = SEVEN_HABITS.map(function (_, idx) {
            var chk = done.indexOf(idx) >= 0;
            return '<td style="text-align:center;"><input type="checkbox" data-hab-stu="' + S.esc(stu.id) + '" data-hab-idx="' + idx + '" ' + (chk ? "checked" : "") + ' /></td>';
          }).join("");
          return '<tr><td><strong>' + S.esc(stu.name) + '</strong><br><small>' + S.esc(stu.className) + '</small></td>' + boxes + '<td><strong>' + pct + '%</strong></td></tr>';
        }).join("") : '<tr><td colspan="9" style="text-align:center;padding:16px;">Belum ada siswa.</td></tr>') +
        '</tbody></table></div>';
    }

    root.innerHTML = html;

    root.querySelectorAll("[data-sub]").forEach(function (b) {
      b.addEventListener("click", function () { ctx.setSubTab(b.getAttribute("data-sub")); });
    });
    var habPick = root.querySelector("#habDatePick");
    if (habPick) habPick.addEventListener("change", function () { ctx.habDate = habPick.value; ctx.render(); });

    root.querySelectorAll("[data-hab-stu]").forEach(function (cb) {
      cb.addEventListener("change", function () {
        var stuId = cb.getAttribute("data-hab-stu");
        var idx = Number(cb.getAttribute("data-hab-idx"));
        var stu = st.students.find(function (x) { return x.id === stuId; });
        if (!stu) return;
        S.mutate(function (s) {
          var rec = s.habits.find(function (h) { return h.studentId === stuId && h.date === dateIso; });
          if (!rec) {
            rec = { id: S.uid("hbt"), date: dateIso, studentId: stu.id, name: stu.name, className: stu.className, done: [] };
            s.habits.push(rec);
          }
          if (cb.checked && rec.done.indexOf(idx) < 0) rec.done.push(idx);
          if (!cb.checked) rec.done = rec.done.filter(function (x) { return x !== idx; });
        });
      });
    });

    var btnPrintHab = root.querySelector("#btnPrintHabits");
    if (btnPrintHab) btnPrintHab.addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>Nama</th><th>Kelas</th><th>Kebiasaan Tercapai</th><th>%</th></tr></thead><tbody>' +
        st.students.map(function (stu) {
          var rec = st.habits.find(function (h) { return h.studentId === stu.id && h.date === dateIso; });
          var d = rec ? rec.done.length : 0;
          return '<tr><td>' + S.esc(stu.name) + '</td><td>' + S.esc(stu.className) + '</td><td>' + d + ' / 7</td><td>' + Math.round((d / 7) * 100) + '%</td></tr>';
        }).join("") + '</tbody></table>';
      S.openPrintReport({ title: "Jurnal 7 Kebiasaan Anak Indonesia Hebat (" + dateIso + ")", docType: "KOKURIKULER KARAKTER", bodyHtml: tbl });
    });

    root.querySelectorAll("[data-wa-progress]").forEach(function (b) {
      b.addEventListener("click", function () {
        var stu = st.students.find(function (x) { return x.id === b.getAttribute("data-wa-progress"); });
        if (!stu) return;
        var grd = st.grades.find(function (g) { return g.studentId === stu.id; });
        var score = grd ? S.computeWeightedFinal(grd) : 0;
        var msg = "Kartu Kemajuan Siswa — " + (st.school.schoolName || "SIM Sekolah") + "\nNama: " + stu.name + " (" + stu.className + ")\nRata-rata Nilai: " + score + "\nTerima kasih atas pendampingan Bapak/Ibu di rumah.";
        var phone = (stu.parentPhone || "").replace(/\D/g, "").replace(/^0/, "62");
        window.open("https://wa.me/" + (phone || "628315882350") + "?text=" + encodeURIComponent(msg), "_blank");
      });
    });

    var btnLeger = root.querySelector("#btnPrintLeger");
    if (btnLeger) btnLeger.addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>Rank</th><th>Nama</th><th>Kelas</th><th>Nilai Akhir</th><th>Status</th></tr></thead><tbody>' +
        st.students.map(function (stu) {
          var g = st.grades.find(function (x) { return x.studentId === stu.id; });
          return { n: stu.name, c: stu.className, s: g ? S.computeWeightedFinal(g) : 0 };
        }).sort(function (a, b) { return b.s - a.s; }).map(function (r, i) {
          return '<tr><td>' + (i + 1) + '</td><td>' + S.esc(r.n) + '</td><td>' + S.esc(r.c) + '</td><td><strong>' + r.s + '</strong></td><td>' + (r.s >= st.kktpThreshold ? "Tuntas" : "Perlu Pendampingan") + '</td></tr>';
        }).join("") + '</tbody></table>';
      S.openPrintReport({ title: "Leger Kelas & Capaian e-Rapor", docType: "WALI KELAS", bodyHtml: tbl });
    });

    var btnCsvEr = root.querySelector("#btnCsvErapor");
    if (btnCsvEr) btnCsvEr.addEventListener("click", function () {
      S.exportCsv("draf_erapor.csv", ["NIS", "Nama", "Kelas", "NilaiAkhir", "DeskripsiKompetensi"], st.students.map(function (stu) {
        var g = st.grades.find(function (x) { return x.studentId === stu.id; });
        var sc = g ? S.computeWeightedFinal(g) : 0;
        return [stu.nis, stu.name, stu.className, sc, stu.name + " mencapai nilai akhir " + sc + " (" + (sc >= st.kktpThreshold ? "Tuntas KKTP" : "Perlu Bimbingan") + ")."];
      }));
    });

    var bkForm = root.querySelector("#bkForm");
    if (bkForm) bkForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var stu = st.students.find(function (x) { return x.id === root.querySelector("#bkStu").value; });
      if (!stu) return;
      S.mutate(function (s) {
        s.bkPoints.unshift({
          id: S.uid("bk"), studentId: stu.id, studentName: stu.name, className: stu.className,
          type: root.querySelector("#bkType").value, points: Number(root.querySelector("#bkPts").value) || 10,
          category: root.querySelector("#bkCat").value.trim(), desc: root.querySelector("#bkDesc").value.trim(), date: S.todayIso()
        });
      }, "Catat E-Poin BK", stu.name);
    });

    root.querySelectorAll("[data-print-sp]").forEach(function (b) {
      b.addEventListener("click", function () {
        var nm = b.getAttribute("data-print-sp");
        S.openPrintReport({
          title: "Surat Panggilan Orang Tua / Wali Peserta Didik",
          docType: "LAYANAN BK",
          qrPayload: "SIMSEKOLAH|BK:" + nm + "|TGL:" + S.todayIso(),
          bodyHtml: '<p>Dengan hormat, kami mengundang Orang Tua/Wali dari ananda <strong>' + S.esc(nm) + '</strong> untuk hadir berkonsultasi bersama Wali Kelas &amp; Guru BK terkait pembinaan kedisiplinan dan perkembangan belajar peserta didik.</p>'
        });
      });
    });

    var jForm = root.querySelector("#jurnalForm");
    if (jForm) jForm.addEventListener("submit", function (e) {
      e.preventDefault();
      S.mutate(function (s) {
        s.journals.unshift({
          id: S.uid("jrn"), date: root.querySelector("#jDate").value,
          className: root.querySelector("#jCls").value.trim(), subject: root.querySelector("#jSubj").value.trim(),
          topic: root.querySelector("#jTopic").value.trim(), note: root.querySelector("#jNote").value.trim()
        });
      }, "Tambah Jurnal Mengajar");
    });

    root.querySelectorAll("[data-del-jrn]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-jrn");
        S.mutate(function (s) { s.journals = s.journals.filter(function (x) { return x.id !== id; }); });
      });
    });

    var btnPJ = root.querySelector("#btnPrintJurnal");
    if (btnPJ) btnPJ.addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>Tanggal</th><th>Kelas</th><th>Mapel</th><th>Materi</th><th>Refleksi</th></tr></thead><tbody>' +
        st.journals.map(function (j) { return '<tr><td>' + S.esc(j.date) + '</td><td>' + S.esc(j.className) + '</td><td>' + S.esc(j.subject) + '</td><td>' + S.esc(j.topic) + '</td><td>' + S.esc(j.note) + '</td></tr>'; }).join("") + '</tbody></table>';
      S.openPrintReport({ title: "Laporan Kinerja Jurnal Mengajar Harian (SKP)", docType: "ADMINISTRASI HARIAN", bodyHtml: tbl });
    });
  };

  // =========================================================================
  // 7. WAKA AKADEMIK: BEL SEKOLAH, JADWAL ANTI-BENTROK 3-ARAH, AUTO-SOLVER & JTM
  // =========================================================================
  OpsModules.waka = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var conflicts = S.detectScheduleConflicts(st.wakaSchedule);
    var jtmByTeacher = {};
    st.wakaSchedule.forEach(function (w) { jtmByTeacher[w.teacher] = (jtmByTeacher[w.teacher] || 0) + Number(w.jp || 2); });

    var html = '<div class="grid-2" style="margin-bottom:14px;">' +
      '<form id="wakaBellForm" class="panel-card"><h4>Pengaturan Bel Sekolah (Normal / Jumat / Ramadan)</h4>' +
      '<div class="grid-3">' +
      '<div class="field-group"><label class="field-label">Preset Mode</label><select id="wbMode" class="select">' +
      ["Normal", "Khusus Jumat", "Mode Ramadan"].map(function (m) { return '<option ' + (st.wakaBell.mode === m ? "selected" : "") + '>' + m + '</option>'; }).join("") +
      '</select></div>' +
      '<div class="field-group"><label class="field-label">Jam Mulai</label><input id="wbStart" class="input" value="' + S.esc(st.wakaBell.startHm) + '" /></div>' +
      '<div class="field-group"><label class="field-label">Menit / JP</label><input id="wbJp" type="number" class="input" value="' + st.wakaBell.jpMinutes + '" /></div>' +
      '</div><button type="submit" class="btn-outline btn-sm">Simpan Pengaturan Bel</button></form>' +
      '<form id="wakaForm" class="panel-card"><h4>Tambah Slot Jadwal Anti-Bentrok 3-Arah (Guru • Kelas • Ruang)</h4>' +
      '<div class="grid-3">' +
      '<div class="field-group"><label class="field-label">Hari</label><select id="wkDay" class="select"><option>Senin</option><option>Selasa</option><option>Rabu</option><option>Kamis</option><option>Jumat</option><option>Sabtu</option></select></div>' +
      '<div class="field-group"><label class="field-label">JP Ke-</label><input id="wkPeriod" type="number" class="input" value="1" min="1" max="10" /></div>' +
      '<div class="field-group"><label class="field-label">Jumlah JP</label><input id="wkJp" type="number" class="input" value="2" min="1" max="4" /></div>' +
      '<div class="field-group"><label class="field-label">Guru</label><input id="wkTeacher" class="input" value="' + S.esc(st.school.teacherName || "Ilyas, S.Pd.") + '" required /></div>' +
      '<div class="field-group"><label class="field-label">Mapel</label><input id="wkSubj" class="input" value="' + S.esc(st.school.defaultSubject || "IPA") + '" required /></div>' +
      '<div class="field-group"><label class="field-label">Kelas &amp; Ruang</label><input id="wkClass" class="input" value="VII-A" required /></div>' +
      '</div>' +
      '<div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">' +
      '<input id="wkRoom" class="input" style="width:140px;" value="R. VII-A" placeholder="Ruang / Lab" />' +
      '<button type="submit" class="btn-primary btn-sm">' + ico("plus", 14) + ' Cek Bentrok &amp; Tambah</button>' +
      '<button type="button" class="btn-outline btn-sm" id="btnPrintSkJtm">' + ico("printer", 14) + ' Cetak SK JTM PDF</button>' +
      '<button type="button" class="btn-outline btn-sm" id="btnSubFinder">Cari Guru Pengganti Kosong</button>' +
      '</div></form></div>' +
      (conflicts.length ? '<div class="sub-card" style="border-color:var(--danger);margin-bottom:12px;"><strong>Peringatan Bentrok Jadwal (' + conflicts.length + '):</strong><br>' + conflicts.map(function (c) { return "• " + S.esc(c); }).join("<br>") + '</div>' : '<div class="sub-card" style="margin-bottom:12px;color:var(--ok);font-weight:700;">Status Jadwal: 0 Bentrok (Guru, Kelas &amp; Ruang Aman).</div>') +
      '<div class="grid-2">' +
      '<div class="table-wrap"><table class="data-table"><thead><tr><th>Hari / JP</th><th>Guru</th><th>Mapel &amp; Kelas</th><th>Ruang</th><th>Aksi</th></tr></thead><tbody>' +
      st.wakaSchedule.map(function (w) {
        return '<tr><td><strong>' + S.esc(w.day) + '</strong> JP ' + w.period + ' (' + w.jp + ' JP)</td><td>' + S.esc(w.teacher) + '</td><td>' + S.esc(w.subject + " • " + w.className) + '</td><td>' + S.esc(w.room) + '</td>' +
          '<td><button type="button" class="btn-danger btn-sm" data-del-wk="' + S.esc(w.id) + '">Hapus</button></td></tr>';
      }).join("") + '</tbody></table></div>' +
      '<div class="panel-card"><h4>Validasi Beban JTM Guru (Target 24–40 JP)</h4>' +
      Object.keys(jtmByTeacher).map(function (t) {
        var jp = jtmByTeacher[t];
        var cls = jp >= 24 && jp <= 40 ? "badge-ok" : jp > 40 ? "badge-danger" : "badge-warn";
        return '<div class="sub-card" style="margin-bottom:6px;display:flex;justify-content:space-between;align-items:center;"><span><strong>' + S.esc(t) + '</strong></span><span class="badge ' + cls + '">' + jp + ' JP/minggu</span></div>';
      }).join("") +
      '</div></div>';

    root.innerHTML = html;

    root.querySelector("#wakaBellForm").addEventListener("submit", function (e) {
      e.preventDefault();
      S.mutate(function (s) {
        s.wakaBell.mode = root.querySelector("#wbMode").value;
        s.wakaBell.startHm = root.querySelector("#wbStart").value.trim();
        s.wakaBell.jpMinutes = Number(root.querySelector("#wbJp").value) || 40;
      }, "Atur Bel Sekolah", root.querySelector("#wbMode").value);
    });

    root.querySelector("#wakaForm").addEventListener("submit", function (e) {
      e.preventDefault();
      var item = {
        id: S.uid("wk"),
        day: root.querySelector("#wkDay").value,
        period: Number(root.querySelector("#wkPeriod").value) || 1,
        jp: Number(root.querySelector("#wkJp").value) || 2,
        teacher: root.querySelector("#wkTeacher").value.trim(),
        subject: root.querySelector("#wkSubj").value.trim(),
        className: root.querySelector("#wkClass").value.trim(),
        room: root.querySelector("#wkRoom").value.trim()
      };
      var testList = st.wakaSchedule.concat([item]);
      var testConf = S.detectScheduleConflicts(testList);
      if (testConf.length > conflicts.length) {
        alert("BENTROK TERDETEKSI:\n" + testConf[testConf.length - 1] + "\nPilih slot jam/ruang lain.");
        return;
      }
      S.mutate(function (s) { s.wakaSchedule.push(item); }, "Tambah Jadwal Waka", item.day + " JP " + item.period + " - " + item.teacher);
    });

    root.querySelectorAll("[data-del-wk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-wk");
        S.mutate(function (s) { s.wakaSchedule = s.wakaSchedule.filter(function (x) { return x.id !== id; }); });
      });
    });

    root.querySelector("#btnSubFinder").addEventListener("click", function () {
      var day = root.querySelector("#wkDay").value;
      var per = Number(root.querySelector("#wkPeriod").value) || 1;
      var busy = st.wakaSchedule.filter(function (w) { return w.day === day && Number(w.period) === per; }).map(function (w) { return w.teacher.toLowerCase(); });
      var free = st.staff.filter(function (x) { return busy.indexOf(x.name.toLowerCase()) < 0; });
      alert("Guru kosong pada " + day + " JP " + per + ":\n" + (free.length ? free.map(function (f) { return "• " + f.name + " (" + f.role + ")"; }).join("\n") : "Tidak ada guru tercatat kosong di Direktori GTK."));
    });

    root.querySelector("#btnPrintSkJtm").addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>Hari</th><th>JP</th><th>Guru</th><th>Mapel</th><th>Kelas</th><th>Ruang</th></tr></thead><tbody>' +
        st.wakaSchedule.map(function (w) { return '<tr><td>' + S.esc(w.day) + '</td><td>' + w.period + ' (' + w.jp + ' JP)</td><td>' + S.esc(w.teacher) + '</td><td>' + S.esc(w.subject) + '</td><td>' + S.esc(w.className) + '</td><td>' + S.esc(w.room) + '</td></tr>'; }).join("") + '</tbody></table>';
      S.openPrintReport({ title: "SK Pembagian Tugas Mengajar & Jadwal Induk", docType: "WAKA AKADEMIK", bodyHtml: tbl });
    });
  };

  // =========================================================================
  // 8. DIREKTORI GTK, SURAT RESMI & E-DISPOSISI, KAS BOS & SARPRAS (TU)
  // =========================================================================
  OpsModules.tu_ops = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var sub = ctx.subTab || "gtk";

    var html = '<div class="ws-subtabs">' +
      '<button type="button" class="ws-subtab ' + (sub === "gtk" ? "is-active" : "") + '" data-sub="gtk">Direktori GTK &amp; Tendik</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "surat" ? "is-active" : "") + '" data-sub="surat">E-Disposisi &amp; Surat Resmi</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "bos" ? "is-active" : "") + '" data-sub="bos">Keuangan Kas BOS &amp; Kuitansi</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "sarpras" ? "is-active" : "") + '" data-sub="sarpras">Sarpras &amp; Inventaris</button>' +
      '</div>';

    if (sub === "surat") {
      var romans = ["I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"];
      var mIdx = new Date().getMonth();
      var nextNo = String(st.outgoingMailSeq || 1).padStart(3, "0") + "/421.3/" + (st.school.npsn || "SIM") + "/" + romans[mIdx] + "/" + new Date().getFullYear();
      html += '<div class="grid-2" style="margin-bottom:14px;">' +
        '<div class="panel-card"><h4>Generator Nomor Surat Keluar &amp; 4 Template PDF</h4>' +
        '<div class="sub-card" style="margin:8px 0;font-family:var(--font-mono);font-weight:800;color:var(--accent);">' + S.esc(nextNo) + '</div>' +
        '<div style="display:flex;flex-wrap:wrap;gap:6px;">' +
        '<button type="button" class="btn-primary btn-sm" id="btnNextMailNo">Ambil &amp; Naikkan Nomor</button>' +
        '<button type="button" class="btn-outline btn-sm" data-tpl-surat="SK Tugas Kepanitiaan">Cetak SK Tugas PDF</button>' +
        '<button type="button" class="btn-outline btn-sm" data-tpl-surat="Surat Izin Kegiatan Siswa">Surat Izin Kegiatan PDF</button>' +
        '<button type="button" class="btn-outline btn-sm" data-tpl-surat="Surat Keterangan Siswa Aktif">Ket. Aktif PDF</button>' +
        '</div></div>' +
        '<form id="dispForm" class="panel-card"><h4>Input Surat Masuk &amp; E-Disposisi</h4>' +
        '<div class="grid-2"><input id="dMailNo" class="input" placeholder="No. Surat Masuk" /><input id="dSender" class="input" placeholder="Pengirim / Dinas" /></div>' +
        '<div class="grid-2" style="margin-top:8px;"><input id="dSubj" class="input" required placeholder="Perihal Surat" /><input id="dTarget" class="input" value="Waka Kurikulum" placeholder="Tujuan Disposisi" /></div>' +
        '<button type="submit" class="btn-primary btn-sm" style="margin-top:8px;">Simpan Disposisi</button></form></div>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>No. Surat</th><th>Perihal &amp; Pengirim</th><th>Tujuan</th><th>Status</th><th>Aksi</th></tr></thead><tbody>' +
        (st.dispositions.length ? st.dispositions.map(function (d) {
          return '<tr><td>' + S.esc(d.mailNumber) + '</td><td><strong>' + S.esc(d.subject) + '</strong><br><small>' + S.esc(d.sender) + '</small></td><td>' + S.esc(d.target) + '</td>' +
            '<td><span class="badge">' + S.esc(d.status) + '</span></td>' +
            '<td><button type="button" class="btn-outline btn-sm" data-adv-disp="' + S.esc(d.id) + '">Lanjut Status</button></td></tr>';
        }).join("") : '<tr><td colspan="5" style="text-align:center;padding:16px;">Belum ada agenda surat disposisi.</td></tr>') +
        '</tbody></table></div>';
    } else if (sub === "bos") {
      var masuk = st.financeEntries.filter(function (f) { return f.type === "MASUK"; }).reduce(function (a, b) { return a + Number(b.amount || 0); }, 0);
      var keluar = st.financeEntries.filter(function (f) { return f.type === "KELUAR"; }).reduce(function (a, b) { return a + Number(b.amount || 0); }, 0);
      html += '<div class="grid-kpi">' +
        '<div class="kpi-box"><div class="kpi-label">Total Pemasukan</div><div class="kpi-val">' + S.formatRupiah(masuk) + '</div></div>' +
        '<div class="kpi-box"><div class="kpi-label">Total Pengeluaran</div><div class="kpi-val">' + S.formatRupiah(keluar) + '</div></div>' +
        '<div class="kpi-box"><div class="kpi-label">Saldo Kas BOS/Komite</div><div class="kpi-val">' + S.formatRupiah(masuk - keluar) + '</div></div>' +
        '</div>' +
        '<form id="finForm" class="sub-card" style="margin-bottom:12px;"><h4>Catat Transaksi BKU &amp; Cetak Kuitansi Terbilang</h4>' +
        '<div class="grid-3">' +
        '<select id="fType" class="select"><option value="MASUK">Pemasukan (+)</option><option value="KELUAR">Pengeluaran (-)</option></select>' +
        '<input id="fCat" class="input" value="Dana BOS" placeholder="Kategori" />' +
        '<input id="fAmt" type="number" class="input" required placeholder="Nominal (Rp)" min="1" />' +
        '</div><div class="grid-2" style="margin-top:8px;">' +
        '<input id="fDesc" class="input" required placeholder="Uraian transaksi..." />' +
        '<input id="fParty" class="input" placeholder="Penyetor / Penerima" />' +
        '</div><div style="display:flex;gap:8px;margin-top:8px;flex-wrap:wrap;">' +
        '<button type="submit" class="btn-primary btn-sm">Simpan Transaksi</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintBku">' + ico("printer", 14) + ' Cetak Laporan BKU PDF</button>' +
        '</div></form>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Tanggal</th><th>Uraian &amp; Pihak</th><th>Nominal</th><th>Aksi</th></tr></thead><tbody>' +
        st.financeEntries.map(function (f) {
          return '<tr><td>' + S.esc(f.date) + '</td><td><strong>' + S.esc(f.desc) + '</strong><br><small>' + S.esc(f.category + " • " + (f.party || "-")) + '</small></td>' +
            '<td style="font-weight:700;color:' + (f.type === "MASUK" ? "var(--ok)" : "var(--danger)") + '">' + (f.type === "MASUK" ? "+ " : "- ") + S.formatRupiah(f.amount) + '</td>' +
            '<td><button type="button" class="btn-outline btn-sm" data-kuitansi="' + S.esc(f.id) + '">Kuitansi PDF</button></td></tr>';
        }).join("") + '</tbody></table></div>';
    } else if (sub === "sarpras") {
      html += '<form id="sarForm" class="sub-card" style="margin-bottom:12px;"><h4>Inventaris Sarana &amp; Prasarana Sekolah</h4>' +
        '<div class="grid-3">' +
        '<input id="srName" class="input" required placeholder="Nama Barang / Ruang" />' +
        '<input id="srQty" type="number" class="input" value="1" min="1" />' +
        '<select id="srCond" class="select"><option>Baik</option><option>Rusak Ringan</option><option>Rusak Berat</option></select>' +
        '</div><div style="display:flex;gap:8px;margin-top:8px;">' +
        '<button type="submit" class="btn-primary btn-sm">Tambah Inventaris</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintSarpras">Cetak Laporan Sarpras PDF</button>' +
        '</div></form>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Barang / Aset</th><th>Jumlah</th><th>Kondisi</th><th>Aksi</th></tr></thead><tbody>' +
        (st.sarpras.length ? st.sarpras.map(function (sr) {
          return '<tr><td><strong>' + S.esc(sr.name) + '</strong></td><td>' + sr.qty + '</td><td>' + S.esc(sr.cond) + '</td><td><button type="button" class="btn-danger btn-sm" data-del-sr="' + S.esc(sr.id) + '">Hapus</button></td></tr>';
        }).join("") : '<tr><td colspan="4" style="text-align:center;padding:16px;">Belum ada data sarpras.</td></tr>') + '</tbody></table></div>';
    } else {
      html += '<form id="gtkForm" class="sub-card" style="margin-bottom:12px;"><h4>Direktori Guru, Wali Kelas &amp; Tendik (GTK)</h4>' +
        '<div class="grid-3">' +
        '<input id="gName" class="input" required placeholder="Nama & Gelar" />' +
        '<input id="gNip" class="input" placeholder="NIP / NUPTK" />' +
        '<select id="gRole" class="select"><option>Guru Mapel</option><option>Wali Kelas</option><option>Kepala Sekolah</option><option>TAS / Tendik</option></select>' +
        '<input id="gSubj" class="input" placeholder="Mapel / Unit" />' +
        '<input id="gWali" class="input" placeholder="Wali Kelas (mis VII-A)" />' +
        '<input id="gPhone" class="input" placeholder="No. WhatsApp" />' +
        '</div><div style="display:flex;gap:8px;margin-top:8px;flex-wrap:wrap;">' +
        '<button type="submit" class="btn-primary btn-sm">' + ico("plus", 14) + ' Simpan GTK</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnExportGtkCsv">Ekspor CSV GTK</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintGtkCards">' + ico("idCard", 14) + ' Cetak Kartu Pegawai QR PDF</button>' +
        '</div></form>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Nama &amp; NIP</th><th>Peran</th><th>Mapel / Wali</th><th>Aksi</th></tr></thead><tbody>' +
        st.staff.map(function (g) {
          return '<tr><td><strong>' + S.esc(g.name) + '</strong><br><small>NIP: ' + S.esc(g.nip || "-") + '</small></td>' +
            '<td><span class="badge">' + S.esc(g.role) + '</span></td><td>' + S.esc(g.subject || "-") + ' • Wali: ' + S.esc(g.classWali || "-") + '</td>' +
            '<td><div style="display:flex;gap:4px;flex-wrap:wrap;">' +
            '<button type="button" class="btn-outline btn-sm" data-activate-gtk="' + S.esc(g.id) + '">Jadikan Aktif</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-gtk="' + S.esc(g.id) + '">Hapus</button>' +
            '</div></td></tr>';
        }).join("") + '</tbody></table></div>';
    }

    root.innerHTML = html;

    root.querySelectorAll("[data-sub]").forEach(function (b) {
      b.addEventListener("click", function () { ctx.setSubTab(b.getAttribute("data-sub")); });
    });

    var gtkForm = root.querySelector("#gtkForm");
    if (gtkForm) gtkForm.addEventListener("submit", function (e) {
      e.preventDefault();
      S.mutate(function (s) {
        s.staff.push({
          id: S.uid("gtk"), name: root.querySelector("#gName").value.trim(), nip: root.querySelector("#gNip").value.trim(),
          role: root.querySelector("#gRole").value, subject: root.querySelector("#gSubj").value.trim(),
          classWali: root.querySelector("#gWali").value.trim(), phone: root.querySelector("#gPhone").value.trim()
        });
      }, "Tambah Data GTK");
    });

    root.querySelectorAll("[data-activate-gtk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var g = st.staff.find(function (x) { return x.id === b.getAttribute("data-activate-gtk"); });
        if (!g) return;
        S.mutate(function (s) {
          if (g.role === "Kepala Sekolah") { s.school.principalName = g.name; s.school.principalNip = g.nip || s.school.principalNip; }
          else { s.school.teacherName = g.name; s.school.teacherNip = g.nip || s.school.teacherNip; }
        }, "Aktifkan Profil GTK", g.name);
        if (global.SimAppRefreshIdentity) global.SimAppRefreshIdentity();
        alert(g.name + " ditetapkan sebagai " + (g.role === "Kepala Sekolah" ? "Kepala Sekolah" : "Guru") + " aktif di Kop Surat!");
      });
    });

    root.querySelectorAll("[data-del-gtk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-gtk");
        S.mutate(function (s) { s.staff = s.staff.filter(function (x) { return x.id !== id; }); });
      });
    });

    var btnGtkCsv = root.querySelector("#btnExportGtkCsv");
    if (btnGtkCsv) btnGtkCsv.addEventListener("click", function () {
      S.exportCsv("direktori_gtk.csv", ["Nama", "NIP", "Peran", "Mapel", "WaliKelas", "WA"], st.staff.map(function (g) { return [g.name, g.nip, g.role, g.subject, g.classWali, g.phone]; }));
    });

    var btnGtkCards = root.querySelector("#btnPrintGtkCards");
    if (btnGtkCards) btnGtkCards.addEventListener("click", function () {
      var cards = '<div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">' + st.staff.map(function (g) {
        var qr = "SIMSEKOLAH|NIP:" + (g.nip || "-") + "|NAMA:" + g.name;
        return '<div style="border:1.5px solid #1e3a8a;border-radius:10px;padding:10px;display:flex;justify-content:space-between;align-items:center;"><div><strong>' + S.esc(g.name) + '</strong><br>NIP: ' + S.esc(g.nip || "-") + '<br>' + S.esc(g.role) + '</div>' + S.buildQrMatrixSvg(qr, 56) + '</div>';
      }).join("") + '</div>';
      S.openPrintReport({ title: "Kartu Pegawai / GTK QR Code", docType: "KARTU GTK", bodyHtml: cards });
    });

    var btnMail = root.querySelector("#btnNextMailNo");
    if (btnMail) btnMail.addEventListener("click", function () {
      S.mutate(function (s) { s.outgoingMailSeq = (s.outgoingMailSeq || 1) + 1; }, "Ambil Nomor Surat Keluar");
    });

    root.querySelectorAll("[data-tpl-surat]").forEach(function (b) {
      b.addEventListener("click", function () {
        var jenis = b.getAttribute("data-tpl-surat");
        S.openPrintReport({
          title: jenis, docType: "SURAT RESMI SEKOLAH",
          qrPayload: "SIMSEKOLAH|SURAT:" + jenis + "|NPSN:" + (st.school.npsn || "-"),
          bodyHtml: '<p>Nomor: ________/421.3/' + S.esc(st.school.npsn || "SIM") + '/' + new Date().getFullYear() + '</p><p>Yang bertanda tangan di bawah ini Kepala ' + S.esc(st.school.schoolName || "Sekolah") + ' menerangkan/menugaskan hal sesuai perihal <strong>' + S.esc(jenis) + '</strong> agar dilaksanakan dengan penuh tanggung jawab.</p>'
        });
      });
    });

    var dForm = root.querySelector("#dispForm");
    if (dForm) dForm.addEventListener("submit", function (e) {
      e.preventDefault();
      S.mutate(function (s) {
        s.dispositions.unshift({
          id: S.uid("dsp"), mailNumber: root.querySelector("#dMailNo").value.trim() || "-",
          sender: root.querySelector("#dSender").value.trim() || "Eksternal",
          subject: root.querySelector("#dSubj").value.trim(), target: root.querySelector("#dTarget").value.trim(),
          status: "Baru"
        });
      }, "Catat Disposisi Surat");
    });

    root.querySelectorAll("[data-adv-disp]").forEach(function (b) {
      b.addEventListener("click", function () {
        var seq = ["Baru", "Didisposisi", "Ditindaklanjuti", "Selesai"];
        S.mutate(function (s) {
          var d = s.dispositions.find(function (x) { return x.id === b.getAttribute("data-adv-disp"); });
          if (d) d.status = seq[Math.min(seq.length - 1, seq.indexOf(d.status) + 1)];
        });
      });
    });

    var fForm = root.querySelector("#finForm");
    if (fForm) fForm.addEventListener("submit", function (e) {
      e.preventDefault();
      S.mutate(function (s) {
        s.financeEntries.unshift({
          id: S.uid("fin"), date: S.todayIso(), type: root.querySelector("#fType").value,
          category: root.querySelector("#fCat").value.trim(), amount: Number(root.querySelector("#fAmt").value) || 0,
          desc: root.querySelector("#fDesc").value.trim(), party: root.querySelector("#fParty").value.trim()
        });
      }, "Catat Transaksi Kas BOS");
    });

    root.querySelectorAll("[data-kuitansi]").forEach(function (b) {
      b.addEventListener("click", function () {
        var f = st.financeEntries.find(function (x) { return x.id === b.getAttribute("data-kuitansi"); });
        if (!f) return;
        S.openPrintReport({
          title: "Kuitansi Pembayaran Resmi", docType: "KUITANSI BOS",
          metaRows: [["Tanggal", f.date], ["Sudah Terima Dari / Untuk", f.party || "-"], ["Terbilang", S.terbilang(f.amount)]],
          bodyHtml: '<p><strong>Uraian Pembayaran:</strong> ' + S.esc(f.desc) + ' (' + S.esc(f.category) + ')</p><h3 style="margin-top:8px;">Jumlah: ' + S.formatRupiah(f.amount) + '</h3>'
        });
      });
    });

    var btnBku = root.querySelector("#btnPrintBku");
    if (btnBku) btnBku.addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>Tanggal</th><th>Jenis</th><th>Uraian</th><th>Nominal</th></tr></thead><tbody>' +
        st.financeEntries.map(function (f) { return '<tr><td>' + S.esc(f.date) + '</td><td>' + S.esc(f.type) + '</td><td>' + S.esc(f.desc) + '</td><td>' + S.formatRupiah(f.amount) + '</td></tr>'; }).join("") + '</tbody></table>';
      S.openPrintReport({ title: "Buku Kas Umum (BKU) Sekolah", docType: "KEUANGAN BOS", bodyHtml: tbl });
    });

    var srForm = root.querySelector("#sarForm");
    if (srForm) srForm.addEventListener("submit", function (e) {
      e.preventDefault();
      S.mutate(function (s) {
        s.sarpras.push({ id: S.uid("sr"), name: root.querySelector("#srName").value.trim(), qty: Number(root.querySelector("#srQty").value) || 1, cond: root.querySelector("#srCond").value });
      }, "Tambah Sarpras");
    });

    root.querySelectorAll("[data-del-sr]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-sr");
        S.mutate(function (s) { s.sarpras = s.sarpras.filter(function (x) { return x.id !== id; }); });
      });
    });

    var btnSarP = root.querySelector("#btnPrintSarpras");
    if (btnSarP) btnSarP.addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>Aset</th><th>Jumlah</th><th>Kondisi</th></tr></thead><tbody>' +
        st.sarpras.map(function (sr) { return '<tr><td>' + S.esc(sr.name) + '</td><td>' + sr.qty + '</td><td>' + S.esc(sr.cond) + '</td></tr>'; }).join("") + '</tbody></table>';
      S.openPrintReport({ title: "Laporan Inventaris Sarana Prasarana", docType: "SARPRAS", bodyHtml: tbl });
    });
  };

  // =========================================================================
  // 9. ALAT MENGAJAR KELAS (SPIN WHEEL, PEMBAGI KELOMPOK, TIMER, MINGGU EFEKTIF)
  // =========================================================================
  OpsModules.toolkit = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var sub = ctx.subTab || "wheel";
    var pool = ctx.wheelPool || st.students.map(function (s) { return s.name; });
    if (!pool.length) pool = ["Aisyah", "Bagas", "Citra", "Dimas", "Eka", "Fajar"];

    var html = '<div class="ws-subtabs">' +
      '<button type="button" class="ws-subtab ' + (sub === "wheel" ? "is-active" : "") + '" data-sub="wheel">Spin Wheel Undian Siswa</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "groups" ? "is-active" : "") + '" data-sub="groups">Pembagi Kelompok Otomatis</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "timer" ? "is-active" : "") + '" data-sub="timer">Timer Diskusi Kelas</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "minggu" ? "is-active" : "") + '" data-sub="minggu">Kalkulator Minggu Efektif &amp; JP</button>' +
      '</div>';

    if (sub === "groups") {
      html += '<div class="panel-card"><h4>Pembagi Kelompok Otomatis (Acak / Berimbang Nilai)</h4>' +
        '<div style="display:flex;gap:8px;flex-wrap:wrap;margin:10px 0;">' +
        '<input id="grpCount" type="number" class="input" style="width:140px;" value="3" min="2" max="12" />' +
        '<button type="button" class="btn-primary btn-sm" id="btnGenGroupsRand">Bagi Acak</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnGenGroupsBal">Bagi Berimbang Nilai</button>' +
        '</div><div id="grpResult" class="grid-3"></div></div>';
    } else if (sub === "timer") {
      html += '<div class="panel-card" style="max-width:460px;margin:0 auto;text-align:center;">' +
        '<h4>Timer Aktivitas Diskusi Kelas</h4>' +
        '<div id="timerDisplay" class="timer-display" style="margin:12px 0;">05:00</div>' +
        '<div style="display:flex;gap:8px;justify-content:center;flex-wrap:wrap;">' +
        '<button type="button" class="btn-outline btn-sm" data-set-t="180">3 Mnt</button>' +
        '<button type="button" class="btn-outline btn-sm" data-set-t="300">5 Mnt</button>' +
        '<button type="button" class="btn-outline btn-sm" data-set-t="600">10 Mnt</button>' +
        '<button type="button" class="btn-primary btn-sm" id="btnStartTimer">Mulai</button>' +
        '<button type="button" class="btn-danger btn-sm" id="btnStopTimer">Jeda</button>' +
        '</div></div>';
    } else if (sub === "minggu") {
      var ew = st.effectiveWeeks;
      var eff = Math.max(0, Number(ew.totalWeeks) - Number(ew.holidayWeeks));
      html += '<form id="ewForm" class="panel-card"><h4>Kalkulator Minggu Efektif &amp; Jam Pelajaran (Prota/Prosem)</h4>' +
        '<div class="grid-3">' +
        '<div class="field-group"><label class="field-label">Total Pekan dalam 1 Semester</label><input id="ewTot" type="number" class="input" value="' + ew.totalWeeks + '" /></div>' +
        '<div class="field-group"><label class="field-label">Pekan Tidak Efektif (Libur/Ujian)</label><input id="ewHol" type="number" class="input" value="' + ew.holidayWeeks + '" /></div>' +
        '<div class="field-group"><label class="field-label">JP per Minggu</label><input id="ewJp" type="number" class="input" value="' + ew.jpPerWeek + '" /></div>' +
        '</div>' +
        '<div class="grid-kpi"><div class="kpi-box"><div class="kpi-label">Pekan Efektif</div><div class="kpi-val">' + eff + ' Pekan</div></div>' +
        '<div class="kpi-box"><div class="kpi-label">Total Alokasi JP Semester</div><div class="kpi-val">' + (eff * Number(ew.jpPerWeek)) + ' JP</div></div></div>' +
        '<button type="submit" class="btn-primary btn-sm">Simpan</button> ' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintEw">Cetak Lampiran Minggu Efektif PDF</button></form>';
    } else {
      html += '<div class="panel-card wheel-wrap">' +
        '<h4>Spin Wheel Undian Nama Siswa Adil (Tanpa Pengulangan)</h4>' +
        '<canvas id="wheelCanvas" width="280" height="280" style="max-width:100%;"></canvas>' +
        '<div id="wheelPickResult" style="font-size:1.15rem;font-weight:800;color:var(--accent);">Siap mengundi ' + pool.length + ' siswa</div>' +
        '<div style="display:flex;gap:8px;flex-wrap:wrap;">' +
        '<button type="button" class="btn-primary btn-sm" id="btnSpinWheel">Putar Roda Undian</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnResetWheel">Reset Daftar (' + (st.students.length || 6) + ')</button>' +
        '</div></div>';
    }

    root.innerHTML = html;

    root.querySelectorAll("[data-sub]").forEach(function (b) {
      b.addEventListener("click", function () { ctx.setSubTab(b.getAttribute("data-sub")); });
    });

    var wheelCanvas = root.querySelector("#wheelCanvas");
    if (wheelCanvas) {
      var angle = 0;
      var colors = ["#0d9488", "#2563eb", "#d97706", "#7c3aed", "#059669", "#dc2626"];
      function drawWheel(rot) {
        var c2 = wheelCanvas.getContext("2d");
        var cx = 140, cy = 140, r = 130;
        c2.clearRect(0, 0, 280, 280);
        var slice = (Math.PI * 2) / pool.length;
        pool.forEach(function (name, i) {
          var a0 = rot + i * slice, a1 = a0 + slice;
          c2.beginPath(); c2.moveTo(cx, cy); c2.arc(cx, cy, r, a0, a1); c2.closePath();
          c2.fillStyle = colors[i % colors.length]; c2.fill();
          c2.save(); c2.translate(cx, cy); c2.rotate(a0 + slice / 2);
          c2.fillStyle = "#fff"; c2.font = "bold 11px sans-serif"; c2.textAlign = "right";
          c2.fillText(name.slice(0, 14), r - 12, 4); c2.restore();
        });
        c2.fillStyle = "#fff"; c2.beginPath(); c2.moveTo(276, 140); c2.lineTo(256, 130); c2.lineTo(256, 150); c2.closePath(); c2.fill();
      }
      drawWheel(angle);
      root.querySelector("#btnSpinWheel").addEventListener("click", function () {
        if (!pool.length) return;
        var extra = Math.PI * 6 + Math.random() * Math.PI * 2;
        var start = angle, target = angle + extra, t0 = performance.now();
        function frame(now) {
          var p = Math.min(1, (now - t0) / 1400);
          var ease = 1 - Math.pow(1 - p, 3);
          angle = start + (target - start) * ease;
          drawWheel(angle);
          if (p < 1) requestAnimationFrame(frame);
          else {
            var slice = (Math.PI * 2) / pool.length;
            var norm = ((Math.PI * 2 - (angle % (Math.PI * 2))) + Math.PI * 2) % (Math.PI * 2);
            var idx = Math.floor(norm / slice) % pool.length;
            var winner = pool.splice(idx, 1)[0];
            ctx.wheelPool = pool;
            root.querySelector("#wheelPickResult").textContent = "Terpilih: " + winner + " (sisa " + pool.length + ")";
            if (!pool.length) ctx.wheelPool = st.students.map(function (s) { return s.name; });
          }
        }
        requestAnimationFrame(frame);
      });
      root.querySelector("#btnResetWheel").addEventListener("click", function () {
        ctx.wheelPool = st.students.length ? st.students.map(function (s) { return s.name; }) : ["Aisyah", "Bagas", "Citra", "Dimas", "Eka", "Fajar"];
        ctx.render();
      });
    }

    function buildGroups(balanced) {
      var n = Math.max(2, Number(root.querySelector("#grpCount").value) || 3);
      var list = st.students.length ? st.students.slice() : [{ name: "Siswa 1" }, { name: "Siswa 2" }, { name: "Siswa 3" }, { name: "Siswa 4" }];
      if (balanced) {
        list.sort(function (a, b) {
          var ga = st.grades.find(function (g) { return g.studentId === a.id; });
          var gb = st.grades.find(function (g) { return g.studentId === b.id; });
          return (gb ? S.computeWeightedFinal(gb) : 0) - (ga ? S.computeWeightedFinal(ga) : 0);
        });
      } else {
        for (var i = list.length - 1; i > 0; i--) {
          var j = Math.floor(Math.random() * (i + 1));
          var tmp = list[i]; list[i] = list[j]; list[j] = tmp;
        }
      }
      var buckets = [];
      for (var k = 0; k < n; k++) buckets.push([]);
      list.forEach(function (item, idx) { buckets[idx % n].push(item.name); });
      root.querySelector("#grpResult").innerHTML = buckets.map(function (b, idx) {
        return '<div class="sub-card"><h5>Kelompok ' + (idx + 1) + '</h5><ul style="padding-left:16px;font-size:0.84rem;margin-top:6px;">' +
          b.map(function (nm) { return '<li>' + S.esc(nm) + '</li>'; }).join("") + '</ul></div>';
      }).join("");
    }
    var btnGR = root.querySelector("#btnGenGroupsRand");
    if (btnGR) btnGR.addEventListener("click", function () { buildGroups(false); });
    var btnGB = root.querySelector("#btnGenGroupsBal");
    if (btnGB) btnGB.addEventListener("click", function () { buildGroups(true); });

    var tDisp = root.querySelector("#timerDisplay");
    if (tDisp) {
      if (ctx.timerSec == null) ctx.timerSec = 300;
      function paintTimer() {
        var m = String(Math.floor(ctx.timerSec / 60)).padStart(2, "0");
        var s = String(ctx.timerSec % 60).padStart(2, "0");
        tDisp.textContent = m + ":" + s;
      }
      paintTimer();
      root.querySelectorAll("[data-set-t]").forEach(function (b) {
        b.addEventListener("click", function () { clearInterval(ctx.timerHandle); ctx.timerSec = Number(b.getAttribute("data-set-t")); paintTimer(); });
      });
      root.querySelector("#btnStartTimer").addEventListener("click", function () {
        clearInterval(ctx.timerHandle);
        ctx.timerHandle = setInterval(function () {
          if (ctx.timerSec > 0) { ctx.timerSec--; paintTimer(); }
          else { clearInterval(ctx.timerHandle); tDisp.textContent = "00:00 (SELESAI)"; }
        }, 1000);
      });
      root.querySelector("#btnStopTimer").addEventListener("click", function () { clearInterval(ctx.timerHandle); });
    }

    var ewForm = root.querySelector("#ewForm");
    if (ewForm) ewForm.addEventListener("submit", function (e) {
      e.preventDefault();
      S.mutate(function (s) {
        s.effectiveWeeks = {
          totalWeeks: Number(root.querySelector("#ewTot").value) || 20,
          holidayWeeks: Number(root.querySelector("#ewHol").value) || 0,
          jpPerWeek: Number(root.querySelector("#ewJp").value) || 4
        };
      }, "Hitung Minggu Efektif");
    });
    var btnEwP = root.querySelector("#btnPrintEw");
    if (btnEwP) btnEwP.addEventListener("click", function () {
      var ew = st.effectiveWeeks;
      var eff = Math.max(0, ew.totalWeeks - ew.holidayWeeks);
      S.openPrintReport({
        title: "Rincian Pekan Efektif & Jam Pelajaran Semester", docType: "PROTA / PROSEM",
        bodyHtml: '<p>Total Pekan: <strong>' + ew.totalWeeks + '</strong><br>Pekan Tidak Efektif: <strong>' + ew.holidayWeeks + '</strong><br>Pekan Efektif: <strong>' + eff + ' pekan</strong><br>Total Alokasi Jam Pelajaran: <strong>' + (eff * ew.jpPerWeek) + ' JP</strong></p>'
      });
    });
  };

  // =========================================================================
  // 10. TATA KELOLA, KESEHATAN DATA, 8 SNP, PORTAL ORTU & BACKUP AES-256
  // =========================================================================
  OpsModules.governance = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var sub = ctx.subTab || "exec";
    var health = S.computeDataHealth();
    var snps = S.computeAccreditation8Snp();

    var html = '<div class="ws-subtabs">' +
      '<button type="button" class="ws-subtab ' + (sub === "exec" ? "is-active" : "") + '" data-sub="exec">Eksekutif, Kesehatan Data &amp; 8 SNP</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "ortu" ? "is-active" : "") + '" data-sub="ortu">Portal Siswa &amp; Orang Tua</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "pengumuman" ? "is-active" : "") + '" data-sub="pengumuman">Pengumuman &amp; Audit Log</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "backup" ? "is-active" : "") + '" data-sub="backup">Backup AES-256 &amp; Tutup Tahun</button>' +
      '</div>';

    if (sub === "ortu") {
      html += '<div class="grid-2">' +
        '<form id="webParentForm" class="panel-card"><h4>Masuk Portal Siswa / Orang Tua (NIS + Tanggal Lahir)</h4>' +
        '<div class="field-group"><label class="field-label">NIS / NISN</label><input id="wpNis" class="input" required placeholder="Contoh: 2401001" /></div>' +
        '<div class="field-group"><label class="field-label">Tanggal Lahir (HH-BB-TTTT)</label><input id="wpDob" class="input" required placeholder="Contoh: 15-08-2013" /></div>' +
        '<button type="submit" class="btn-primary btn-sm">Lihat Laporan Siswa</button></form>' +
        '<form id="leaveSubmitForm" class="panel-card"><h4>Ajukan Izin / Sakit Online ke Wali Kelas</h4>' +
        '<div class="grid-2"><input id="lvName" class="input" required placeholder="Nama Siswa" /><input id="lvNis" class="input" required placeholder="NIS" /></div>' +
        '<div class="grid-2" style="margin-top:8px;"><select id="lvType" class="select"><option value="IZIN">Izin</option><option value="SAKIT">Sakit</option></select><input id="lvDate" type="date" class="input" value="' + S.todayIso() + '" /></div>' +
        '<input id="lvReason" class="input" style="margin-top:8px;" required placeholder="Keterangan singkat..." />' +
        '<button type="submit" class="btn-outline btn-sm" style="margin-top:8px;">Kirim Pengajuan</button></form></div>' +
        '<div id="wpResultBox" style="margin-top:12px;"></div>';
    } else if (sub === "pengumuman") {
      html += '<div class="grid-2">' +
        '<form id="annForm" class="panel-card"><h4>Terbitkan Pengumuman Sekolah</h4>' +
        '<input id="anTitle" class="input" required placeholder="Judul Pengumuman" style="margin-bottom:8px;" />' +
        '<textarea id="anBody" class="textarea" rows="2" required placeholder="Isi pengumuman..."></textarea>' +
        '<button type="submit" class="btn-primary btn-sm" style="margin-top:8px;">Terbitkan Pengumuman</button>' +
        '<div style="margin-top:12px;">' + st.announcements.map(function (a) {
          return '<div class="sub-card" style="margin-bottom:6px;display:flex;justify-content:space-between;align-items:start;"><div><strong>' + S.esc(a.title) + '</strong><br><small>' + S.esc(a.body) + '</small></div>' +
            '<button type="button" class="btn-danger btn-sm" data-del-ann="' + S.esc(a.id) + '">Hapus</button></div>';
        }).join("") + '</div></form>' +
        '<div class="panel-card"><h4>Audit Log Aktivitas (' + st.auditLogs.length + ')</h4>' +
        '<div style="max-height:280px;overflow-y:auto;">' +
        (st.auditLogs.length ? st.auditLogs.slice(0, 30).map(function (l) {
          return '<div class="sub-card" style="padding:8px;margin-bottom:6px;font-size:0.78rem;"><strong>[' + S.esc(l.role) + '] ' + S.esc(l.action) + '</strong><br>' + S.esc(l.detail) + '<br><small style="color:var(--text-muted)">' + S.esc(l.at.slice(0, 19).replace("T", " ")) + '</small></div>';
        }).join("") : '<div class="sub-card">Belum ada aktivitas tercatat.</div>') +
        '</div></div></div>';
    } else if (sub === "backup") {
      html += '<div class="grid-2">' +
        '<div class="panel-card"><h4>Backup &amp; Restore Data (JSON &amp; AES-256-GCM)</h4>' +
        '<div style="display:flex;flex-wrap:wrap;gap:8px;margin:10px 0;">' +
        '<button type="button" class="btn-primary btn-sm" id="btnDlBackupJson">' + ico("download", 14) + ' Unduh Backup .json</button>' +
        '<label class="btn-outline btn-sm" style="cursor:pointer;">Pulihkan .json<input type="file" id="inpRestoreJson" accept=".json" style="display:none;" /></label>' +
        '</div>' +
        '<div class="field-group"><label class="field-label">Kata Sandi Enkripsi AES-256-GCM</label><input id="aesPass" type="password" class="input" placeholder="Minimal 6 karakter" /></div>' +
        '<div style="display:flex;flex-wrap:wrap;gap:8px;">' +
        '<button type="button" class="btn-outline btn-sm" id="btnDlAes">' + ico("lock", 14) + ' Unduh Cadangan Terenkripsi (.simbackup)</button>' +
        '<label class="btn-outline btn-sm" style="cursor:pointer;">Buka .simbackup<input type="file" id="inpRestoreAes" accept=".simbackup,.json" style="display:none;" /></label>' +
        '</div></div>' +
        '<div class="panel-card"><h4>Tutup Tahun Pelajaran &amp; Berita Acara QR</h4>' +
        '<p style="font-size:0.8rem;color:var(--text-muted);margin:8px 0;">Kunci rekap tahun pelajaran ' + S.esc(st.school.academicYear) + ' dengan kode verifikasi resmi &amp; cetak Berita Acara PDF.</p>' +
        '<button type="button" class="btn-primary btn-sm" id="btnCloseYear">Kunci Arsip Tahun &amp; Cetak Berita Acara</button>' +
        '<div style="margin-top:10px;">' + st.archives.map(function (ar) {
          return '<div class="sub-card" style="margin-bottom:6px;"><strong>TA ' + S.esc(ar.year) + '</strong> • Kode: <code>' + S.esc(ar.code) + '</code> (' + S.esc(ar.date) + ')</div>';
        }).join("") + '</div></div></div>';
    } else {
      html += '<div class="grid-kpi">' +
        '<div class="kpi-box"><div class="kpi-label">Skor Kesehatan Data</div><div class="kpi-val">' + health.score + '%</div></div>' +
        '<div class="kpi-box"><div class="kpi-label">Siswa / GTK</div><div class="kpi-val">' + st.students.length + ' / ' + st.staff.length + '</div></div>' +
        '<div class="kpi-box"><div class="kpi-label">Perangkat / Soal</div><div class="kpi-val">' + st.documents.length + ' / ' + st.questions.length + '</div></div>' +
        '<div class="kpi-box"><div class="kpi-label">Nilai / Jadwal</div><div class="kpi-val">' + st.grades.length + ' / ' + st.wakaSchedule.length + '</div></div>' +
        '</div>' +
        '<div class="panel-card" style="margin-bottom:14px;"><h4>Kustomisasi Tema Aksen Sekolah</h4>' +
        '<div style="display:flex;flex-wrap:wrap;gap:6px;margin-top:8px;">' +
        S.ACCENT_OPTIONS.map(function (opt) {
          return '<button type="button" class="ws-subtab ' + (st.accentTheme === opt.id ? "is-active" : "") + '" data-accent-pick="' + opt.id + '">' + S.esc(opt.label) + '</button>';
        }).join("") +
        '</div></div>' +
        '<div class="grid-2">' +
        '<div class="panel-card"><div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;"><h4>Kesehatan Data &amp; Duplikat</h4>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintHealth">Cetak PDF</button></div>' +
        (health.issues.length ? health.issues.slice(0, 6).map(function (i) {
          return '<div class="sub-card" style="margin-bottom:6px;font-size:0.8rem;"><span class="badge ' + (i.sev === "CRITICAL" ? "badge-danger" : "badge-warn") + '">' + S.esc(i.cat) + '</span> ' + S.esc(i.msg) + '</div>';
        }).join("") : '<div class="sub-card" style="color:var(--ok);font-weight:700;">Semua data bersih (0 duplikat NIS/NISN/NIP, 0 bentrok jadwal).</div>') +
        '</div>' +
        '<div class="panel-card"><div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;"><h4>Kesiapan Akreditasi 8 SNP</h4>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrint8Snp">Cetak 8 SNP PDF</button></div>' +
        snps.map(function (s8) {
          var pct = Math.min(100, Math.round((s8.ready / s8.target) * 100));
          return '<div style="margin-bottom:6px;font-size:0.78rem;"><div style="display:flex;justify-content:space-between;"><span><strong>' + s8.code + " " + S.esc(s8.name) + '</strong></span><span>' + pct + '%</span></div>' +
            '<div style="height:6px;background:var(--surface-soft);border-radius:999px;overflow:hidden;"><div style="width:' + pct + '%;height:100%;background:var(--accent);"></div></div></div>';
        }).join("") +
        '</div></div>';
    }

    root.innerHTML = html;

    root.querySelectorAll("[data-sub]").forEach(function (b) {
      b.addEventListener("click", function () { ctx.setSubTab(b.getAttribute("data-sub")); });
    });

    root.querySelectorAll("[data-accent-pick]").forEach(function (b) {
      b.addEventListener("click", function () {
        var ac = b.getAttribute("data-accent-pick");
        S.mutate(function (s) { s.accentTheme = ac; }, "Ubah Tema Aksen", ac);
        document.documentElement.setAttribute("data-accent", ac);
      });
    });

    var btnHealth = root.querySelector("#btnPrintHealth");
    if (btnHealth) btnHealth.addEventListener("click", function () {
      var body = '<p>Skor Kesehatan Data: <strong>' + health.score + '%</strong> (' + health.critical + ' kritis, ' + health.warning + ' peringatan)</p><ul>' +
        (health.issues.length ? health.issues.map(function (i) { return '<li>[' + S.esc(i.sev) + '] ' + S.esc(i.cat) + ': ' + S.esc(i.msg) + '</li>'; }).join("") : '<li>Tidak ditemukan masalah integritas data.</li>') + '</ul>';
      S.openPrintReport({ title: "Audit Kesehatan Data & Deteksi Duplikat", docType: "KESEHATAN DATA", bodyHtml: body });
    });

    var btnSnp = root.querySelector("#btnPrint8Snp");
    if (btnSnp) btnSnp.addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>Kode</th><th>Standar</th><th>Bukti</th><th>Kesiapan</th></tr></thead><tbody>' +
        snps.map(function (s8) { return '<tr><td>' + s8.code + '</td><td>' + S.esc(s8.name) + '</td><td>' + S.esc(s8.evidence) + '</td><td>' + Math.round((s8.ready / s8.target) * 100) + '%</td></tr>'; }).join("") + '</tbody></table>';
      S.openPrintReport({ title: "Dasbor Kesiapan Akreditasi 8 Standar Nasional Pendidikan", docType: "AKREDITASI 8 SNP", bodyHtml: tbl });
    });

    var wpForm = root.querySelector("#webParentForm");
    if (wpForm) wpForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var nis = root.querySelector("#wpNis").value.trim();
      var dob = root.querySelector("#wpDob").value.trim();
      var stu = st.students.find(function (x) { return (x.nis === nis || x.nisn === nis) && (!x.birthDate || x.birthDate === dob); });
      var box = root.querySelector("#wpResultBox");
      if (!stu) {
        box.innerHTML = '<div class="sub-card" style="border-color:var(--danger);">Data siswa dengan NIS ' + S.esc(nis) + ' dan tanggal lahir ' + S.esc(dob) + ' tidak ditemukan.</div>';
        return;
      }
      var grd = st.grades.find(function (g) { return g.studentId === stu.id; });
      var score = grd ? S.computeWeightedFinal(grd) : 0;
      var qr = "SIMSEKOLAH|LAPORAN|NIS:" + stu.nis + "|RATA:" + score;
      box.innerHTML = '<div class="panel-card"><h4>Laporan Kemajuan: ' + S.esc(stu.name) + ' (' + S.esc(stu.className) + ')</h4>' +
        '<p>Nilai Akhir Terbobot: <strong>' + score + '</strong> • Status KKTP: <strong>' + (score >= st.kktpThreshold ? "Tuntas" : "Perlu Pendampingan") + '</strong></p>' +
        '<div style="display:flex;gap:8px;margin-top:8px;flex-wrap:wrap;">' +
        '<a class="btn-outline btn-sm" href="cek.html?data=' + encodeURIComponent(qr) + '">Verifikasi QR di cek.html</a>' +
        '</div></div>';
    });

    var lvForm = root.querySelector("#leaveSubmitForm");
    if (lvForm) lvForm.addEventListener("submit", function (e) {
      e.preventDefault();
      S.mutate(function (s) {
        s.leaveRequests.unshift({
          id: S.uid("lv"), studentName: root.querySelector("#lvName").value.trim(),
          nis: root.querySelector("#lvNis").value.trim(), className: "Siswa",
          type: root.querySelector("#lvType").value, date: root.querySelector("#lvDate").value,
          reason: root.querySelector("#lvReason").value.trim(), status: "PENDING"
        });
      }, "Ajukan Izin/Sakit Ortu", root.querySelector("#lvName").value.trim());
      alert("Pengajuan izin/sakit berhasil dikirim ke Guru & Wali Kelas!");
    });

    var annForm = root.querySelector("#annForm");
    if (annForm) annForm.addEventListener("submit", function (e) {
      e.preventDefault();
      S.mutate(function (s) {
        s.announcements.unshift({ id: S.uid("ann"), date: S.todayIso(), title: root.querySelector("#anTitle").value.trim(), body: root.querySelector("#anBody").value.trim(), audience: "Semua", pinned: true });
      }, "Terbitkan Pengumuman");
    });

    root.querySelectorAll("[data-del-ann]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-ann");
        S.mutate(function (s) { s.announcements = s.announcements.filter(function (x) { return x.id !== id; }); });
      });
    });

    var btnDlJ = root.querySelector("#btnDlBackupJson");
    if (btnDlJ) btnDlJ.addEventListener("click", function () {
      S.downloadBlob("SIM_Sekolah_Backup_" + S.todayIso() + ".json", S.exportAllJson(), "application/json");
    });

    var inpRJ = root.querySelector("#inpRestoreJson");
    if (inpRJ) inpRJ.addEventListener("change", function (e) {
      var f = e.target.files && e.target.files[0];
      if (!f) return;
      var r = new FileReader();
      r.onload = function () {
        try { S.importAllJson(String(r.result || "")); alert("Data cadangan berhasil dipulihkan!"); }
        catch (err) { alert(err.message); }
      };
      r.readAsText(f);
    });

    var btnDlAes = root.querySelector("#btnDlAes");
    if (btnDlAes) btnDlAes.addEventListener("click", async function () {
      var pass = (root.querySelector("#aesPass").value || "").trim();
      if (pass.length < 6) { alert("Masukkan sandi enkripsi minimal 6 karakter."); return; }
      var cipher = await S.encryptTextAesGcm(S.exportAllJson(), pass);
      S.downloadBlob("SIM_Sekolah_Terenkripsi_" + S.todayIso() + ".simbackup", cipher, "application/json");
    });

    var inpRAes = root.querySelector("#inpRestoreAes");
    if (inpRAes) inpRAes.addEventListener("change", function (e) {
      var f = e.target.files && e.target.files[0];
      if (!f) return;
      var pass = (root.querySelector("#aesPass").value || "").trim();
      if (!pass) { alert("Isi kata sandi dekripsi terlebih dahulu."); return; }
      var r = new FileReader();
      r.onload = async function () {
        try {
          var plain = await S.decryptTextAesGcm(String(r.result || ""), pass);
          S.importAllJson(plain);
          alert("Cadangan terenkripsi AES-256 berhasil dibuka & dipulihkan!");
        } catch (err) { alert("Kata sandi salah atau file rusak."); }
      };
      r.readAsText(f);
    });

    var btnCloseYr = root.querySelector("#btnCloseYear");
    if (btnCloseYr) btnCloseYr.addEventListener("click", function () {
      var code = "SIM-" + Math.random().toString(36).slice(2, 6).toUpperCase() + "-" + Math.random().toString(36).slice(2, 6).toUpperCase();
      S.mutate(function (s) {
        s.archives.unshift({ id: S.uid("arc"), year: s.school.academicYear || "2026/2027", code: code, date: S.todayIso() });
      }, "Tutup Tahun Pelajaran", code);
      S.openPrintReport({
        title: "Berita Acara Tutup Tahun Pelajaran " + (st.school.academicYear || "2026/2027"),
        docType: "ARSIP TERKUNCI",
        qrPayload: "SIMSEKOLAH|ARSIP:" + code + "|TA:" + (st.school.academicYear || "2026/2027") + "|NPSN:" + (st.school.npsn || "-"),
        bodyHtml: '<p><strong>Kode Verifikasi Arsip:</strong> <code>' + S.esc(code) + '</code></p><p>Rekap akhir: Siswa <strong>' + st.students.length + '</strong>, GTK <strong>' + st.staff.length + '</strong>, Perangkat Ajar <strong>' + st.documents.length + '</strong>, Entri Nilai <strong>' + st.grades.length + '</strong>.</p>'
      });
    });
  };

  // =========================================================================
  // 44 COMPLETE CATALOG MENUS (100% WIRED TO LIVE WORKSPACES)
  // =========================================================================
  var ALL_MENUS = [
    { ico: "globe", name: "Multi-Bahasa & Kesehatan Data v2.10", cat: "Portal & Tata Kelola", badge: "BARU", isNew: true, desc: "Audit duplikat NIS/NISN/NIP, kontak kosong, bentrok jadwal, serta cetak laporan kesehatan data PDF.", ws: "governance", sub: "exec" },
    { ico: "palette", name: "Tema Sekolah & Eksekutif KPI", cat: "Portal & Tata Kelola", badge: "PRO", isNew: true, desc: "6 pilihan tema warna aksen sekolah yang sinkron dengan tampilan aplikasi & dokumen cetak.", ws: "governance", sub: "exec" },
    { ico: "shield", name: "Laporan Pimpinan & Audit Log", cat: "Portal & Tata Kelola", badge: "PRO", isNew: true, desc: "Rekap KPI lembaga, riwayat aktivitas Audit Log & tutup tahun pelajaran berkode verifikasi QR.", ws: "governance", sub: "pengumuman" },
    { ico: "clock", name: "Pengaturan Bel & Jadwal Mengajar", cat: "Portal & Tata Kelola", badge: "PRO", isNew: true, desc: "Preset bel Normal/Khusus Jumat/Ramadan, durasi JP dan rekap JTM guru.", ws: "waka", sub: "jadwal" },
    { ico: "cpu", name: "Jadwal Anti-Bentrok 3-Arah & SK JTM", cat: "Portal & Tata Kelola", badge: "PRO", isNew: true, desc: "Cegah bentrok guru, kelas & ruang otomatis serta cetak SK Pembagian Tugas Mengajar PDF.", ws: "waka", sub: "jadwal" },
    { ico: "calendar", name: "Waka Akademik & Guru Pengganti", cat: "Portal & Tata Kelola", badge: "PRO", isNew: true, desc: "Pencari guru kosong otomatis berdasarkan hari dan JP saat ada guru berhalangan.", ws: "waka", sub: "jadwal" },
    { ico: "shield", name: "Pusat Akses 5 Portal (PIN SHA-256)", cat: "Portal & Tata Kelola", badge: "5 Peran", isNew: false, desc: "Akses Admin, Kepala Sekolah, TAS/TU, Guru & Siswa/Ortu (NIS + Tgl Lahir).", href: "#portal-akses" },
    { ico: "search", name: "Pencarian Menu & Navigasi Cepat", cat: "Portal & Tata Kelola", badge: "Cepat", isNew: false, desc: "Filter instan seluruh 44 modul pembelajaran, asesmen, absensi & administrasi sekolah.", href: "#semua-menu" },
    { ico: "award", name: "E-Poin BK & Surat Panggilan Ortu", cat: "Kesiswaan & Wali", badge: "BK", isNew: true, desc: "Catat poin prestasi/pelanggaran, ambang peringatan SP-1 & cetak Surat Panggilan Ortu PDF.", ws: "habits_wali", sub: "bk" },
    { ico: "mail", name: "E-Disposisi & Nomor Surat Otomatis", cat: "Operasional & TU", badge: "TU", isNew: true, desc: "Generator nomor surat keluar dinas otomatis & pelacakan status disposisi surat masuk.", ws: "tu_ops", sub: "surat" },
    { ico: "refresh", name: "Otomasi Guru Pengganti & Rekap JTM", cat: "Absensi Wajah & QR", badge: "JTM", isNew: false, desc: "Validasi beban JTM (24-40 JP) dan cari guru pengganti anti-jam kosong.", ws: "waka", sub: "jadwal" },
    { ico: "checkCircle", name: "Dasbor Kesiapan Akreditasi (8 SNP)", cat: "Portal & Tata Kelola", badge: "8 SNP", isNew: true, desc: "Hitung otomatis persentase bukti fisik lintas 8 Standar Nasional Pendidikan + PDF asesor.", ws: "governance", sub: "exec" },
    { ico: "lock", name: "Backup JSON & Enkripsi AES-256", cat: "Portal & Tata Kelola", badge: "AES-256", isNew: true, desc: "Ekspor/pulihkan seluruh database browser dalam JSON maupun file terenkripsi sandi.", ws: "governance", sub: "backup" },
    { ico: "image", name: "Kartu Laporan & Watermark PDF", cat: "Absensi Wajah & QR", badge: "Watermark", isNew: true, desc: "Dokumen cetak PDF A4 dilengkapi kop resmi sekolah, watermark & QR verifikasi keaslian.", ws: "habits_wali", sub: "wali" },
    { ico: "chart", name: "Dasbor Eksekutif & Tutup Tahun", cat: "Portal & Tata Kelola", badge: "Grafik", isNew: false, desc: "KPI pimpinan real-time, kas BOS & kunci arsip Tutup Tahun Pelajaran ber-QR.", ws: "governance", sub: "backup" },
    { ico: "megaphone", name: "Papan Pengumuman Sekolah", cat: "Portal & Tata Kelola", badge: "Publik", isNew: false, desc: "Terbitkan pengumuman sekolah yang langsung tampil untuk GTK, Siswa & Orang Tua.", ws: "governance", sub: "pengumuman" },
    { ico: "qr", name: "Cek Keaslian Surat & Dokumen QR", cat: "Portal & Tata Kelola", badge: "Publik", isNew: false, desc: "Validasi payload QR pada Berita Acara, Laporan Ortu, Surat & Kartu Pelajar.", href: "cek.html" },
    { ico: "building", name: "Profil Identitas & Kop Sekolah", cat: "Portal & Tata Kelola", badge: "Multi-Sekolah", isNew: false, desc: "Ubah nama sekolah, NPSN, alamat, logo, guru & kepala sekolah di seluruh aplikasi.", action: "school" },
    { ico: "camera", name: "Mode Kiosk Gerbang (QR + Suara TTS)", cat: "Absensi Wajah & QR", badge: "TTS Audio", isNew: true, desc: "Check-in cepat NIS/QR dengan deteksi keterlambatan & sapaan suara Bahasa Indonesia.", ws: "attendance", sub: "daily" },
    { ico: "table", name: "Matriks Absensi Tanggal 1–31 (CSV/PDF)", cat: "Absensi Wajah & QR", badge: "Matriks", isNew: false, desc: "Rekap kehadiran H/T/I/S/A per tanggal 1-31 siap cetak PDF & ekspor CSV.", ws: "attendance", sub: "matrix" },
    { ico: "send", name: "Izin & Sakit Online Orang Tua", cat: "Absensi Wajah & QR", badge: "Ortu", isNew: true, desc: "Pengajuan izin/sakit dari Portal Ortu yang langsung sinkron ke presensi saat disetujui.", ws: "attendance", sub: "leave" },
    { ico: "idCard", name: "Cetak Batch Kartu Pelajar & GTK QR", cat: "Absensi Wajah & QR", badge: "2x4 A4", isNew: false, desc: "Cetak massal kartu identitas QR ber-watermark siap potong ukuran A4.", ws: "students", sub: "main" },
    { ico: "message", name: "Notifikasi WA Ortu & Belum Hadir", cat: "Absensi Wajah & QR", badge: "1-Klik WA", isNew: false, desc: "Kirim laporan hadir atau daftar siswa belum hadir langsung ke WhatsApp.", ws: "attendance", sub: "matrix" },
    { ico: "calendar", name: "Jadwal Mengajar & Kalender Agenda", cat: "Absensi Wajah & QR", badge: "Agenda", isNew: false, desc: "Kalender interaktif 1 bulan + pencatatan agenda mengajar & pengumuman.", href: "#agenda" },
    { ico: "sparkles", name: "Studio RPP+ Deep Learning", cat: "Pembelajaran & AI", badge: "RPP+", isNew: false, desc: "Susun Modul Ajar (Memahami-Mengaplikasi-Merefleksi), cetak PDF A4 & ekspor Word.", ws: "rpp", sub: "editor" },
    { ico: "book", name: "Studio LKPD Pro+ Bergambar Tema", cat: "Pembelajaran & AI", badge: "LKPD", isNew: false, desc: "Template LKPD visual pembelajaran mendalam lengkap dengan lembar jawaban siswa.", ws: "rpp", sub: "editor" },
    { ico: "zap", name: "Generator 7 Perangkat Ajar", cat: "Pembelajaran & AI", badge: "7 Modul", isNew: false, desc: "Buat RPP+, CP/ATP, LKPD, Asesmen, Prosem, Kokurikuler & Jurnal dalam satu studio.", ws: "rpp", sub: "editor" },
    { ico: "book", name: "Bank CP BSKAP No. 046/H/KR/2025", cat: "Pembelajaran & AI", badge: "Offline", isNew: false, desc: "Referensi CP resmi Fase Fondasi hingga Fase F siap pakai langsung ke RPP+.", ws: "rpp", sub: "cpbank" },
    { ico: "code", name: "Studio KKA (127/P/2025)", cat: "Pembelajaran & AI", badge: "Koding & AI", isNew: false, desc: "Modul ajar Koding & Kecerdasan Artifisial sesuai Kepmendikdasmen terbaru.", ws: "rpp", sub: "cpbank" },
    { ico: "presentation", name: "Slide Presentasi Kelas 16:9 PDF", cat: "Pembelajaran & AI", badge: "Proyektor", isNew: false, desc: "Konversi perangkat ajar menjadi slide presentasi lanskap 16:9 siap tampil.", ws: "rpp", sub: "koleksi" },
    { ico: "folder", name: "Bundel Supervisi Akademik PDF", cat: "Pembelajaran & AI", badge: "Supervisi", isNew: false, desc: "Kompilasi perangkat ajar, nilai, kehadiran & refleksi ke satu laporan supervisi PDF.", ws: "rpp", sub: "koleksi" },
    { ico: "fileCheck", name: "Koreksi LJK Pintar & Template A4", cat: "Asesmen, LJK & CBT", badge: "LJK", isNew: false, desc: "Koreksi otomatis lembar jawaban PG sesuai kunci, cetak LJK kosong & sinkron ke SAS.", ws: "gradebook", sub: "ljk" },
    { ico: "trending", name: "Analisis Butir, Remedial & Pengayaan", cat: "Asesmen, LJK & CBT", badge: "MAX Rule", isNew: false, desc: "Identifikasi siswa remedial & pengayaan serta cetak laporan sesuai Kemendikdasmen.", ws: "gradebook", sub: "ljk" },
    { ico: "monitor", name: "Ujian Online CBT (Anti-Curang)", cat: "Asesmen, LJK & CBT", badge: "CBT", isNew: false, desc: "Portal ujian layar penuh, timer, acak soal/opsi, deteksi pindah tab & hasil JSON/WA.", href: "ujian.html" },
    { ico: "sliders", name: "Buku Nilai KKTP & Katrol 5 Metode", cat: "Asesmen, LJK & CBT", badge: "Katrol", isNew: false, desc: "Multi-kolom berbobot dinamis, 5 metode katrol transparan & cetak Berita Acara PDF.", ws: "gradebook", sub: "katrol" },
    { ico: "checkCircle", name: "Nilai Harian (Formatif) Multi-Sesi", cat: "Asesmen, LJK & CBT", badge: "Formatif", isNew: false, desc: "Catat nilai kuis/tugas/UH harian per siswa lalu sinkron 1-klik ke kolom Formatif.", ws: "gradebook", sub: "harian" },
    { ico: "help", name: "Bank Soal HOTS & Paket .cbt.json", cat: "Asesmen, LJK & CBT", badge: "Quizizz", isNew: false, desc: "Buat soal HOTS, kirim langsung ke ujian.html atau ekspor CSV format Quizizz.", ws: "questionbank", sub: "main" },
    { ico: "sparkles", name: "e-Rapor AI (Narasi & Leger Kelas)", cat: "Asesmen, LJK & CBT", badge: "Otomatis", isNew: false, desc: "Susun kalimat deskripsi capaian kompetensi & ekspor CSV siap salin ke e-Rapor.", ws: "habits_wali", sub: "wali" },
    { ico: "users", name: "Daftar Siswa & Buku Induk (CSV)", cat: "Kesiswaan & Wali", badge: "Sinkron", isNew: false, desc: "Kelola siswa PPDB/Aktif/Mutasi dengan impor CSV yang langsung sinkron lintas modul.", ws: "students", sub: "main" },
    { ico: "sprout", name: "Jurnal 7 Kebiasaan Anak Hebat", cat: "Kesiswaan & Wali", badge: "Karakter", isNew: false, desc: "Ceklis 7 Kebiasaan harian siswa terhubung dengan persentase rapor wali kelas.", ws: "habits_wali", sub: "habits" },
    { ico: "users", name: "Dasbor Wali Kelas & Early Warning", cat: "Kesiswaan & Wali", badge: "Wali", isNew: false, desc: "Deteksi dini kehadiran < 85% atau nilai < KKTP serta kirim laporan WA orang tua.", ws: "habits_wali", sub: "wali" },
    { ico: "zap", name: "Alat Kelas (Spin Wheel, Kelompok & Timer)", cat: "Kesiswaan & Wali", badge: "Interaktif", isNew: false, desc: "Roda undian siswa tanpa pengulangan, pembagi kelompok nilai berimbang & timer kelas.", ws: "toolkit", sub: "wheel" },
    { ico: "briefcase", name: "Data GTK, Wali Kelas & Sarpras", cat: "Operasional & TU", badge: "GTK & TU", isNew: false, desc: "Direktori guru/tendik, penetapan wali kelas aktif & inventaris sarpras sekolah.", ws: "tu_ops", sub: "gtk" },
    { ico: "wallet", name: "Keuangan Kas BOS, Kuitansi & Surat Resmi", cat: "Operasional & TU", badge: "BOS/BKU", isNew: false, desc: "Buku Kas Umum BOS, cetak kuitansi terbilang otomatis & 4 template surat resmi PDF.", ws: "tu_ops", sub: "bos" }
  ];

  OpsModules.ALL_MENUS = ALL_MENUS;
  global.SimOpsModules = OpsModules;
})(window);
