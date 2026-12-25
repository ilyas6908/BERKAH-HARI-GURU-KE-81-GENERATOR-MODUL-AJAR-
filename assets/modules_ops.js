(function (global) {
  "use strict";

  function getStore() { return global.SimStore; }
  function ico(n, s) { return global.SimIcons ? global.SimIcons.get(n, s || 16) : ""; }
  function ui() {
    return global.SimUI || {
      toast: function (t, m) { if (typeof alert === "function") alert(t + (m ? "\n" + m : "")); },
      confirm: function (t, m, cb) { if (typeof confirm !== "function" || confirm(m || t)) cb(); },
      openEditModal: null
    };
  }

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
      var editBk = ctx.editBkId ? st.bkPoints.find(function (x) { return x.id === ctx.editBkId; }) : null;
      if (ctx.editBkId && !editBk) ctx.editBkId = null;
      var bkByStu = {};
      st.bkPoints.forEach(function (p) {
        var k = p.studentName + "|" + p.className;
        if (!bkByStu[k]) bkByStu[k] = { name: p.studentName, cls: p.className, pos: 0, neg: 0 };
        if (p.type === "PRESTASI") bkByStu[k].pos += Number(p.points || 0);
        else bkByStu[k].neg += Number(p.points || 0);
      });
      html += '<div class="grid-2" style="margin-bottom:14px;">' +
        '<form id="bkForm" class="panel-card ' + (editBk ? "edit-form-active" : "") + '">' +
        (editBk ? '<div class="edit-banner"><span>Mengedit Poin BK: ' + S.esc(editBk.studentName) + '</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditBk">Batal</button></div>' : "") +
        '<h4>' + (editBk ? "Edit Poin BK" : "Catat E-Poin BK (Prestasi &amp; Pelanggaran)") + '</h4>' +
        '<div class="grid-2">' +
        '<div class="field-group"><label class="field-label">Siswa</label><select id="bkStu" class="select">' +
        st.students.map(function (stu) { return '<option value="' + S.esc(stu.id) + '" ' + (editBk && editBk.studentId === stu.id ? "selected" : "") + '>' + S.esc(stu.name + " (" + stu.className + ")") + '</option>'; }).join("") +
        '</select></div>' +
        '<div class="field-group"><label class="field-label">Jenis</label><select id="bkType" class="select"><option value="PRESTASI" ' + (editBk && editBk.type === "PRESTASI" ? "selected" : "") + '>Prestasi (+)</option><option value="PELANGGARAN" ' + (editBk && editBk.type === "PELANGGARAN" ? "selected" : "") + '>Pelanggaran (-)</option></select></div>' +
        '<div class="field-group"><label class="field-label">Poin</label><input id="bkPts" type="number" class="input" value="' + (editBk ? editBk.points : 15) + '" min="1" max="100" /></div>' +
        '<div class="field-group"><label class="field-label">Kategori</label><input id="bkCat" class="input" value="' + S.esc(editBk ? editBk.category : "Kedisiplinan / Akademik") + '" /></div>' +
        '</div>' +
        '<div class="field-group"><label class="field-label">Keterangan</label><input id="bkDesc" class="input" required value="' + S.esc(editBk ? editBk.desc : "") + '" placeholder="Uraian prestasi atau kejadian..." /></div>' +
        '<button type="submit" class="btn-primary btn-sm">' + ico(editBk ? "checkCircle" : "plus", 14) + (editBk ? " Simpan Perubahan Poin" : " Simpan Poin BK") + '</button></form>' +
        '<div class="panel-card"><h4>Rekap Ambang Peringatan</h4>' +
        (Object.keys(bkByStu).length ? Object.keys(bkByStu).map(function (k) {
          var v = bkByStu[k];
          var lvl = v.neg >= 75 ? "Panggilan Ortu" : v.neg >= 50 ? "Peringatan SP-1" : v.neg >= 25 ? "Pembinaan Wali" : "Baik / Aman";
          return '<div class="sub-card" style="margin-bottom:8px;display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">' +
            '<div><strong>' + S.esc(v.name) + '</strong> (' + S.esc(v.cls) + ')<br><small>+' + v.pos + ' / -' + v.neg + ' • <b>' + lvl + '</b></small></div>' +
            (v.neg >= 25 ? '<button type="button" class="btn-outline btn-sm" data-print-sp="' + S.esc(v.name) + '">Surat Panggilan PDF</button>' : "") +
            '</div>';
        }).join("") : '<div class="sub-card">Belum ada catatan poin BK.</div>') +
        '</div></div>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Tanggal</th><th>Siswa</th><th>Jenis / Poin</th><th>Kategori &amp; Keterangan</th><th>Aksi</th></tr></thead><tbody>' +
        (st.bkPoints.length ? st.bkPoints.map(function (p) {
          return '<tr><td>' + S.esc(p.date) + '</td><td><strong>' + S.esc(p.studentName) + '</strong><br><small>' + S.esc(p.className) + '</small></td>' +
            '<td><span class="badge ' + (p.type === "PRESTASI" ? "badge-ok" : "badge-danger") + '">' + (p.type === "PRESTASI" ? "+" : "-") + p.points + '</span></td>' +
            '<td><strong>' + S.esc(p.category) + '</strong><br>' + S.esc(p.desc) + '</td>' +
            '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-bk="' + S.esc(p.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-bk="' + S.esc(p.id) + '">' + ico("trash", 13) + ' Hapus</button></div></td></tr>';
        }).join("") : '<tr><td colspan="5" style="text-align:center;padding:16px;">Belum ada riwayat catatan BK.</td></tr>') +
        '</tbody></table></div>';
    } else if (sub === "jurnal") {
      var editJrn = ctx.editJrnId ? st.journals.find(function (x) { return x.id === ctx.editJrnId; }) : null;
      if (ctx.editJrnId && !editJrn) ctx.editJrnId = null;
      html += '<form id="jurnalForm" class="sub-card ' + (editJrn ? "edit-form-active" : "") + '" style="margin-bottom:12px;">' +
        (editJrn ? '<div class="edit-banner"><span>Mengedit Jurnal Mengajar (' + S.esc(editJrn.date) + ')</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditJrn">Batal Edit</button></div>' : "") +
        '<h4>' + (editJrn ? "Edit Jurnal Mengajar Guru" : "Jurnal Mengajar Harian Guru (Terhubung ke SKP &amp; Supervisi)") + '</h4>' +
        '<div class="grid-3">' +
        '<div class="field-group"><label class="field-label">Tanggal</label><input id="jDate" type="date" class="input" value="' + S.esc(editJrn ? editJrn.date : S.todayIso()) + '" /></div>' +
        '<div class="field-group"><label class="field-label">Kelas &amp; Jam Ke-</label><input id="jCls" class="input" value="' + S.esc(editJrn ? editJrn.className : "VII-A (Jam 1-2)") + '" /></div>' +
        '<div class="field-group"><label class="field-label">Mata Pelajaran</label><input id="jSubj" class="input" value="' + S.esc(editJrn ? editJrn.subject : (st.school.defaultSubject || "IPA")) + '" /></div>' +
        '</div>' +
        '<div class="field-group"><label class="field-label">Materi &amp; TP yang Diajarkan</label><input id="jTopic" class="input" required value="' + S.esc(editJrn ? editJrn.topic : "") + '" placeholder="Contoh: Ekosistem & Interaksi Makhluk Hidup" /></div>' +
        '<div class="field-group"><label class="field-label">Catatan Kendala &amp; Refleksi Kelas</label><textarea id="jNote" class="textarea" rows="2">' + S.esc(editJrn ? editJrn.note : "") + '</textarea></div>' +
        '<div style="display:flex;gap:8px;flex-wrap:wrap;">' +
        '<button type="submit" class="btn-primary btn-sm">' + ico(editJrn ? "checkCircle" : "plus", 14) + (editJrn ? " Simpan Perubahan Jurnal" : " Simpan Jurnal") + '</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintJurnal">' + ico("printer", 14) + ' Cetak Laporan Kinerja Jurnal PDF</button>' +
        '</div></form>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Tanggal</th><th>Kelas</th><th>Mapel &amp; Materi</th><th>Refleksi</th><th>Aksi</th></tr></thead><tbody>' +
        (st.journals.length ? st.journals.map(function (j) {
          return '<tr><td>' + S.esc(j.date) + '</td><td>' + S.esc(j.className) + '</td><td><strong>' + S.esc(j.subject) + '</strong><br>' + S.esc(j.topic) + '</td><td>' + S.esc(j.note || "-") + '</td>' +
            '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-jrn="' + S.esc(j.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-jrn="' + S.esc(j.id) + '">' + ico("trash", 13) + ' Hapus</button></div></td></tr>';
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

    var btnCancelBk = root.querySelector("#btnCancelEditBk");
    if (btnCancelBk) btnCancelBk.addEventListener("click", function () { ctx.editBkId = null; ctx.render(); });

    var bkForm = root.querySelector("#bkForm");
    if (bkForm) bkForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var stu = st.students.find(function (x) { return x.id === root.querySelector("#bkStu").value; });
      if (!stu) return;
      var eId = ctx.editBkId;
      ctx.editBkId = null;
      S.mutate(function (s) {
        var rec = {
          id: eId || S.uid("bk"), studentId: stu.id, studentName: stu.name, className: stu.className,
          type: root.querySelector("#bkType").value, points: Number(root.querySelector("#bkPts").value) || 10,
          category: root.querySelector("#bkCat").value.trim(), desc: root.querySelector("#bkDesc").value.trim(), date: S.todayIso()
        };
        if (eId) s.bkPoints = s.bkPoints.map(function (x) { return x.id === eId ? rec : x; });
        else s.bkPoints.unshift(rec);
      }, eId ? "Edit E-Poin BK" : "Catat E-Poin BK", stu.name);
    });

    root.querySelectorAll("[data-edit-bk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-bk");
        var p = st.bkPoints.find(function (x) { return x.id === id; });
        var u = ui();
        if (p && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit E-Poin BK — " + p.studentName,
            fields: [
              { id: "type", label: "Jenis Poin", type: "select", value: p.type, options: [["PRESTASI", "Prestasi (+)"], ["PELANGGARAN", "Pelanggaran (-)"]] },
              { id: "points", label: "Jumlah Poin", type: "number", min: 1, max: 100, value: p.points },
              { id: "category", label: "Kategori", value: p.category, full: true },
              { id: "desc", label: "Keterangan", value: p.desc, required: true, full: true }
            ],
            onSave: function (vals, setErr) {
              if (!vals.desc) { setErr("Keterangan poin BK wajib diisi."); return false; }
              S.mutate(function (s) {
                var target = s.bkPoints.find(function (x) { return x.id === id; });
                if (!target) return;
                target.type = vals.type === "PELANGGARAN" ? "PELANGGARAN" : "PRESTASI";
                target.points = Math.max(1, Number(vals.points) || 10);
                target.category = vals.category || "Kedisiplinan / Akademik";
                target.desc = vals.desc;
              }, "Edit E-Poin BK", p.studentName);
              u.toast("Poin BK Diperbarui", p.studentName + " (" + (vals.type === "PELANGGARAN" ? "-" : "+") + vals.points + ")", "TERSIMPAN");
            }
          });
        } else {
          ctx.editBkId = id;
          ctx.render();
        }
      });
    });

    root.querySelectorAll("[data-del-bk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-bk");
        var p = st.bkPoints.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Catatan E-Poin BK", "Hapus catatan poin BK milik \"" + (p ? p.studentName : id) + "\"?", function () {
          S.mutate(function (s) { s.bkPoints = s.bkPoints.filter(function (x) { return x.id !== id; }); if (ctx.editBkId === id) ctx.editBkId = null; }, "Hapus Poin BK", id);
          ui().toast("Poin BK Dihapus", p ? p.studentName : id, "HAPUS");
        }, "Hapus");
      });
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

    var btnCancelJrn = root.querySelector("#btnCancelEditJrn");
    if (btnCancelJrn) btnCancelJrn.addEventListener("click", function () { ctx.editJrnId = null; ctx.render(); });

    var jForm = root.querySelector("#jurnalForm");
    if (jForm) jForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var eId = ctx.editJrnId;
      ctx.editJrnId = null;
      S.mutate(function (s) {
        var rec = {
          id: eId || S.uid("jrn"), date: root.querySelector("#jDate").value,
          className: root.querySelector("#jCls").value.trim(), subject: root.querySelector("#jSubj").value.trim(),
          topic: root.querySelector("#jTopic").value.trim(), note: root.querySelector("#jNote").value.trim()
        };
        if (eId) s.journals = s.journals.map(function (x) { return x.id === eId ? rec : x; });
        else s.journals.unshift(rec);
      }, eId ? "Edit Jurnal Mengajar" : "Tambah Jurnal Mengajar");
    });

    root.querySelectorAll("[data-edit-jrn]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-jrn");
        var j = st.journals.find(function (x) { return x.id === id; });
        var u = ui();
        if (j && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Jurnal Mengajar — " + j.date,
            fields: [
              { id: "date", label: "Tanggal", type: "date", value: j.date },
              { id: "className", label: "Kelas & Jam Ke-", value: j.className, required: true },
              { id: "subject", label: "Mata Pelajaran", value: j.subject, required: true, full: true },
              { id: "topic", label: "Materi & TP yang Diajarkan", value: j.topic, required: true, full: true },
              { id: "note", label: "Catatan Kendala & Refleksi", type: "textarea", value: j.note || "", full: true }
            ],
            onSave: function (vals, setErr) {
              if (!vals.topic || !vals.className) { setErr("Kelas dan Materi wajib diisi."); return false; }
              S.mutate(function (s) {
                var target = s.journals.find(function (x) { return x.id === id; });
                if (!target) return;
                target.date = vals.date || target.date;
                target.className = vals.className;
                target.subject = vals.subject || target.subject;
                target.topic = vals.topic;
                target.note = vals.note || "";
              }, "Edit Jurnal Mengajar", vals.topic);
              u.toast("Jurnal Mengajar Diperbarui", vals.className + " • " + vals.topic, "TERSIMPAN");
            }
          });
        } else {
          ctx.editJrnId = id;
          ctx.render();
        }
      });
    });

    root.querySelectorAll("[data-del-jrn]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-jrn");
        var j = st.journals.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Jurnal Mengajar", "Hapus catatan jurnal \"" + (j ? j.topic : id) + "\"?", function () {
          S.mutate(function (s) { s.journals = s.journals.filter(function (x) { return x.id !== id; }); if (ctx.editJrnId === id) ctx.editJrnId = null; }, "Hapus Jurnal Mengajar", id);
          ui().toast("Jurnal Dihapus", j ? j.topic : id, "HAPUS");
        }, "Hapus");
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
  // 7. WAKA AKADEMIK PRO: BEL PER HARI (SEN-KAM / JUMAT / SABTU / RAMADAN),
  // JADWAL ANTI-BENTROK 3-ARAH, AUTO-SOLVER, VALIDASI JTM, PENGGANTI, ASC & XLSX
  // =========================================================================
  OpsModules.waka = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var sub = ctx.subTab || "jadwal";
    if (["bel", "jadwal", "solver", "jtm", "ekspor"].indexOf(sub) < 0) sub = "jadwal";
    var wb = st.wakaBell || {};
    var cfg = st.wakaConfig || { minJtm: 24, maxJtm: 40, skNumber: "" };
    var activeDays = S.activeWakaDays(wb);
    var conflicts = S.detectScheduleConflicts(st.wakaSchedule);
    var jtmSummaries = S.buildJtmSummaries();

    var html = '<div class="ws-subtabs">' +
      '<button type="button" class="ws-subtab ' + (sub === "bel" ? "is-active" : "") + '" data-sub="bel">1. Preset Bel (Sen-Kam / Jumat / Sabtu / Ramadan)</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "jadwal" ? "is-active" : "") + '" data-sub="jadwal">2. Jadwal Anti-Bentrok &amp; Impor aSc (' + st.wakaSchedule.length + ')</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "solver" ? "is-active" : "") + '" data-sub="solver">3. Auto-Solver Otomatis (' + (st.wakaLoads || []).length + ')</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "jtm" ? "is-active" : "") + '" data-sub="jtm">4. Validasi JTM &amp; Guru Izin</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "ekspor" ? "is-active" : "") + '" data-sub="ekspor">5. Excel .xlsx &amp; SK JTM PDF</button>' +
      '</div>';

    if (sub === "bel") {
      var previewPreset = ctx.wakaBellPreview || "normal";
      var previewSlots = S.bellSlotsForPreset(wb, previewPreset);
      html += '<form id="wakaBellForm" class="panel-card" style="margin-bottom:14px;">' +
        '<h4>Pengaturan Tabel Jam / Bel Terpisah per Hari &amp; Mode Ramadan</h4>' +
        '<div class="grid-3" style="margin-top:10px;">' +
        '<div class="sub-card"><h5>A. Normal (Senin – Kamis)</h5>' +
        '<div class="field-group"><label class="field-label">Jam Mulai</label><input id="wbStart" class="input" value="' + S.esc(wb.startHm || "07:00") + '" /></div>' +
        '<div class="grid-2"><div class="field-group"><label class="field-label">Mnt / JP</label><input id="wbJp" type="number" class="input" value="' + (wb.jpMinutes || 40) + '" min="20" max="60" /></div>' +
        '<div class="field-group"><label class="field-label">Total JP</label><input id="wbTot" type="number" class="input" value="' + (wb.totalPeriods || 8) + '" min="4" max="12" /></div></div>' +
        '<div class="grid-2"><div class="field-group"><label class="field-label">Ist.1 stlh JP</label><input id="wbB1A" type="number" class="input" value="' + (wb.break1After || 4) + '" min="0" max="10" /></div>' +
        '<div class="field-group"><label class="field-label">Mnt Ist.1</label><input id="wbB1M" type="number" class="input" value="' + (wb.break1Min || 15) + '" min="0" max="45" /></div></div>' +
        '<div class="grid-2"><div class="field-group"><label class="field-label">Ist.2 stlh JP</label><input id="wbB2A" type="number" class="input" value="' + (wb.break2After || 6) + '" min="0" max="10" /></div>' +
        '<div class="field-group"><label class="field-label">Mnt Ist.2</label><input id="wbB2M" type="number" class="input" value="' + (wb.break2Min || 15) + '" min="0" max="45" /></div></div>' +
        '<label style="display:flex;align-items:center;gap:8px;font-size:0.8rem;margin-top:4px;"><input type="checkbox" id="wbCer" ' + (wb.includeCeremony ? "checked" : "") + ' /> Upacara / Pembiasaan Pagi (30 mnt)</label></div>' +

        '<div class="sub-card"><h5>B. Khusus Hari Jumat (Durasi Pendek)</h5>' +
        '<div class="field-group"><label class="field-label">Mulai Jumat</label><input id="wbFStart" class="input" value="' + S.esc(wb.fridayStartHm || "07:00") + '" /></div>' +
        '<div class="grid-2"><div class="field-group"><label class="field-label">Mnt / JP Jumat</label><input id="wbFJp" type="number" class="input" value="' + (wb.fridayJpMin || 35) + '" min="20" max="60" /></div>' +
        '<div class="field-group"><label class="field-label">Total JP Jumat</label><input id="wbFTot" type="number" class="input" value="' + (wb.fridayTotalPeriods || 5) + '" min="3" max="10" /></div></div>' +
        '<div class="grid-2"><div class="field-group"><label class="field-label">Istirahat stlh JP</label><input id="wbFBA" type="number" class="input" value="' + (wb.fridayBreakAfter || 2) + '" min="0" max="8" /></div>' +
        '<div class="field-group"><label class="field-label">Durasi Istirahat</label><input id="wbFBM" type="number" class="input" value="' + (wb.fridayBreakMin || 15) + '" min="0" max="45" /></div></div></div>' +

        '<div class="sub-card"><h5>C. Khusus Sabtu &amp; Mode Ramadan</h5>' +
        '<div class="field-group"><label class="field-label">Mulai Sabtu</label><input id="wbSStart" class="input" value="' + S.esc(wb.saturdayStartHm || "07:00") + '" /></div>' +
        '<div class="grid-2"><div class="field-group"><label class="field-label">Mnt / JP Sabtu</label><input id="wbSJp" type="number" class="input" value="' + (wb.saturdayJpMin || 35) + '" min="20" max="60" /></div>' +
        '<div class="field-group"><label class="field-label">Total JP Sabtu</label><input id="wbSTot" type="number" class="input" value="' + (wb.saturdayTotalPeriods || 6) + '" min="3" max="10" /></div></div>' +
        '<label style="display:flex;align-items:center;gap:8px;font-size:0.8rem;margin:6px 0;"><input type="checkbox" id="wbRamadan" ' + (wb.ramadanEnabled ? "checked" : "") + ' /> <strong>Aktifkan Mode Ramadan</strong></label>' +
        '<div class="grid-3"><input id="wbRStart" class="input" value="' + S.esc(wb.ramadanStartHm || "07:30") + '" title="Jam Mulai Ramadan" />' +
        '<input id="wbRJp" type="number" class="input" value="' + (wb.ramadanJpMin || 30) + '" title="Menit/JP Ramadan" />' +
        '<input id="wbRBrk" type="number" class="input" value="' + (wb.ramadanBreakMin || 15) + '" title="Istirahat Ramadan" /></div>' +
        '<label style="display:flex;align-items:center;gap:8px;font-size:0.8rem;margin-top:8px;"><input type="checkbox" id="wbFiveDay" ' + (wb.fiveDayWeek ? "checked" : "") + ' /> Sekolah 5 Hari (Senin–Jumat saja)</label></div>' +
        '</div>' +
        '<div class="grid-2" style="margin-top:10px;align-items:end;">' +
        '<div class="field-group" style="margin-bottom:0;"><label class="field-label">Daftar Kelas Resmi (pisahkan koma)</label><input id="wbClasses" class="input" value="' + S.esc((wb.classesList || ["VII-A", "VII-B", "VIII-A"]).join(", ")) + '" /></div>' +
        '<button type="submit" class="btn-primary">' + ico("checkCircle", 15) + ' Simpan &amp; Terapkan Preset Bel</button>' +
        '</div></form>' +
        '<div class="panel-card"><h4>Pratinjau Struktur Waktu per Hari</h4>' +
        '<div class="ws-subtabs" style="margin-top:8px;">' +
        [["normal", "Senin–Kamis"], ["jumat", "Khusus Jumat"], ["sabtu", "Khusus Sabtu"], ["ramadan", "Mode Ramadan"]].map(function (p) {
          return '<button type="button" class="ws-subtab ' + (previewPreset === p[0] ? "is-active" : "") + '" data-bell-prev="' + p[0] + '">' + p[1] + '</button>';
        }).join("") +
        '</div><div class="table-wrap"><table class="data-table"><thead><tr><th>Rentang Waktu</th><th>Periode / Kegiatan</th><th>Jenis</th></tr></thead><tbody>' +
        previewSlots.map(function (sl) {
          return '<tr><td><strong>' + S.esc(sl.timeRange) + '</strong></td><td>' + S.esc(sl.label) + '</td><td><span class="badge ' + (sl.type === "PELAJARAN" ? "badge-ok" : "badge-warn") + '">' + S.esc(sl.type) + '</span></td></tr>';
        }).join("") +
        '</tbody></table></div></div>';
    } else if (sub === "solver") {
      var loads = st.wakaLoads || [];
      var unav = st.wakaUnavailabilities || [];
      var editLoad = ctx.editLoadId ? loads.find(function (x) { return x.id === ctx.editLoadId; }) : null;
      if (ctx.editLoadId && !editLoad) ctx.editLoadId = null;

      html += '<div class="grid-2" style="margin-bottom:14px;">' +
        '<form id="loadForm" class="panel-card ' + (editLoad ? "edit-form-active" : "") + '">' +
        (editLoad ? '<div class="edit-banner"><span>Edit Beban Ajar: ' + S.esc(editLoad.teacher) + '</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditLoad">Batal</button></div>' : "") +
        '<h4>' + (editLoad ? "Edit Beban Mengajar Auto-Solver" : "1. Input Beban Mengajar Guru – Kelas – Mapel") + '</h4>' +
        '<div class="grid-2">' +
        '<div class="field-group"><label class="field-label">Nama Guru</label><input id="ldTeacher" class="input" required value="' + S.esc(editLoad ? editLoad.teacher : (st.school.teacherName || "Ilyas, S.Pd.")) + '" /></div>' +
        '<div class="field-group"><label class="field-label">Mata Pelajaran</label><input id="ldSubj" class="input" required value="' + S.esc(editLoad ? editLoad.subject : (st.school.defaultSubject || "IPA")) + '" /></div>' +
        '<div class="field-group"><label class="field-label">Kelas</label><input id="ldCls" class="input" required value="' + S.esc(editLoad ? editLoad.className : "VII-A") + '" /></div>' +
        '<div class="field-group"><label class="field-label">Ruang / Lab (Opsional)</label><input id="ldRoom" class="input" value="' + S.esc(editLoad ? editLoad.room : "R. VII-A") + '" /></div>' +
        '<div class="field-group"><label class="field-label">Total JP / Minggu</label><input id="ldTot" type="number" class="input" min="1" max="20" value="' + (editLoad ? editLoad.totalJp : 4) + '" /></div>' +
        '<div class="field-group"><label class="field-label">Ukuran Blok JP</label><select id="ldBlk" class="select">' +
        [1, 2, 3].map(function (b) { return '<option value="' + b + '" ' + ((editLoad ? editLoad.blockSize : 2) === b ? "selected" : "") + '>' + b + ' JP per temu</option>'; }).join("") +
        '</select></div></div>' +
        '<div style="display:flex;gap:8px;flex-wrap:wrap;">' +
        '<button type="submit" class="btn-primary btn-sm">' + ico(editLoad ? "checkCircle" : "plus", 14) + (editLoad ? " Simpan Beban" : " Tambah Beban Ajar") + '</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPullLoads">Tarik Beban dari Jadwal Eksisting</button>' +
        '</div></form>' +
        '<div class="panel-card"><h4>2. Jalankan Auto-Solver Bebas Bentrok</h4>' +
        '<p style="font-size:0.8rem;color:var(--text-muted);margin:6px 0 10px;">Total paket: <strong>' + loads.length + '</strong> • Total beban: <strong>' + loads.reduce(function (a, b) { return a + (Number(b.totalJp) || 2); }, 0) + ' JP</strong>. Mematuhi hari aktif (' + activeDays.length + ' hari) &amp; jadwal tidak tersedia guru.</p>' +
        '<label style="display:flex;align-items:center;gap:8px;font-size:0.82rem;margin-bottom:10px;"><input type="checkbox" id="chkKeepLocked" checked /> Pertahankan slot jadwal yang dikunci (Lock)</label>' +
        '<button type="button" class="btn-primary" id="btnRunAutoSolver" style="width:100%;">' + ico("sparkles", 16) + ' Generate Jadwal Otomatis Sekali Klik</button>' +
        (ctx.solverReport ? '<div class="sub-card" style="margin-top:10px;font-size:0.8rem;"><strong>' + S.esc(ctx.solverReport.summary) + '</strong>' + (ctx.solverReport.unplaced.length ? '<br><span style="color:var(--danger)">Belum muat: ' + S.esc(ctx.solverReport.unplaced.join(", ")) + '</span>' : "") + '</div>' : "") +
        '<hr style="border:none;border-top:1px solid var(--border);margin:12px 0;">' +
        '<h5>Hari / Jam Tidak Tersedia Guru</h5>' +
        '<form id="uaForm" style="display:flex;gap:6px;flex-wrap:wrap;margin-top:6px;">' +
        '<input id="uaTeacher" class="input" style="flex:1 1 130px;" placeholder="Nama Guru" value="' + S.esc(st.staff[0] ? st.staff[0].name : "") + '" />' +
        '<select id="uaDay" class="select" style="width:100px;">' + activeDays.map(function (d) { return '<option>' + d + '</option>'; }).join("") + '</select>' +
        '<input id="uaPer" type="number" class="input" style="width:74px;" value="0" min="0" max="10" title="0 = seharian" />' +
        '<button type="submit" class="btn-outline btn-sm">Tambah</button></form>' +
        '<div style="margin-top:8px;">' + unav.map(function (u) {
          return '<div class="sub-card" style="padding:6px 10px;margin-bottom:4px;display:flex;justify-content:space-between;align-items:center;font-size:0.78rem;">' +
            '<span>' + S.esc(u.teacher) + ' • ' + S.esc(u.day) + ' (' + (Number(u.period) === 0 ? "Seharian" : "JP " + u.period) + ')</span>' +
            '<button type="button" class="btn-danger btn-sm" data-del-ua="' + S.esc(u.id) + '">Hapus</button></div>';
        }).join("") + '</div></div></div>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Guru</th><th>Mapel &amp; Kelas</th><th>Beban / Blok</th><th>Ruang</th><th>Aksi</th></tr></thead><tbody>' +
        (loads.length ? loads.map(function (l) {
          return '<tr><td><strong>' + S.esc(l.teacher) + '</strong></td><td>' + S.esc(l.subject + " • " + l.className) + '</td><td>' + l.totalJp + ' JP (Blok ' + l.blockSize + ' JP)</td><td>' + S.esc(l.room || "-") + '</td>' +
            '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-load="' + S.esc(l.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-load="' + S.esc(l.id) + '">' + ico("trash", 13) + ' Hapus</button></div></td></tr>';
        }).join("") : '<tr><td colspan="5" style="text-align:center;padding:16px;">Belum ada daftar beban mengajar. Tambah beban atau klik "Tarik Beban dari Jadwal Eksisting".</td></tr>') +
        '</tbody></table></div>';
    } else if (sub === "jtm") {
      var minJtm = Number(cfg.minJtm) || 24, maxJtm = Number(cfg.maxJtm) || 40;
      var absDay = ctx.subAbsDay || activeDays[0];
      var absTeacher = ctx.subAbsTeacher || (jtmSummaries[0] ? jtmSummaries[0].teacher : "");
      var affectedSlots = absTeacher ? st.wakaSchedule.filter(function (w) { return w.day === absDay && w.teacher.toLowerCase() === absTeacher.toLowerCase(); }).sort(function (a, b) { return a.period - b.period; }) : [];
      var subs = st.substitutes || [];
      var editSub = ctx.editSubId ? subs.find(function (x) { return x.id === ctx.editSubId; }) : null;
      if (ctx.editSubId && !editSub) ctx.editSubId = null;

      html += '<div class="grid-2" style="margin-bottom:14px;">' +
        '<div class="panel-card"><h4>Validasi Beban JTM Guru (' + minJtm + '–' + maxJtm + ' JP)</h4>' +
        '<form id="jtmLimitForm" style="display:flex;gap:8px;align-items:end;margin:8px 0 12px;flex-wrap:wrap;">' +
        '<div class="field-group" style="margin:0;width:90px;"><label class="field-label">Min JP</label><input id="jtmMinInp" type="number" class="input" value="' + minJtm + '" min="1" max="48" /></div>' +
        '<div class="field-group" style="margin:0;width:90px;"><label class="field-label">Max JP</label><input id="jtmMaxInp" type="number" class="input" value="' + maxJtm + '" min="12" max="60" /></div>' +
        '<button type="submit" class="btn-outline btn-sm">Set Ambang JTM</button></form>' +
        (jtmSummaries.length ? jtmSummaries.map(function (t) {
          var cls = t.totalJp >= minJtm && t.totalJp <= maxJtm ? "badge-ok" : t.totalJp > maxJtm ? "badge-danger" : "badge-warn";
          var statusTxt = t.totalJp >= minJtm && t.totalJp <= maxJtm ? "Ideal (" + minJtm + "-" + maxJtm + " JP)" : t.totalJp > maxJtm ? "Kelebihan > " + maxJtm + " JP" : "Kurang < " + minJtm + " JP";
          return '<div class="sub-card" style="margin-bottom:8px;">' +
            '<div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">' +
            '<strong>' + S.esc(t.teacher) + '</strong><span class="badge ' + cls + '">' + t.totalJp + ' JP • ' + statusTxt + '</span></div>' +
            '<div style="font-size:0.78rem;color:var(--text-muted);margin:4px 0 8px;">Mapel: ' + S.esc(t.subjects.join(", ")) + ' • Kelas: ' + S.esc(t.classes.join(", ")) + '</div>' +
            '<button type="button" class="btn-outline btn-sm" data-wa-teacher="' + S.esc(t.teacher) + '">' + ico("message", 13) + ' Kirim Jadwal Lengkap ke WA</button></div>';
        }).join("") : '<div class="sub-card">Belum ada jadwal guru tersimpan.</div>') +
        '</div>' +
        '<div class="panel-card"><h4>Deteksi Guru Izin &amp; Penugasan Pengganti</h4>' +
        '<div class="grid-2" style="margin-top:8px;">' +
        '<div class="field-group"><label class="field-label">Hari Guru Izin</label><select id="subAbsDaySel" class="select">' + activeDays.map(function (d) { return '<option ' + (d === absDay ? "selected" : "") + '>' + d + '</option>'; }).join("") + '</select></div>' +
        '<div class="field-group"><label class="field-label">Guru Berhalangan</label><select id="subAbsTeacherSel" class="select">' +
        (jtmSummaries.length ? jtmSummaries.map(function (t) { return '<option ' + (t.teacher === absTeacher ? "selected" : "") + '>' + S.esc(t.teacher) + '</option>'; }).join("") : '<option value="">Belum ada guru terjadwal</option>') +
        '</select></div></div>' +
        '<div class="field-group"><label class="field-label">Alasan Izin / Cuti</label><input id="subReasonInp" class="input" value="' + S.esc(ctx.subReason || "Izin / Dinas Luar") + '" /></div>' +
        (affectedSlots.length ? affectedSlots.map(function (sl) {
          var tRange = S.timeRangeForWakaEntry(sl, wb);
          var frees = S.findFreeTeachersForSlot(sl.day, sl.period, sl.jp, sl.teacher, sl.subject);
          return '<div class="sub-card" style="margin-bottom:8px;">' +
            '<strong>' + S.esc(sl.className) + ' • ' + S.esc(sl.subject) + ' (JP ' + sl.period + ', ' + S.esc(tRange) + ')</strong>' +
            '<div style="font-size:0.75rem;color:var(--text-muted);margin:4px 0 6px;">Guru kosong di jam ini (★ = mapel sama):</div>' +
            (frees.length ? '<div class="action-row">' + frees.slice(0, 5).map(function (f) {
              return '<button type="button" class="btn-outline btn-sm" data-assign-sub-slot="' + S.esc(sl.id) + '" data-sub-teacher="' + S.esc(f.teacher) + '">' + (f.sameSubject ? "★ " : "") + S.esc(f.teacher.split(",")[0]) + ' + WA</button>';
            }).join("") + '</div>' : '<span style="font-size:0.76rem;color:var(--danger);">Semua guru sedang mengajar di jam ini.</span>') +
            '</div>';
        }).join("") : '<div class="sub-card">' + (absTeacher ? S.esc(absTeacher) + ' tidak memiliki jadwal pada hari ' + S.esc(absDay) + '.' : "Tambahkan jadwal terlebih dahulu.") + '</div>') +
        '</div></div>' +
        (editSub ? '<form id="editSubForm" class="sub-card edit-form-active" style="margin-bottom:12px;"><div class="edit-banner"><span>Edit Catatan Pengganti</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditSub">Batal</button></div><div class="grid-3"><input id="esSubT" class="input" value="' + S.esc(editSub.substituteTeacher) + '" required /><input id="esReason" class="input" value="' + S.esc(editSub.reason) + '" /><button type="submit" class="btn-primary btn-sm">Simpan Pengganti</button></div></form>' : "") +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Tanggal &amp; Jam</th><th>Guru Izin</th><th>Pengganti</th><th>Kelas &amp; Mapel</th><th>Aksi</th></tr></thead><tbody>' +
        (subs.length ? subs.map(function (sb) {
          return '<tr><td>' + S.esc(sb.date) + '<br><small>' + S.esc(sb.day + " • " + sb.periodLabel + " (" + sb.timeRange + ")") + '</small></td><td><strong>' + S.esc(sb.absentTeacher) + '</strong><br><small>' + S.esc(sb.reason) + '</small></td><td><strong>' + S.esc(sb.substituteTeacher) + '</strong></td><td>' + S.esc(sb.className + " • " + sb.subject + " (" + sb.jp + " JP)") + '</td>' +
            '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-sub="' + S.esc(sb.id) + '">' + ico("edit", 13) + ' Edit</button><button type="button" class="btn-danger btn-sm" data-del-sub="' + S.esc(sb.id) + '">' + ico("trash", 13) + ' Hapus</button></div></td></tr>';
        }).join("") : '<tr><td colspan="5" style="text-align:center;padding:14px;">Belum ada penugasan guru pengganti.</td></tr>') +
        '</tbody></table></div>';
    } else if (sub === "ekspor") {
      html += '<div class="grid-2">' +
        '<div class="panel-card"><h4>Ekspor Matriks Jadwal Excel (.xlsx) 4-Sheet</h4>' +
        '<p style="font-size:0.8rem;color:var(--text-muted);margin:8px 0 12px;">Menghasilkan file Excel <strong>.xlsx</strong> asli offline berisi 4 sheet: <em>Matriks Per Kelas</em>, <em>Matriks Per Guru</em>, <em>Rekap JTM Guru</em>, dan <em>Preset Bel Senin–Kamis/Jumat/Sabtu</em>.</p>' +
        '<div style="display:flex;flex-wrap:wrap;gap:8px;">' +
        '<button type="button" class="btn-primary" id="btnExportWakaXlsx">' + ico("table", 15) + ' Unduh Matriks Excel (.xlsx)</button>' +
        '<button type="button" class="btn-outline" id="btnPrintMasterPdf">' + ico("printer", 15) + ' Cetak PDF Jadwal Induk &amp; Bel</button>' +
        '</div></div>' +
        '<form id="skJtmForm" class="panel-card"><h4>Cetak SK Pembagian Tugas Mengajar PDF Resmi</h4>' +
        '<div class="grid-2" style="margin-top:8px;">' +
        '<div class="field-group"><label class="field-label">Nomor SK Resmi</label><input id="skNumInp" class="input" value="' + S.esc(cfg.skNumber || ("421.3/001/SK-JTM/" + (st.school.academicYear || "2026-2027"))) + '" /></div>' +
        '<div class="field-group"><label class="field-label">Tanggal Penetapan SK</label><input id="skDateInp" type="date" class="input" value="' + S.todayIso() + '" /></div>' +
        '</div>' +
        '<p style="font-size:0.78rem;color:var(--text-muted);margin-bottom:10px;">Otomatis menarik ' + jtmSummaries.length + ' guru (Nama, NIP, Mapel, Rombel, Total JTM) beserta Menimbang/Mengingat/Memutuskan, tanda tangan Kepala Sekolah, watermark &amp; QR verifikasi.</p>' +
        '<button type="submit" class="btn-primary">' + ico("printer", 15) + ' Cetak SK Pembagian Tugas PDF</button>' +
        '</form></div>';
    } else {
      var editWk = ctx.editWakaId ? st.wakaSchedule.find(function (x) { return x.id === ctx.editWakaId; }) : null;
      if (ctx.editWakaId && !editWk) ctx.editWakaId = null;
      var dayFilter = ctx.wakaDayFilter || "Semua";
      var clsFilter = ctx.wakaClassFilter || "Semua";
      var allClasses = Array.from(new Set((wb.classesList || []).concat(st.wakaSchedule.map(function (w) { return w.className; })).filter(Boolean))).sort();
      var dayOrd = { Senin: 1, Selasa: 2, Rabu: 3, Kamis: 4, Jumat: 5, Sabtu: 6 };
      var visibleSched = st.wakaSchedule.filter(function (w) {
        return (dayFilter === "Semua" || w.day === dayFilter) && (clsFilter === "Semua" || w.className === clsFilter);
      }).slice().sort(function (a, b) {
        return (dayOrd[a.day] || 9) - (dayOrd[b.day] || 9) || Number(a.period) - Number(b.period) || String(a.className).localeCompare(String(b.className));
      });

      html += '<div class="grid-2" style="margin-bottom:14px;">' +
        '<form id="wakaForm" class="panel-card ' + (editWk ? "edit-form-active" : "") + '">' +
        (editWk ? '<div class="edit-banner"><span>Mengedit Jadwal: ' + S.esc(editWk.day + " JP " + editWk.period + " — " + editWk.teacher) + '</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditWk">Batal Edit</button></div>' : "") +
        '<h4>' + (editWk ? "Edit Slot Jadwal Mengajar" : "Tambah Slot Jadwal Anti-Bentrok 3-Arah (Guru • Kelas • Ruang)") + '</h4>' +
        '<div class="grid-3">' +
        '<div class="field-group"><label class="field-label">Hari</label><select id="wkDay" class="select">' +
        ["Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"].map(function (d) { return '<option ' + ((editWk ? editWk.day : "Senin") === d ? "selected" : "") + '>' + d + '</option>'; }).join("") +
        '</select></div>' +
        '<div class="field-group"><label class="field-label">JP Ke-</label><input id="wkPeriod" type="number" class="input" value="' + (editWk ? editWk.period : 1) + '" min="1" max="12" /></div>' +
        '<div class="field-group"><label class="field-label">Jumlah JP</label><input id="wkJp" type="number" class="input" value="' + (editWk ? editWk.jp : 2) + '" min="1" max="6" /></div>' +
        '<div class="field-group"><label class="field-label">Guru</label><input id="wkTeacher" class="input" value="' + S.esc(editWk ? editWk.teacher : (st.school.teacherName || "Ilyas, S.Pd.")) + '" required /></div>' +
        '<div class="field-group"><label class="field-label">Mapel</label><input id="wkSubj" class="input" value="' + S.esc(editWk ? editWk.subject : (st.school.defaultSubject || "IPA")) + '" required /></div>' +
        '<div class="field-group"><label class="field-label">Kelas</label><input id="wkClass" class="input" value="' + S.esc(editWk ? editWk.className : "VII-A") + '" required /></div>' +
        '</div>' +
        '<div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">' +
        '<input id="wkRoom" class="input" style="width:130px;" value="' + S.esc(editWk ? editWk.room : "R. VII-A") + '" placeholder="Ruang / Lab" />' +
        '<label style="display:flex;align-items:center;gap:5px;font-size:0.78rem;"><input type="checkbox" id="wkLock" ' + (editWk && editWk.locked ? "checked" : "") + ' /> Kunci Slot</label>' +
        '<button type="submit" class="btn-primary btn-sm">' + ico(editWk ? "checkCircle" : "plus", 14) + (editWk ? " Simpan Perubahan" : " Cek Bentrok &amp; Tambah") + '</button>' +
        '</div></form>' +
        '<div class="panel-card"><h4>Impor Jadwal dari aSc Timetables / CSV / Excel (.xlsx)</h4>' +
        '<p style="font-size:0.8rem;color:var(--text-muted);margin:6px 0 10px;">Impor file <code>.csv</code>, <code>.tsv</code>, atau <code>.xlsx</code> (kolom Hari/Day, Jam/Period, JP, Kelas, Mapel, Guru, Ruang) tanpa input ulang.</p>' +
        '<div style="display:flex;gap:8px;flex-wrap:wrap;">' +
        '<label class="btn-primary btn-sm" style="cursor:pointer;">' + ico("upload", 14) + ' Impor aSc CSV / .xlsx<input type="file" id="wkImportFile" accept=".csv,.tsv,.txt,.xlsx" style="display:none;" /></label>' +
        '<button type="button" class="btn-outline btn-sm" id="btnDlWkTpl">' + ico("download", 14) + ' Unduh Template CSV</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnGoEx">' + ico("table", 14) + ' Ekspor Excel / SK PDF</button>' +
        '</div>' +
        '<div style="margin-top:10px;display:flex;gap:6px;flex-wrap:wrap;">' +
        '<select id="wkFilterDay" class="select" style="width:130px;"><option value="Semua">Semua Hari</option>' + ["Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"].map(function (d) { return '<option ' + (dayFilter === d ? "selected" : "") + '>' + d + '</option>'; }).join("") + '</select>' +
        '<select id="wkFilterCls" class="select" style="width:130px;"><option value="Semua">Semua Kelas</option>' + allClasses.map(function (c) { return '<option ' + (clsFilter === c ? "selected" : "") + '>' + S.esc(c) + '</option>'; }).join("") + '</select>' +
        '</div></div></div>' +
        (conflicts.length ? '<div class="sub-card" style="border-color:var(--danger);margin-bottom:12px;"><strong>Peringatan Bentrok Jadwal (' + conflicts.length + '):</strong><br>' + conflicts.map(function (c) { return "• " + S.esc(c); }).join("<br>") + '</div>' : '<div class="sub-card" style="margin-bottom:12px;color:var(--ok);font-weight:700;">Status Jadwal: 0 Bentrok (Guru, Kelas &amp; Ruang Aman).</div>') +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Hari / JP &amp; Waktu</th><th>Guru</th><th>Mapel &amp; Kelas</th><th>Ruang</th><th>Aksi</th></tr></thead><tbody>' +
        (visibleSched.length ? visibleSched.map(function (w) {
          var tRange = S.timeRangeForWakaEntry(w, wb);
          return '<tr><td><strong>' + S.esc(w.day) + '</strong> JP ' + w.period + (w.jp > 1 ? '–' + (Number(w.period) + Number(w.jp) - 1) : '') + ' (' + w.jp + ' JP)<br><small style="color:var(--text-muted)">' + S.esc(tRange) + '</small></td>' +
            '<td>' + S.esc(w.teacher) + '</td><td>' + S.esc(w.subject + " • " + w.className) + (w.locked ? ' <span class="badge">Locked</span>' : '') + '</td><td>' + S.esc(w.room || "-") + '</td>' +
            '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-wk="' + S.esc(w.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-outline btn-sm" data-lock-wk="' + S.esc(w.id) + '">' + ico("lock", 13) + (w.locked ? " Buka" : " Kunci") + '</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-wk="' + S.esc(w.id) + '">' + ico("trash", 13) + ' Hapus</button></div></td></tr>';
        }).join("") : '<tr><td colspan="5" style="text-align:center;padding:16px;">Belum ada jadwal sesuai filter.</td></tr>') +
        '</tbody></table></div>';
    }

    root.innerHTML = html;

    root.querySelectorAll("[data-sub]").forEach(function (b) {
      b.addEventListener("click", function () { ctx.setSubTab(b.getAttribute("data-sub")); });
    });
    root.querySelectorAll("[data-bell-prev]").forEach(function (b) {
      b.addEventListener("click", function () { ctx.wakaBellPreview = b.getAttribute("data-bell-prev"); ctx.render(); });
    });

    var bellForm = root.querySelector("#wakaBellForm");
    if (bellForm) bellForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var classes = root.querySelector("#wbClasses").value.split(",").map(function (c) { return c.trim(); }).filter(Boolean);
      S.mutate(function (s) {
        s.wakaBell = {
          startHm: root.querySelector("#wbStart").value.trim() || "07:00",
          jpMinutes: Math.min(60, Math.max(20, Number(root.querySelector("#wbJp").value) || 40)),
          totalPeriods: Math.min(12, Math.max(4, Number(root.querySelector("#wbTot").value) || 8)),
          break1After: Number(root.querySelector("#wbB1A").value) || 0,
          break1Min: Number(root.querySelector("#wbB1M").value) || 0,
          break2After: Number(root.querySelector("#wbB2A").value) || 0,
          break2Min: Number(root.querySelector("#wbB2M").value) || 0,
          includeCeremony: !!root.querySelector("#wbCer").checked,
          fridayStartHm: root.querySelector("#wbFStart").value.trim() || "07:00",
          fridayJpMin: Math.min(60, Math.max(20, Number(root.querySelector("#wbFJp").value) || 35)),
          fridayTotalPeriods: Math.min(10, Math.max(3, Number(root.querySelector("#wbFTot").value) || 5)),
          fridayBreakAfter: Number(root.querySelector("#wbFBA").value) || 0,
          fridayBreakMin: Number(root.querySelector("#wbFBM").value) || 0,
          saturdayStartHm: root.querySelector("#wbSStart").value.trim() || "07:00",
          saturdayJpMin: Math.min(60, Math.max(20, Number(root.querySelector("#wbSJp").value) || 35)),
          saturdayTotalPeriods: Math.min(10, Math.max(3, Number(root.querySelector("#wbSTot").value) || 6)),
          saturdayBreakAfter: 3,
          saturdayBreakMin: 15,
          ramadanEnabled: !!root.querySelector("#wbRamadan").checked,
          ramadanStartHm: root.querySelector("#wbRStart").value.trim() || "07:30",
          ramadanJpMin: Math.min(45, Math.max(20, Number(root.querySelector("#wbRJp").value) || 30)),
          ramadanBreakMin: Number(root.querySelector("#wbRBrk").value) || 15,
          fiveDayWeek: !!root.querySelector("#wbFiveDay").checked,
          classesList: classes.length ? Array.from(new Set(classes)) : ["VII-A"],
          mode: root.querySelector("#wbRamadan").checked ? "Mode Ramadan" : "Normal"
        };
      }, "Simpan Preset Bel Per Hari");
      ui().toast("Preset Bel Disimpan", "Struktur waktu Senin–Kamis, Jumat, Sabtu" + (root.querySelector("#wbRamadan").checked ? " & Mode Ramadan" : "") + " aktif.", "BEL PER HARI");
    });

    var btnCancelWk = root.querySelector("#btnCancelEditWk");
    if (btnCancelWk) btnCancelWk.addEventListener("click", function () { ctx.editWakaId = null; ctx.render(); });

    var wkForm = root.querySelector("#wakaForm");
    if (wkForm) wkForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var editId = ctx.editWakaId;
      var item = {
        id: editId || S.uid("wk"),
        day: root.querySelector("#wkDay").value,
        period: Math.min(12, Math.max(1, Number(root.querySelector("#wkPeriod").value) || 1)),
        jp: Math.min(6, Math.max(1, Number(root.querySelector("#wkJp").value) || 1)),
        teacher: root.querySelector("#wkTeacher").value.trim(),
        subject: root.querySelector("#wkSubj").value.trim(),
        className: root.querySelector("#wkClass").value.trim(),
        room: root.querySelector("#wkRoom").value.trim(),
        locked: !!root.querySelector("#wkLock").checked
      };
      var clashes = S.conflictsForCandidate(item, st.wakaSchedule);
      if (clashes.length) {
        ui().toast("Bentrok 3-Arah Terdeteksi", clashes.join(" | "), "BENTROK");
        return;
      }
      ctx.editWakaId = null;
      S.mutate(function (s) {
        if (editId) s.wakaSchedule = s.wakaSchedule.map(function (x) { return x.id === editId ? item : x; });
        else s.wakaSchedule.push(item);
        if (s.wakaBell && Array.isArray(s.wakaBell.classesList) && s.wakaBell.classesList.indexOf(item.className) < 0) {
          s.wakaBell.classesList.push(item.className);
        }
      }, editId ? "Edit Jadwal Waka" : "Tambah Jadwal Waka", item.day + " JP " + item.period + " - " + item.teacher);
      ui().toast("Slot Jadwal Disimpan", item.day + " JP " + item.period + " (" + item.className + " • " + item.subject + ")", "JADWAL");
    });

    root.querySelectorAll("[data-edit-wk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-wk");
        var w = st.wakaSchedule.find(function (x) { return x.id === id; });
        var u = ui();
        if (w && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Slot Jadwal — " + w.day + " JP " + w.period,
            fields: [
              { id: "day", label: "Hari", type: "select", value: w.day, options: ["Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"] },
              { id: "period", label: "JP Ke-", type: "number", min: 1, max: 12, value: w.period },
              { id: "jp", label: "Jumlah JP", type: "number", min: 1, max: 6, value: w.jp || 1 },
              { id: "room", label: "Ruang / Lab", value: w.room || "" },
              { id: "teacher", label: "Guru Pengajar", value: w.teacher, required: true, full: true },
              { id: "subject", label: "Mata Pelajaran", value: w.subject, required: true },
              { id: "className", label: "Kelas / Rombel", value: w.className, required: true },
              { id: "locked", label: "Kunci Slot Auto-Solver", type: "checkbox", value: !!w.locked, checkLabel: "Kunci slot ini agar tidak dipindah oleh Auto-Solver", full: true }
            ],
            onSave: function (vals, setErr) {
              if (!vals.teacher || !vals.subject || !vals.className) {
                setErr("Guru, Mata Pelajaran, dan Kelas wajib diisi.");
                return false;
              }
              var cand = {
                id: w.id,
                day: vals.day || w.day,
                period: Math.min(12, Math.max(1, Number(vals.period) || 1)),
                jp: Math.min(6, Math.max(1, Number(vals.jp) || 1)),
                teacher: vals.teacher,
                subject: vals.subject,
                className: vals.className,
                room: vals.room || "",
                locked: !!vals.locked
              };
              var clashes = S.conflictsForCandidate(cand, S.getState().wakaSchedule);
              if (clashes.length) {
                setErr("BENTROK 3-ARAH: " + clashes.join("; "));
                return false;
              }
              S.mutate(function (s) {
                s.wakaSchedule = s.wakaSchedule.map(function (x) { return x.id === w.id ? cand : x; });
                if (s.wakaBell && Array.isArray(s.wakaBell.classesList) && s.wakaBell.classesList.indexOf(cand.className) < 0) {
                  s.wakaBell.classesList.push(cand.className);
                }
              }, "Edit Jadwal Waka", cand.day + " JP " + cand.period + " - " + cand.teacher);
              u.toast("Jadwal Diperbarui", cand.day + " JP " + cand.period + " • " + cand.className + " (" + cand.subject + ")", "TERSIMPAN");
            }
          });
        } else {
          ctx.editWakaId = id;
          ctx.render();
        }
      });
    });
    root.querySelectorAll("[data-lock-wk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-lock-wk");
        S.mutate(function (s) {
          var it = s.wakaSchedule.find(function (x) { return x.id === id; });
          if (it) it.locked = !it.locked;
        }, "Toggle Kunci Slot Jadwal", id);
      });
    });
    root.querySelectorAll("[data-del-wk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-wk");
        var w = st.wakaSchedule.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Slot Jadwal", "Hapus slot " + (w ? (w.day + " JP " + w.period + " (" + w.subject + " • " + w.className + ")") : id) + "?", function () {
          S.mutate(function (s) { s.wakaSchedule = s.wakaSchedule.filter(function (x) { return x.id !== id; }); if (ctx.editWakaId === id) ctx.editWakaId = null; }, "Hapus Slot Jadwal", id);
          ui().toast("Slot Jadwal Dihapus", w ? (w.day + " JP " + w.period) : id, "HAPUS");
        }, "Hapus");
      });
    });

    var fDaySel = root.querySelector("#wkFilterDay");
    if (fDaySel) fDaySel.addEventListener("change", function () { ctx.wakaDayFilter = fDaySel.value; ctx.render(); });
    var fClsSel = root.querySelector("#wkFilterCls");
    if (fClsSel) fClsSel.addEventListener("change", function () { ctx.wakaClassFilter = fClsSel.value; ctx.render(); });
    var btnGoEx = root.querySelector("#btnGoEx");
    if (btnGoEx) btnGoEx.addEventListener("click", function () { ctx.setSubTab("ekspor"); });

    var btnTpl = root.querySelector("#btnDlWkTpl");
    if (btnTpl) btnTpl.addEventListener("click", function () {
      S.downloadBlob("Template_Jadwal_aSc_SIM_Sekolah.csv", S.sampleWakaCsvTemplate(), "text/csv;charset=utf-8");
      ui().toast("Template Diunduh", "Template_Jadwal_aSc_SIM_Sekolah.csv siap diisi atau diimpor ulang.", "CSV");
    });

    var impInp = root.querySelector("#wkImportFile");
    if (impInp) impInp.addEventListener("change", function (e) {
      var f = e.target.files && e.target.files[0];
      if (!f) return;
      var isXlsx = /\.xlsx$/i.test(f.name);
      var r = new FileReader();
      r.onload = async function () {
        try {
          var res = isXlsx
            ? S.parseWakaScheduleRows(await S.readXlsxRowsFromArrayBuffer(r.result))
            : S.parseWakaScheduleCsv(String(r.result || ""));
          if (!res.entries.length) { ui().toast("Impor Jadwal Kosong", "Tidak ada baris jadwal yang terbaca. Pastikan kolom Hari, Jam, Kelas, Mapel, Guru sesuai.", "INFO"); return; }
          S.mutate(function (s) {
            s.wakaSchedule = s.wakaSchedule.concat(res.entries);
            res.entries.forEach(function (it) {
              if (s.wakaBell && Array.isArray(s.wakaBell.classesList) && s.wakaBell.classesList.indexOf(it.className) < 0) {
                s.wakaBell.classesList.push(it.className);
              }
            });
          }, "Impor Jadwal aSc/CSV", res.entries.length + " sesi diimpor (dilewati: " + res.skipped + ")");
          ui().toast("Impor Jadwal Berhasil", res.entries.length + " sesi jadwal masuk" + (res.skipped ? " (" + res.skipped + " dilewati)" : "") + ".", "IMPOR");
        } catch (err) { ui().toast("Gagal Impor Jadwal", err.message, "ERROR"); }
      };
      if (isXlsx) r.readAsArrayBuffer(f); else r.readAsText(f);
    });

    // Subtab Auto-Solver handlers
    var btnCancelLoad = root.querySelector("#btnCancelEditLoad");
    if (btnCancelLoad) btnCancelLoad.addEventListener("click", function () { ctx.editLoadId = null; ctx.render(); });

    var loadForm = root.querySelector("#loadForm");
    if (loadForm) loadForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var editId = ctx.editLoadId;
      ctx.editLoadId = null;
      S.mutate(function (s) {
        if (!Array.isArray(s.wakaLoads)) s.wakaLoads = [];
        var rec = {
          id: editId || S.uid("ld"),
          teacher: root.querySelector("#ldTeacher").value.trim(),
          subject: root.querySelector("#ldSubj").value.trim(),
          className: root.querySelector("#ldCls").value.trim(),
          room: root.querySelector("#ldRoom").value.trim(),
          totalJp: Math.min(20, Math.max(1, Number(root.querySelector("#ldTot").value) || 2)),
          blockSize: Math.min(4, Math.max(1, Number(root.querySelector("#ldBlk").value) || 2))
        };
        if (editId) s.wakaLoads = s.wakaLoads.map(function (x) { return x.id === editId ? rec : x; });
        else s.wakaLoads.push(rec);
      }, editId ? "Edit Beban Ajar" : "Tambah Beban Ajar");
    });

    root.querySelectorAll("[data-edit-load]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-load");
        var ld = (st.wakaLoads || []).find(function (x) { return x.id === id; });
        var u = ui();
        if (ld && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Beban Ajar — " + ld.teacher,
            fields: [
              { id: "teacher", label: "Nama Guru", value: ld.teacher, required: true },
              { id: "subject", label: "Mata Pelajaran", value: ld.subject, required: true },
              { id: "className", label: "Kelas / Rombel", value: ld.className, required: true },
              { id: "room", label: "Ruang / Lab", value: ld.room || "" },
              { id: "totalJp", label: "Total JP / Minggu", type: "number", min: 1, max: 20, value: ld.totalJp || 4 },
              { id: "blockSize", label: "Ukuran Blok JP", type: "select", value: String(ld.blockSize || 2), options: [["1", "1 JP"], ["2", "2 JP"], ["3", "3 JP"], ["4", "4 JP"]] }
            ],
            onSave: function (vals, setErr) {
              if (!vals.teacher || !vals.subject || !vals.className) { setErr("Guru, Mapel, dan Kelas wajib diisi."); return false; }
              S.mutate(function (s) {
                s.wakaLoads = (s.wakaLoads || []).map(function (x) {
                  return x.id === id ? {
                    id: id, teacher: vals.teacher, subject: vals.subject, className: vals.className,
                    room: vals.room || "", totalJp: Math.min(20, Math.max(1, Number(vals.totalJp) || 2)),
                    blockSize: Math.min(4, Math.max(1, Number(vals.blockSize) || 2))
                  } : x;
                });
              }, "Edit Beban Ajar", vals.teacher);
              u.toast("Beban Ajar Diperbarui", vals.teacher + " • " + vals.subject + " (" + vals.totalJp + " JP)", "TERSIMPAN");
            }
          });
        } else {
          ctx.editLoadId = id;
          ctx.render();
        }
      });
    });
    root.querySelectorAll("[data-del-load]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-load");
        var ld = (st.wakaLoads || []).find(function (x) { return x.id === id; });
        ui().confirm("Hapus Beban Mengajar", "Hapus beban ajar \"" + (ld ? ld.teacher + " — " + ld.subject + " (" + ld.className + ")" : id) + "\"?", function () {
          S.mutate(function (s) { s.wakaLoads = (s.wakaLoads || []).filter(function (x) { return x.id !== id; }); if (ctx.editLoadId === id) ctx.editLoadId = null; });
          ui().toast("Beban Dihapus", ld ? ld.teacher : id, "HAPUS");
        }, "Hapus");
      });
    });

    var btnPullLoads = root.querySelector("#btnPullLoads");
    if (btnPullLoads) btnPullLoads.addEventListener("click", function () {
      if (!st.wakaSchedule.length) { ui().toast("Jadwal Kosong", "Belum ada jadwal untuk ditarik menjadi daftar beban.", "INFO"); return; }
      var grp = {};
      st.wakaSchedule.forEach(function (w) {
        var k = w.teacher.toLowerCase() + "|" + w.subject.toLowerCase() + "|" + w.className.toLowerCase();
        if (!grp[k]) grp[k] = { id: S.uid("ld"), teacher: w.teacher, subject: w.subject, className: w.className, totalJp: 0, blockSize: Math.min(3, Math.max(1, Number(w.jp) || 2)), room: w.room || "" };
        grp[k].totalJp += Number(w.jp) || 1;
      });
      var list = Object.keys(grp).map(function (k) { return grp[k]; });
      S.mutate(function (s) { s.wakaLoads = list; }, "Tarik Beban dari Jadwal", list.length + " paket");
      ui().toast("Beban Ajar Ditarik", list.length + " paket beban berhasil ditarik dari jadwal eksisting.", "SINKRON");
    });

    var uaForm = root.querySelector("#uaForm");
    if (uaForm) uaForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var tc = root.querySelector("#uaTeacher").value.trim();
      if (!tc) return;
      S.mutate(function (s) {
        if (!Array.isArray(s.wakaUnavailabilities)) s.wakaUnavailabilities = [];
        s.wakaUnavailabilities.push({ id: S.uid("ua"), teacher: tc, day: root.querySelector("#uaDay").value, period: Number(root.querySelector("#uaPer").value) || 0 });
      });
    });
    root.querySelectorAll("[data-del-ua]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-ua");
        ui().confirm("Hapus Batasan Guru", "Hapus aturan jam tidak tersedia ini?", function () {
          S.mutate(function (s) { s.wakaUnavailabilities = (s.wakaUnavailabilities || []).filter(function (x) { return x.id !== id; }); });
        }, "Hapus");
      });
    });

    var btnRunSolver = root.querySelector("#btnRunAutoSolver");
    if (btnRunSolver) btnRunSolver.addEventListener("click", function () {
      var loads = st.wakaLoads || [];
      if (!loads.length) { ui().toast("Daftar Beban Kosong", "Tambahkan beban mengajar atau klik Tarik Beban dari Jadwal terlebih dahulu.", "INFO"); return; }
      var keepLocked = !!root.querySelector("#chkKeepLocked").checked;
      var res = S.solveWakaTimetable(loads, keepLocked);
      ctx.solverReport = { summary: res.placedBlocks + "/" + res.totalBlocks + " blok berhasil disusun (0 bentrok).", unplaced: res.unplacedLoads };
      S.mutate(function (s) {
        s.wakaSchedule = res.generatedEntries;
        res.generatedEntries.forEach(function (it) {
          if (s.wakaBell && Array.isArray(s.wakaBell.classesList) && s.wakaBell.classesList.indexOf(it.className) < 0) s.wakaBell.classesList.push(it.className);
        });
      }, "Jalankan Auto-Solver", ctx.solverReport.summary);
      ui().toast("Auto-Solver Selesai", ctx.solverReport.summary, "AUTO-SOLVER");
    });

    // Subtab Validasi JTM & Guru Pengganti
    var jtmLimitForm = root.querySelector("#jtmLimitForm");
    if (jtmLimitForm) jtmLimitForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var minV = Math.min(48, Math.max(1, Number(root.querySelector("#jtmMinInp").value) || 24));
      var maxV = Math.max(minV, Number(root.querySelector("#jtmMaxInp").value) || 40);
      S.mutate(function (s) { s.wakaConfig = Object.assign({}, s.wakaConfig, { minJtm: minV, maxJtm: maxV }); }, "Ubah Ambang JTM", minV + "-" + maxV + " JP");
    });

    root.querySelectorAll("[data-wa-teacher]").forEach(function (b) {
      b.addEventListener("click", function () {
        var tName = b.getAttribute("data-wa-teacher");
        var sum = jtmSummaries.find(function (x) { return x.teacher === tName; });
        var rows = st.wakaSchedule.filter(function (w) { return w.teacher === tName; }).sort(function (a, b) { return a.period - b.period; });
        var msg = "*JADWAL MENGAJAR — " + (st.school.schoolName || "SIM Sekolah") + "*\nGuru: " + tName + " (" + (sum ? sum.totalJp : 0) + " JP/mgg)\n" +
          rows.map(function (r) { return "• " + r.day + " JP " + r.period + " (" + S.timeRangeForWakaEntry(r, wb) + "): " + r.subject + " - " + r.className + (r.room ? " [" + r.room + "]" : ""); }).join("\n");
        var phone = (sum && sum.phone ? sum.phone : "").replace(/\D/g, "").replace(/^0/, "62");
        window.open("https://wa.me/" + (phone || "628315882350") + "?text=" + encodeURIComponent(msg), "_blank");
      });
    });

    var subAbsDaySel = root.querySelector("#subAbsDaySel");
    if (subAbsDaySel) subAbsDaySel.addEventListener("change", function () { ctx.subAbsDay = subAbsDaySel.value; ctx.render(); });
    var subAbsTeacherSel = root.querySelector("#subAbsTeacherSel");
    if (subAbsTeacherSel) subAbsTeacherSel.addEventListener("change", function () { ctx.subAbsTeacher = subAbsTeacherSel.value; ctx.render(); });
    var subReasonInp = root.querySelector("#subReasonInp");
    if (subReasonInp) subReasonInp.addEventListener("input", function () { ctx.subReason = subReasonInp.value; });

    root.querySelectorAll("[data-assign-sub-slot]").forEach(function (b) {
      b.addEventListener("click", function () {
        var sl = st.wakaSchedule.find(function (x) { return x.id === b.getAttribute("data-assign-sub-slot"); });
        var subT = b.getAttribute("data-sub-teacher");
        if (!sl || !subT) return;
        var tRange = S.timeRangeForWakaEntry(sl, wb);
        var reason = (root.querySelector("#subReasonInp") ? root.querySelector("#subReasonInp").value.trim() : "") || "Izin";
        S.mutate(function (s) {
          if (!Array.isArray(s.substitutes)) s.substitutes = [];
          s.substitutes.unshift({
            id: S.uid("sub"), date: S.todayIso(), day: sl.day, periodLabel: "JP " + sl.period,
            timeRange: tRange, absentTeacher: sl.teacher, reason: reason,
            substituteTeacher: subT, subject: sl.subject, className: sl.className, jp: sl.jp
          });
        }, "Tugaskan Guru Pengganti", sl.teacher + " -> " + subT + " (" + sl.className + ")");
        var stMember = st.staff.find(function (x) { return x.name.toLowerCase() === subT.toLowerCase(); });
        var phone = (stMember && stMember.phone ? stMember.phone : "").replace(/\D/g, "").replace(/^0/, "62");
        var msg = "*PENUGASAN GURU PENGGANTI — " + (st.school.schoolName || "SIM Sekolah") + "*\nYth. " + subT + ", mohon menggantikan " + sl.teacher + " (" + reason + ").\nHari/Jam: " + sl.day + " JP " + sl.period + " (" + tRange + ")\nKelas/Mapel: " + sl.className + " - " + sl.subject + " (" + sl.jp + " JP).";
        window.open("https://wa.me/" + (phone || "628315882350") + "?text=" + encodeURIComponent(msg), "_blank");
      });
    });

    var btnCancelSub = root.querySelector("#btnCancelEditSub");
    if (btnCancelSub) btnCancelSub.addEventListener("click", function () { ctx.editSubId = null; ctx.render(); });
    var editSubForm = root.querySelector("#editSubForm");
    if (editSubForm) editSubForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var id = ctx.editSubId;
      ctx.editSubId = null;
      S.mutate(function (s) {
        s.substitutes = (s.substitutes || []).map(function (x) {
          return x.id === id ? Object.assign({}, x, { substituteTeacher: root.querySelector("#esSubT").value.trim(), reason: root.querySelector("#esReason").value.trim() }) : x;
        });
      }, "Edit Catatan Pengganti", id);
    });
    root.querySelectorAll("[data-edit-sub]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-sub");
        var sb = (st.substitutes || []).find(function (x) { return x.id === id; });
        var u = ui();
        if (sb && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Penugasan Guru Pengganti — " + sb.absentTeacher,
            fields: [
              { id: "substituteTeacher", label: "Nama Guru Pengganti", value: sb.substituteTeacher, required: true, full: true },
              { id: "reason", label: "Alasan Izin / Cuti", value: sb.reason || "", full: true },
              { id: "subject", label: "Mata Pelajaran", value: sb.subject },
              { id: "className", label: "Kelas", value: sb.className }
            ],
            onSave: function (vals, setErr) {
              if (!vals.substituteTeacher) { setErr("Nama guru pengganti wajib diisi."); return false; }
              S.mutate(function (s) {
                s.substitutes = (s.substitutes || []).map(function (x) {
                  return x.id === id ? Object.assign({}, x, {
                    substituteTeacher: vals.substituteTeacher,
                    reason: vals.reason || "",
                    subject: vals.subject || x.subject,
                    className: vals.className || x.className
                  }) : x;
                });
              }, "Edit Catatan Pengganti", vals.substituteTeacher);
              u.toast("Penugasan Pengganti Diperbarui", sb.absentTeacher + " -> " + vals.substituteTeacher, "TERSIMPAN");
            }
          });
        } else {
          ctx.editSubId = id;
          ctx.render();
        }
      });
    });
    root.querySelectorAll("[data-del-sub]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-sub");
        ui().confirm("Hapus Guru Pengganti", "Hapus catatan penugasan guru pengganti ini?", function () {
          S.mutate(function (s) { s.substitutes = (s.substitutes || []).filter(function (x) { return x.id !== id; }); });
          ui().toast("Catatan Pengganti Dihapus", "Data penugasan dihapus.", "HAPUS");
        }, "Hapus");
      });
    });

    // Subtab Ekspor Excel .xlsx & SK JTM PDF Resmi
    var btnXlsx = root.querySelector("#btnExportWakaXlsx");
    if (btnXlsx) btnXlsx.addEventListener("click", function () { S.exportWakaXlsx(); });

    var btnMasterPdf = root.querySelector("#btnPrintMasterPdf");
    if (btnMasterPdf) btnMasterPdf.addEventListener("click", function () {
      var tbl = '<h4>1. Distribusi Jadwal Pelajaran Resmi</h4><table class="rpt"><thead><tr><th>Hari</th><th>JP &amp; Waktu</th><th>Kelas</th><th>Mapel</th><th>Guru</th><th>Ruang</th></tr></thead><tbody>' +
        st.wakaSchedule.map(function (w) { return '<tr><td>' + S.esc(w.day) + '</td><td>JP ' + w.period + ' (' + S.esc(S.timeRangeForWakaEntry(w, wb)) + ')</td><td>' + S.esc(w.className) + '</td><td>' + S.esc(w.subject) + '</td><td>' + S.esc(w.teacher) + '</td><td>' + S.esc(w.room || "-") + '</td></tr>'; }).join("") +
        '</tbody></table>';
      S.openPrintReport({ title: "Jadwal Pelajaran Induk & Preset Bel Resmi", docType: "WAKA AKADEMIK", qrPayload: "SIMSEKOLAH|ARSIP:JADWAL|NPSN:" + (st.school.npsn || "-"), bodyHtml: tbl });
    });

    var skForm = root.querySelector("#skJtmForm");
    if (skForm) skForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var skNo = root.querySelector("#skNumInp").value.trim() || "421.3/001/SK-JTM/2026";
      var skDt = root.querySelector("#skDateInp").value || S.todayIso();
      S.mutate(function (s) { s.wakaConfig = Object.assign({}, s.wakaConfig, { skNumber: skNo }); }, "Cetak SK JTM PDF", skNo);
      var minJ = Number(cfg.minJtm) || 24, maxJ = Number(cfg.maxJtm) || 40;
      var body = '<p style="text-align:center;"><strong>Nomor: ' + S.esc(skNo) + '</strong></p>' +
        '<p><strong>MENIMBANG:</strong> Bahwa dalam rangka kelancaran proses pembelajaran di ' + S.esc(st.school.schoolName || "Satuan Pendidikan") + ' Tahun Pelajaran ' + S.esc(st.school.academicYear || "2026/2027") + ', perlu menetapkan Pembagian Tugas Mengajar Guru.<br>' +
        '<strong>MENGINGAT:</strong> UU No. 20 Tahun 2003 dan Permendikdasmen Kurikulum &amp; Standar Proses Tahun 2025.<br>' +
        '<strong>MEMUTUSKAN:</strong> Menugaskan guru di bawah ini melaksanakan pembelajaran sesuai beban JTM standar (' + minJ + '–' + maxJ + ' JP/minggu) terhitung tanggal ' + S.esc(skDt) + '.</p>' +
        '<table class="rpt"><thead><tr><th>No</th><th>Nama Guru</th><th>NIP</th><th>Mapel Diampu</th><th>Kelas / Rombel</th><th>Total JTM</th><th>Status</th></tr></thead><tbody>' +
        jtmSummaries.map(function (t, i) {
          var stLbl = t.totalJp >= minJ && t.totalJp <= maxJ ? "Ideal" : t.totalJp > maxJ ? "Kelebihan" : "Kurang";
          return '<tr><td>' + (i + 1) + '</td><td><strong>' + S.esc(t.teacher) + '</strong></td><td>' + S.esc(t.nip || "-") + '</td><td>' + S.esc(t.subjects.join(", ")) + '</td><td>' + S.esc(t.classes.join(", ")) + '</td><td><strong>' + t.totalJp + ' JP</strong></td><td>' + stLbl + '</td></tr>';
        }).join("") +
        '<tr><td colspan="5"><strong>TOTAL JTM KESELURUHAN</strong></td><td><strong>' + jtmSummaries.reduce(function (a, b) { return a + b.totalJp; }, 0) + ' JP</strong></td><td><strong>' + jtmSummaries.length + ' Guru</strong></td></tr>' +
        '</tbody></table>';
      S.openPrintReport({ title: "Surat Keputusan Pembagian Tugas Mengajar (SK JTM)", docType: "SK KEPALA SEKOLAH", qrPayload: "SIMSEKOLAH|ARSIP:SK_JTM|NO:" + skNo + "|NPSN:" + (st.school.npsn || "-"), bodyHtml: body });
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
      var editDisp = ctx.editDispId ? st.dispositions.find(function (x) { return x.id === ctx.editDispId; }) : null;
      if (ctx.editDispId && !editDisp) ctx.editDispId = null;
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
        '<button type="button" class="btn-outline btn-sm" data-tpl-surat="Surat Tugas Dinas Guru">Surat Tugas Dinas PDF</button>' +
        '</div></div>' +
        '<form id="dispForm" class="panel-card ' + (editDisp ? "edit-form-active" : "") + '">' +
        (editDisp ? '<div class="edit-banner"><span>Mengedit Surat: ' + S.esc(editDisp.mailNumber) + '</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditDisp">Batal</button></div>' : "") +
        '<h4>' + (editDisp ? "Edit Disposisi Surat" : "Input Surat Masuk &amp; E-Disposisi") + '</h4>' +
        '<div class="grid-2"><input id="dMailNo" class="input" value="' + S.esc(editDisp ? editDisp.mailNumber : "") + '" placeholder="No. Surat Masuk" /><input id="dSender" class="input" value="' + S.esc(editDisp ? editDisp.sender : "") + '" placeholder="Pengirim / Dinas" /></div>' +
        '<div class="grid-2" style="margin-top:8px;"><input id="dSubj" class="input" required value="' + S.esc(editDisp ? editDisp.subject : "") + '" placeholder="Perihal Surat" /><input id="dTarget" class="input" value="' + S.esc(editDisp ? editDisp.target : "Waka Kurikulum") + '" placeholder="Tujuan Disposisi" /></div>' +
        '<button type="submit" class="btn-primary btn-sm" style="margin-top:8px;">' + ico(editDisp ? "checkCircle" : "plus", 14) + (editDisp ? " Simpan Perubahan Disposisi" : " Simpan Disposisi") + '</button></form></div>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>No. Surat</th><th>Perihal &amp; Pengirim</th><th>Tujuan</th><th>Status</th><th>Aksi</th></tr></thead><tbody>' +
        (st.dispositions.length ? st.dispositions.map(function (d) {
          return '<tr><td>' + S.esc(d.mailNumber) + '</td><td><strong>' + S.esc(d.subject) + '</strong><br><small>' + S.esc(d.sender) + '</small></td><td>' + S.esc(d.target) + '</td>' +
            '<td><span class="badge">' + S.esc(d.status) + '</span></td>' +
            '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-adv-disp="' + S.esc(d.id) + '">Lanjut Status</button>' +
            '<button type="button" class="btn-outline btn-sm" data-edit-disp="' + S.esc(d.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-disp="' + S.esc(d.id) + '">' + ico("trash", 13) + ' Hapus</button></div></td></tr>';
        }).join("") : '<tr><td colspan="5" style="text-align:center;padding:16px;">Belum ada agenda surat disposisi.</td></tr>') +
        '</tbody></table></div>';
    } else if (sub === "bos") {
      var editFin = ctx.editFinId ? st.financeEntries.find(function (x) { return x.id === ctx.editFinId; }) : null;
      if (ctx.editFinId && !editFin) ctx.editFinId = null;
      var masuk = st.financeEntries.filter(function (f) { return f.type === "MASUK"; }).reduce(function (a, b) { return a + Number(b.amount || 0); }, 0);
      var keluar = st.financeEntries.filter(function (f) { return f.type === "KELUAR"; }).reduce(function (a, b) { return a + Number(b.amount || 0); }, 0);
      html += '<div class="grid-kpi">' +
        '<div class="kpi-box"><div class="kpi-label">Total Pemasukan</div><div class="kpi-val">' + S.formatRupiah(masuk) + '</div></div>' +
        '<div class="kpi-box"><div class="kpi-label">Total Pengeluaran</div><div class="kpi-val">' + S.formatRupiah(keluar) + '</div></div>' +
        '<div class="kpi-box"><div class="kpi-label">Saldo Kas BOS/Komite</div><div class="kpi-val">' + S.formatRupiah(masuk - keluar) + '</div></div>' +
        '</div>' +
        '<form id="finForm" class="sub-card ' + (editFin ? "edit-form-active" : "") + '" style="margin-bottom:12px;">' +
        (editFin ? '<div class="edit-banner"><span>Mengedit Transaksi Kas BOS: ' + S.esc(editFin.desc) + '</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditFin">Batal Edit</button></div>' : "") +
        '<h4>' + (editFin ? "Edit Transaksi BKU" : "Catat Transaksi BKU &amp; Cetak Kuitansi Terbilang") + '</h4>' +
        '<div class="grid-3">' +
        '<select id="fType" class="select"><option value="MASUK" ' + (editFin && editFin.type === "MASUK" ? "selected" : "") + '>Pemasukan (+)</option><option value="KELUAR" ' + (editFin && editFin.type === "KELUAR" ? "selected" : "") + '>Pengeluaran (-)</option></select>' +
        '<input id="fCat" class="input" value="' + S.esc(editFin ? editFin.category : "Dana BOS") + '" placeholder="Kategori" />' +
        '<input id="fAmt" type="number" class="input" required value="' + (editFin ? editFin.amount : "") + '" placeholder="Nominal (Rp)" min="1" />' +
        '</div><div class="grid-2" style="margin-top:8px;">' +
        '<input id="fDesc" class="input" required value="' + S.esc(editFin ? editFin.desc : "") + '" placeholder="Uraian transaksi..." />' +
        '<input id="fParty" class="input" value="' + S.esc(editFin ? editFin.party : "") + '" placeholder="Penyetor / Penerima" />' +
        '</div><div style="display:flex;gap:8px;margin-top:8px;flex-wrap:wrap;">' +
        '<button type="submit" class="btn-primary btn-sm">' + ico(editFin ? "checkCircle" : "plus", 14) + (editFin ? " Simpan Perubahan Transaksi" : " Simpan Transaksi") + '</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintBku">' + ico("printer", 14) + ' Cetak Laporan BKU PDF</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnExportBkuCsv">Ekspor CSV BKU</button>' +
        '</div></form>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Tanggal</th><th>Uraian &amp; Pihak</th><th>Nominal</th><th>Aksi</th></tr></thead><tbody>' +
        st.financeEntries.map(function (f) {
          return '<tr><td>' + S.esc(f.date) + '</td><td><strong>' + S.esc(f.desc) + '</strong><br><small>' + S.esc(f.category + " • " + (f.party || "-")) + '</small></td>' +
            '<td style="font-weight:700;color:' + (f.type === "MASUK" ? "var(--ok)" : "var(--danger)") + '">' + (f.type === "MASUK" ? "+ " : "- ") + S.formatRupiah(f.amount) + '</td>' +
            '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-kuitansi="' + S.esc(f.id) + '">Kuitansi PDF</button>' +
            '<button type="button" class="btn-outline btn-sm" data-edit-fin="' + S.esc(f.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-fin="' + S.esc(f.id) + '">' + ico("trash", 13) + ' Hapus</button></div></td></tr>';
        }).join("") + '</tbody></table></div>';
    } else if (sub === "sarpras") {
      var editSr = ctx.editSrId ? st.sarpras.find(function (x) { return x.id === ctx.editSrId; }) : null;
      if (ctx.editSrId && !editSr) ctx.editSrId = null;
      html += '<form id="sarForm" class="sub-card ' + (editSr ? "edit-form-active" : "") + '" style="margin-bottom:12px;">' +
        (editSr ? '<div class="edit-banner"><span>Mengedit Sarpras: ' + S.esc(editSr.name) + '</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditSr">Batal Edit</button></div>' : "") +
        '<h4>' + (editSr ? "Edit Inventaris Sarpras" : "Inventaris Sarana &amp; Prasarana Sekolah") + '</h4>' +
        '<div class="grid-3">' +
        '<input id="srName" class="input" required value="' + S.esc(editSr ? editSr.name : "") + '" placeholder="Nama Barang / Ruang" />' +
        '<input id="srQty" type="number" class="input" value="' + (editSr ? editSr.qty : 1) + '" min="1" />' +
        '<select id="srCond" class="select">' + ["Baik", "Rusak Ringan", "Rusak Berat"].map(function (c) { return '<option ' + (editSr && editSr.cond === c ? "selected" : "") + '>' + c + '</option>'; }).join("") + '</select>' +
        '</div><div style="display:flex;gap:8px;margin-top:8px;">' +
        '<button type="submit" class="btn-primary btn-sm">' + ico(editSr ? "checkCircle" : "plus", 14) + (editSr ? " Simpan Perubahan" : " Tambah Inventaris") + '</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintSarpras">Cetak Laporan Sarpras PDF</button>' +
        '</div></form>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Barang / Aset</th><th>Jumlah</th><th>Kondisi</th><th>Aksi</th></tr></thead><tbody>' +
        (st.sarpras.length ? st.sarpras.map(function (sr) {
          return '<tr><td><strong>' + S.esc(sr.name) + '</strong></td><td>' + sr.qty + '</td><td>' + S.esc(sr.cond) + '</td>' +
            '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-sr="' + S.esc(sr.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-sr="' + S.esc(sr.id) + '">' + ico("trash", 13) + ' Hapus</button></div></td></tr>';
        }).join("") : '<tr><td colspan="4" style="text-align:center;padding:16px;">Belum ada data sarpras.</td></tr>') + '</tbody></table></div>';
    } else {
      var editGtk = ctx.editGtkId ? st.staff.find(function (x) { return x.id === ctx.editGtkId; }) : null;
      if (ctx.editGtkId && !editGtk) ctx.editGtkId = null;
      html += '<form id="gtkForm" class="sub-card ' + (editGtk ? "edit-form-active" : "") + '" style="margin-bottom:12px;">' +
        (editGtk ? '<div class="edit-banner"><span>Mengedit Data GTK: ' + S.esc(editGtk.name) + '</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditGtk">Batal Edit</button></div>' : "") +
        '<h4>' + (editGtk ? "Edit Data Guru, Wali Kelas &amp; Tendik" : "Direktori Guru, Wali Kelas &amp; Tendik (GTK)") + '</h4>' +
        '<div class="grid-3">' +
        '<input id="gName" class="input" required value="' + S.esc(editGtk ? editGtk.name : "") + '" placeholder="Nama & Gelar" />' +
        '<input id="gNip" class="input" value="' + S.esc(editGtk ? editGtk.nip : "") + '" placeholder="NIP / NUPTK" />' +
        '<select id="gRole" class="select">' + ["Guru Mapel", "Wali Kelas", "Kepala Sekolah", "TAS / Tendik"].map(function (r) { return '<option ' + (editGtk && editGtk.role === r ? "selected" : "") + '>' + r + '</option>'; }).join("") + '</select>' +
        '<input id="gSubj" class="input" value="' + S.esc(editGtk ? editGtk.subject : "") + '" placeholder="Mapel / Unit" />' +
        '<input id="gWali" class="input" value="' + S.esc(editGtk ? editGtk.classWali : "") + '" placeholder="Wali Kelas (mis VII-A)" />' +
        '<input id="gPhone" class="input" value="' + S.esc(editGtk ? editGtk.phone : "") + '" placeholder="No. WhatsApp" />' +
        '</div><div style="display:flex;gap:8px;margin-top:8px;flex-wrap:wrap;">' +
        '<button type="submit" class="btn-primary btn-sm">' + ico(editGtk ? "checkCircle" : "plus", 14) + (editGtk ? " Simpan Perubahan GTK" : " Simpan GTK") + '</button>' +
        '<select id="gtkImportMode" class="select" style="width:155px;" title="Mode impor GTK"><option value="append">Impor: Tambah Baru</option><option value="replace">Impor: Ganti Semua</option></select>' +
        '<label class="btn-outline btn-sm" style="cursor:pointer;">' + ico("upload", 14) + ' Impor GTK CSV/XLSX<input type="file" id="gtkCsvInput" accept=".csv,.tsv,.txt,.xlsx" style="display:none;" /></label>' +
        '<button type="button" class="btn-outline btn-sm" id="btnDlGtkTpl">Template CSV</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnExportGtkCsv">Ekspor CSV GTK</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintGtkCards">' + ico("idCard", 14) + ' Cetak Kartu Pegawai QR PDF</button>' +
        '</div></form>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Nama &amp; NIP</th><th>Peran</th><th>Mapel / Wali</th><th>Aksi</th></tr></thead><tbody>' +
        st.staff.map(function (g) {
          return '<tr><td><strong>' + S.esc(g.name) + '</strong><br><small>NIP: ' + S.esc(g.nip || "-") + '</small></td>' +
            '<td><span class="badge">' + S.esc(g.role) + '</span></td><td>' + S.esc(g.subject || "-") + ' • Wali: ' + S.esc(g.classWali || "-") + '</td>' +
            '<td><div class="action-row">' +
            '<button type="button" class="btn-outline btn-sm" data-activate-gtk="' + S.esc(g.id) + '">Jadikan Aktif</button>' +
            '<button type="button" class="btn-outline btn-sm" data-edit-gtk="' + S.esc(g.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-gtk="' + S.esc(g.id) + '">' + ico("trash", 13) + ' Hapus</button>' +
            '</div></td></tr>';
        }).join("") + '</tbody></table></div>';
    }

    root.innerHTML = html;

    root.querySelectorAll("[data-sub]").forEach(function (b) {
      b.addEventListener("click", function () { ctx.setSubTab(b.getAttribute("data-sub")); });
    });

    var btnCancelGtk = root.querySelector("#btnCancelEditGtk");
    if (btnCancelGtk) btnCancelGtk.addEventListener("click", function () { ctx.editGtkId = null; ctx.render(); });

    var gtkForm = root.querySelector("#gtkForm");
    if (gtkForm) gtkForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var gId = ctx.editGtkId;
      var oldRec = gId ? st.staff.find(function (x) { return x.id === gId; }) : null;
      ctx.editGtkId = null;
      var rec = {
        id: gId || S.uid("gtk"), name: root.querySelector("#gName").value.trim(), nip: root.querySelector("#gNip").value.trim(),
        role: root.querySelector("#gRole").value, subject: root.querySelector("#gSubj").value.trim(),
        classWali: root.querySelector("#gWali").value.trim(), phone: root.querySelector("#gPhone").value.trim()
      };
      S.mutate(function (s) {
        if (gId) {
          s.staff = s.staff.map(function (x) { return x.id === gId ? rec : x; });
          if (oldRec && typeof S.updateStaffCascade === "function") S.updateStaffCascade(oldRec.name, rec);
        } else {
          s.staff.push(rec);
        }
      }, gId ? "Edit Data GTK" : "Tambah Data GTK", rec.name);
      ui().toast(gId ? "Data GTK Diperbarui" : "GTK Ditambahkan", rec.name, "GTK");
    });

    var btnDlGtkTpl = root.querySelector("#btnDlGtkTpl");
    if (btnDlGtkTpl) btnDlGtkTpl.addEventListener("click", function () {
      S.downloadBlob("template_impor_gtk.csv", S.sampleStaffCsvTemplate(), "text/csv;charset=utf-8");
      ui().toast("Template GTK Diunduh", "Gunakan file template_impor_gtk.csv untuk impor Guru & Tendik.", "CSV");
    });

    var gtkCsvInp = root.querySelector("#gtkCsvInput");
    if (gtkCsvInp) gtkCsvInp.addEventListener("change", function (e) {
      var file = e.target.files && e.target.files[0];
      if (!file) return;
      var mode = (root.querySelector("#gtkImportMode") && root.querySelector("#gtkImportMode").value) || "append";
      function applyStaff(parsed) {
        if (!parsed || !parsed.staff.length) {
          ui().toast("Impor GTK Kosong", "Tidak ada baris GTK valid ditemukan.", "INFO");
          return;
        }
        S.mutate(function (s) {
          if (mode === "replace") s.staff = parsed.staff.slice();
          else parsed.staff.forEach(function (g) { s.staff.push(g); });
        }, "Impor Data GTK", parsed.staff.length + " GTK");
        ui().toast("Impor GTK Berhasil", parsed.staff.length + " GTK berhasil diimpor (" + mode + ").", "IMPOR");
      }
      if (/\.xlsx$/i.test(file.name)) {
        file.arrayBuffer().then(function (buf) { return S.readXlsxRowsFromArrayBuffer(buf); }).then(function (rows) {
          applyStaff(S.parseStaffRows(rows));
        }).catch(function (err) { ui().toast("Gagal Baca Excel GTK", err.message, "ERROR"); });
      } else {
        var r = new FileReader();
        r.onload = function () { applyStaff(S.parseStaffCsv(String(r.result || ""))); };
        r.readAsText(file);
      }
    });

    root.querySelectorAll("[data-edit-gtk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-gtk");
        var g = st.staff.find(function (x) { return x.id === id; });
        var u = ui();
        if (g && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Data GTK — " + g.name,
            fields: [
              { id: "name", label: "Nama & Gelar", value: g.name, required: true, full: true },
              { id: "nip", label: "NIP / NUPTK", value: g.nip || "" },
              { id: "role", label: "Peran / Jabatan", type: "select", value: g.role, options: ["Guru Mapel", "Wali Kelas", "Kepala Sekolah", "TAS / Tendik"] },
              { id: "subject", label: "Mata Pelajaran / Unit", value: g.subject || "" },
              { id: "classWali", label: "Wali Kelas", value: g.classWali || "", placeholder: "VII-A" },
              { id: "phone", label: "No. WhatsApp", value: g.phone || "", full: true }
            ],
            onSave: function (vals, setErr) {
              if (!vals.name) { setErr("Nama GTK wajib diisi."); return false; }
              var rec = {
                id: g.id, name: vals.name, nip: vals.nip || "", role: vals.role || "Guru Mapel",
                subject: vals.subject || "", classWali: vals.classWali || "", phone: vals.phone || ""
              };
              S.mutate(function (s) {
                s.staff = s.staff.map(function (x) { return x.id === g.id ? rec : x; });
                if (typeof S.updateStaffCascade === "function") S.updateStaffCascade(g.name, rec);
              }, "Edit Data GTK", rec.name);
              if (global.SimAppRefreshIdentity) global.SimAppRefreshIdentity();
              u.toast("Data GTK Diperbarui", rec.name + " disinkronkan ke jadwal & profil kop sekolah.", "TERSIMPAN");
            }
          });
        } else {
          ctx.editGtkId = id;
          ctx.render();
        }
      });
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
        ui().toast("Profil Aktif Diperbarui", g.name + " ditetapkan sebagai " + (g.role === "Kepala Sekolah" ? "Kepala Sekolah" : "Guru") + " aktif di Kop Surat.", "AKTIF");
      });
    });

    root.querySelectorAll("[data-del-gtk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-gtk");
        var g = st.staff.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Data GTK", "Hapus \"" + (g ? g.name : id) + "\" dari direktori GTK?", function () {
          S.mutate(function (s) { s.staff = s.staff.filter(function (x) { return x.id !== id; }); if (ctx.editGtkId === id) ctx.editGtkId = null; }, "Hapus Data GTK", g ? g.name : id);
          ui().toast("GTK Dihapus", g ? g.name : id, "HAPUS");
        }, "Hapus");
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

    var btnCancelDisp = root.querySelector("#btnCancelEditDisp");
    if (btnCancelDisp) btnCancelDisp.addEventListener("click", function () { ctx.editDispId = null; ctx.render(); });

    var dForm = root.querySelector("#dispForm");
    if (dForm) dForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var dId = ctx.editDispId;
      ctx.editDispId = null;
      S.mutate(function (s) {
        var old = dId ? s.dispositions.find(function (x) { return x.id === dId; }) : null;
        var rec = {
          id: dId || S.uid("dsp"), mailNumber: root.querySelector("#dMailNo").value.trim() || "-",
          sender: root.querySelector("#dSender").value.trim() || "Eksternal",
          subject: root.querySelector("#dSubj").value.trim(), target: root.querySelector("#dTarget").value.trim(),
          status: old ? old.status : "Baru"
        };
        if (dId) s.dispositions = s.dispositions.map(function (x) { return x.id === dId ? rec : x; });
        else s.dispositions.unshift(rec);
      }, dId ? "Edit Disposisi Surat" : "Catat Disposisi Surat");
    });

    root.querySelectorAll("[data-edit-disp]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-disp");
        var d = st.dispositions.find(function (x) { return x.id === id; });
        var u = ui();
        if (d && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Disposisi Surat",
            fields: [
              { id: "mailNumber", label: "No. Surat Masuk", value: d.mailNumber },
              { id: "sender", label: "Pengirim / Dinas", value: d.sender },
              { id: "subject", label: "Perihal Surat", value: d.subject, required: true, full: true },
              { id: "target", label: "Tujuan Disposisi", value: d.target },
              { id: "status", label: "Status", type: "select", value: d.status, options: ["Baru", "Didisposisi", "Ditindaklanjuti", "Selesai"] }
            ],
            onSave: function (vals, setErr) {
              if (!vals.subject) { setErr("Perihal surat wajib diisi."); return false; }
              S.mutate(function (s) {
                s.dispositions = s.dispositions.map(function (x) {
                  return x.id === id ? { id: id, mailNumber: vals.mailNumber || "-", sender: vals.sender || "Eksternal", subject: vals.subject, target: vals.target || "Waka", status: vals.status || x.status } : x;
                });
              }, "Edit Disposisi Surat", vals.subject);
              u.toast("Disposisi Diperbarui", vals.subject, "TERSIMPAN");
            }
          });
        } else {
          ctx.editDispId = id;
          ctx.render();
        }
      });
    });
    root.querySelectorAll("[data-del-disp]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-disp");
        var d = st.dispositions.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Disposisi Surat", "Hapus agenda surat \"" + (d ? d.subject : id) + "\"?", function () {
          S.mutate(function (s) { s.dispositions = s.dispositions.filter(function (x) { return x.id !== id; }); if (ctx.editDispId === id) ctx.editDispId = null; });
          ui().toast("Surat Dihapus", d ? d.subject : id, "HAPUS");
        }, "Hapus");
      });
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

    var btnCancelFin = root.querySelector("#btnCancelEditFin");
    if (btnCancelFin) btnCancelFin.addEventListener("click", function () { ctx.editFinId = null; ctx.render(); });

    var fForm = root.querySelector("#finForm");
    if (fForm) fForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var fId = ctx.editFinId;
      ctx.editFinId = null;
      S.mutate(function (s) {
        var old = fId ? s.financeEntries.find(function (x) { return x.id === fId; }) : null;
        var rec = {
          id: fId || S.uid("fin"), date: old ? old.date : S.todayIso(), type: root.querySelector("#fType").value,
          category: root.querySelector("#fCat").value.trim(), amount: Number(root.querySelector("#fAmt").value) || 0,
          desc: root.querySelector("#fDesc").value.trim(), party: root.querySelector("#fParty").value.trim()
        };
        if (fId) s.financeEntries = s.financeEntries.map(function (x) { return x.id === fId ? rec : x; });
        else s.financeEntries.unshift(rec);
      }, fId ? "Edit Transaksi Kas BOS" : "Catat Transaksi Kas BOS");
    });

    root.querySelectorAll("[data-edit-fin]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-fin");
        var f = st.financeEntries.find(function (x) { return x.id === id; });
        var u = ui();
        if (f && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Transaksi Kas BOS — " + f.desc,
            fields: [
              { id: "type", label: "Jenis Transaksi", type: "select", value: f.type, options: [["MASUK", "Pemasukan (+)"], ["KELUAR", "Pengeluaran (-)"]] },
              { id: "category", label: "Kategori", value: f.category },
              { id: "amount", label: "Nominal (Rp)", type: "number", min: 1, value: f.amount, required: true },
              { id: "party", label: "Penyetor / Penerima", value: f.party || "" },
              { id: "desc", label: "Uraian Transaksi", value: f.desc, required: true, full: true }
            ],
            onSave: function (vals, setErr) {
              if (!vals.desc || Number(vals.amount) <= 0) { setErr("Uraian dan nominal > 0 wajib diisi."); return false; }
              S.mutate(function (s) {
                s.financeEntries = s.financeEntries.map(function (x) {
                  return x.id === id ? Object.assign({}, x, { type: vals.type, category: vals.category, amount: Number(vals.amount), party: vals.party, desc: vals.desc }) : x;
                });
              }, "Edit Transaksi Kas BOS", vals.desc);
              u.toast("Transaksi BKU Diperbarui", vals.desc + " (" + S.formatRupiah(vals.amount) + ")", "TERSIMPAN");
            }
          });
        } else {
          ctx.editFinId = id;
          ctx.render();
        }
      });
    });
    root.querySelectorAll("[data-del-fin]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-fin");
        var f = st.financeEntries.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Transaksi BKU", "Hapus transaksi \"" + (f ? f.desc : id) + "\"?", function () {
          S.mutate(function (s) { s.financeEntries = s.financeEntries.filter(function (x) { return x.id !== id; }); if (ctx.editFinId === id) ctx.editFinId = null; });
          ui().toast("Transaksi Dihapus", f ? f.desc : id, "HAPUS");
        }, "Hapus");
      });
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

    var btnBkuCsv = root.querySelector("#btnExportBkuCsv");
    if (btnBkuCsv) btnBkuCsv.addEventListener("click", function () {
      S.exportCsv("bku_kas_bos.csv", ["Tanggal", "Jenis", "Kategori", "Uraian", "Pihak", "Nominal"], st.financeEntries.map(function (f) {
        return [f.date, f.type, f.category, f.desc, f.party, f.amount];
      }));
    });

    var btnCancelSr = root.querySelector("#btnCancelEditSr");
    if (btnCancelSr) btnCancelSr.addEventListener("click", function () { ctx.editSrId = null; ctx.render(); });

    var srForm = root.querySelector("#sarForm");
    if (srForm) srForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var srId = ctx.editSrId;
      ctx.editSrId = null;
      S.mutate(function (s) {
        var rec = { id: srId || S.uid("sr"), name: root.querySelector("#srName").value.trim(), qty: Number(root.querySelector("#srQty").value) || 1, cond: root.querySelector("#srCond").value };
        if (srId) s.sarpras = s.sarpras.map(function (x) { return x.id === srId ? rec : x; });
        else s.sarpras.push(rec);
      }, srId ? "Edit Sarpras" : "Tambah Sarpras");
    });

    root.querySelectorAll("[data-edit-sr]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-sr");
        var sr = st.sarpras.find(function (x) { return x.id === id; });
        var u = ui();
        if (sr && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Inventaris Sarpras — " + sr.name,
            fields: [
              { id: "name", label: "Nama Barang / Ruang", value: sr.name, required: true, full: true },
              { id: "qty", label: "Jumlah", type: "number", min: 1, value: sr.qty },
              { id: "cond", label: "Kondisi", type: "select", value: sr.cond, options: ["Baik", "Rusak Ringan", "Rusak Berat"] }
            ],
            onSave: function (vals, setErr) {
              if (!vals.name) { setErr("Nama barang/ruang wajib diisi."); return false; }
              S.mutate(function (s) {
                s.sarpras = s.sarpras.map(function (x) {
                  return x.id === id ? { id: id, name: vals.name, qty: Math.max(1, Number(vals.qty) || 1), cond: vals.cond || "Baik" } : x;
                });
              }, "Edit Sarpras", vals.name);
              u.toast("Sarpras Diperbarui", vals.name + " (" + vals.qty + ")", "TERSIMPAN");
            }
          });
        } else {
          ctx.editSrId = id;
          ctx.render();
        }
      });
    });

    root.querySelectorAll("[data-del-sr]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-sr");
        var sr = st.sarpras.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Sarpras", "Hapus item \"" + (sr ? sr.name : id) + "\" dari inventaris?", function () {
          S.mutate(function (s) { s.sarpras = s.sarpras.filter(function (x) { return x.id !== id; }); if (ctx.editSrId === id) ctx.editSrId = null; });
          ui().toast("Sarpras Dihapus", sr ? sr.name : id, "HAPUS");
        }, "Hapus");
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
      var editAnn = ctx.editAnnId ? st.announcements.find(function (x) { return x.id === ctx.editAnnId; }) : null;
      if (ctx.editAnnId && !editAnn) ctx.editAnnId = null;
      html += '<div class="grid-2">' +
        '<form id="annForm" class="panel-card ' + (editAnn ? "edit-form-active" : "") + '">' +
        (editAnn ? '<div class="edit-banner"><span>Mengedit Pengumuman</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditAnn">Batal</button></div>' : "") +
        '<h4>' + (editAnn ? "Edit Pengumuman Sekolah" : "Terbitkan Pengumuman Sekolah") + '</h4>' +
        '<input id="anTitle" class="input" required value="' + S.esc(editAnn ? editAnn.title : "") + '" placeholder="Judul Pengumuman" style="margin-bottom:8px;" />' +
        '<textarea id="anBody" class="textarea" rows="2" required placeholder="Isi pengumuman...">' + S.esc(editAnn ? editAnn.body : "") + '</textarea>' +
        '<button type="submit" class="btn-primary btn-sm" style="margin-top:8px;">' + (editAnn ? "Simpan Perubahan" : "Terbitkan Pengumuman") + '</button>' +
        '<div style="margin-top:12px;">' + st.announcements.map(function (a) {
          return '<div class="sub-card" style="margin-bottom:6px;display:flex;justify-content:space-between;align-items:start;gap:8px;flex-wrap:wrap;"><div><strong>' + S.esc(a.title) + '</strong><br><small>' + S.esc(a.body) + '</small></div>' +
            '<div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-ann="' + S.esc(a.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-ann="' + S.esc(a.id) + '">' + ico("trash", 13) + ' Hapus</button></div></div>';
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
      ui().toast("Pengajuan Terkirim", "Pengajuan izin/sakit berhasil dikirim ke Guru & Wali Kelas.", "TERKIRIM");
    });

    var btnCancelAnn = root.querySelector("#btnCancelEditAnn");
    if (btnCancelAnn) btnCancelAnn.addEventListener("click", function () { ctx.editAnnId = null; ctx.render(); });

    var annForm = root.querySelector("#annForm");
    if (annForm) annForm.addEventListener("submit", function (e) {
      e.preventDefault();
      var aId = ctx.editAnnId;
      ctx.editAnnId = null;
      S.mutate(function (s) {
        var rec = { id: aId || S.uid("ann"), date: S.todayIso(), title: root.querySelector("#anTitle").value.trim(), body: root.querySelector("#anBody").value.trim(), audience: "Semua", pinned: true };
        if (aId) s.announcements = s.announcements.map(function (x) { return x.id === aId ? rec : x; });
        else s.announcements.unshift(rec);
      }, aId ? "Edit Pengumuman" : "Terbitkan Pengumuman");
    });

    root.querySelectorAll("[data-edit-ann]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-ann");
        var a = st.announcements.find(function (x) { return x.id === id; });
        var u = ui();
        if (a && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Pengumuman Sekolah",
            fields: [
              { id: "title", label: "Judul Pengumuman", value: a.title, required: true, full: true },
              { id: "body", label: "Isi Pengumuman", type: "textarea", value: a.body, required: true, full: true }
            ],
            onSave: function (vals, setErr) {
              if (!vals.title || !vals.body) { setErr("Judul dan isi pengumuman wajib diisi."); return false; }
              S.mutate(function (s) {
                s.announcements = s.announcements.map(function (x) { return x.id === id ? Object.assign({}, x, { title: vals.title, body: vals.body }) : x; });
              }, "Edit Pengumuman", vals.title);
              u.toast("Pengumuman Diperbarui", vals.title, "TERSIMPAN");
            }
          });
        } else {
          ctx.editAnnId = id;
          ctx.render();
        }
      });
    });

    root.querySelectorAll("[data-del-ann]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-ann");
        var a = st.announcements.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Pengumuman", "Hapus pengumuman \"" + (a ? a.title : id) + "\"?", function () {
          S.mutate(function (s) { s.announcements = s.announcements.filter(function (x) { return x.id !== id; }); if (ctx.editAnnId === id) ctx.editAnnId = null; });
          ui().toast("Pengumuman Dihapus", a ? a.title : id, "HAPUS");
        }, "Hapus");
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
        try { S.importAllJson(String(r.result || "")); ui().toast("Restore Berhasil", "Data cadangan JSON berhasil dipulihkan.", "RESTORE"); }
        catch (err) { ui().toast("Restore Gagal", err.message, "ERROR"); }
      };
      r.readAsText(f);
    });

    var btnDlAes = root.querySelector("#btnDlAes");
    if (btnDlAes) btnDlAes.addEventListener("click", async function () {
      var pass = (root.querySelector("#aesPass").value || "").trim();
      if (pass.length < 6) { ui().toast("Kata Sandi Terlalu Pendek", "Masukkan sandi enkripsi minimal 6 karakter.", "INFO"); return; }
      var cipher = await S.encryptTextAesGcm(S.exportAllJson(), pass);
      S.downloadBlob("SIM_Sekolah_Terenkripsi_" + S.todayIso() + ".simbackup", cipher, "application/json");
      ui().toast("Cadangan Terenkripsi Diunduh", "File .simbackup AES-256-GCM siap disimpan.", "AES-256");
    });

    var inpRAes = root.querySelector("#inpRestoreAes");
    if (inpRAes) inpRAes.addEventListener("change", function (e) {
      var f = e.target.files && e.target.files[0];
      if (!f) return;
      var pass = (root.querySelector("#aesPass").value || "").trim();
      if (!pass) { ui().toast("Sandi Kosong", "Isi kata sandi dekripsi terlebih dahulu.", "INFO"); return; }
      var r = new FileReader();
      r.onload = async function () {
        try {
          var plain = await S.decryptTextAesGcm(String(r.result || ""), pass);
          S.importAllJson(plain);
          ui().toast("Cadangan Dibuka", "Cadangan terenkripsi AES-256 berhasil dipulihkan.", "RESTORE");
        } catch (err) { ui().toast("Dekripsi Gagal", "Kata sandi salah atau file rusak.", "ERROR"); }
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
    { ico: "globe", name: "Multi-Bahasa & Kesehatan Data v2.12", cat: "Portal & Tata Kelola", badge: "BARU", isNew: true, desc: "Audit duplikat NIS/NISN/NIP, kontak kosong, bentrok jadwal, serta cetak laporan kesehatan data PDF.", ws: "governance", sub: "exec" },
    { ico: "palette", name: "Tema Sekolah & Eksekutif KPI", cat: "Portal & Tata Kelola", badge: "PRO", isNew: true, desc: "6 pilihan tema warna aksen sekolah yang sinkron dengan tampilan aplikasi & dokumen cetak.", ws: "governance", sub: "exec" },
    { ico: "shield", name: "Laporan Pimpinan & Audit Log", cat: "Portal & Tata Kelola", badge: "PRO", isNew: true, desc: "Rekap KPI lembaga, riwayat aktivitas Audit Log & tutup tahun pelajaran berkode verifikasi QR.", ws: "governance", sub: "pengumuman" },
    { ico: "clock", name: "Preset Bel Per Hari (Sen-Kam / Jumat / Sabtu)", cat: "Portal & Tata Kelola", badge: "PRO", isNew: true, desc: "Pisahkan tabel jam Senin–Kamis, Jumat pendek, Sabtu, Mode Ramadan & sekolah 5/6 hari.", ws: "waka", sub: "bel" },
    { ico: "cpu", name: "Auto-Solver Jadwal & Anti-Bentrok 3-Arah", cat: "Portal & Tata Kelola", badge: "PRO", isNew: true, desc: "Susun jadwal otomatis bebas bentrok sekali klik (lock slot) serta Edit/Impor aSc Timetables.", ws: "waka", sub: "solver" },
    { ico: "calendar", name: "Ekspor Excel .xlsx & SK Tugas JTM PDF", cat: "Portal & Tata Kelola", badge: "PRO", isNew: true, desc: "Unduh Matriks Jadwal Excel 4-Sheet (.xlsx) & cetak SK Pembagian Tugas Mengajar ber-QR.", ws: "waka", sub: "ekspor" },
    { ico: "shield", name: "Pusat Akses 5 Portal (PIN SHA-256)", cat: "Portal & Tata Kelola", badge: "5 Peran", isNew: false, desc: "Akses Admin, Kepala Sekolah, TAS/TU, Guru & Siswa/Ortu (NIS + Tgl Lahir).", href: "#portal-akses" },
    { ico: "search", name: "Pencarian Menu & Navigasi Cepat", cat: "Portal & Tata Kelola", badge: "Cepat", isNew: false, desc: "Filter instan seluruh 44 modul pembelajaran, asesmen, absensi & administrasi sekolah.", href: "#semua-menu" },
    { ico: "award", name: "E-Poin BK & Surat Panggilan Ortu", cat: "Kesiswaan & Wali", badge: "BK", isNew: true, desc: "Catat/Edit poin prestasi & pelanggaran, ambang peringatan SP-1 & Surat Panggilan Ortu PDF.", ws: "habits_wali", sub: "bk" },
    { ico: "mail", name: "E-Disposisi & Nomor Surat Otomatis", cat: "Operasional & TU", badge: "TU", isNew: true, desc: "Generator nomor surat keluar, Edit/Hapus surat & pelacakan disposisi surat masuk.", ws: "tu_ops", sub: "surat" },
    { ico: "refresh", name: "Validasi JTM (24–40 JP) & Guru Pengganti", cat: "Absensi Wajah & QR", badge: "JTM", isNew: false, desc: "Indikator hijau/kuning/merah beban JTM, deteksi guru izin & penugasan pengganti via WA.", ws: "waka", sub: "jtm" },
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
