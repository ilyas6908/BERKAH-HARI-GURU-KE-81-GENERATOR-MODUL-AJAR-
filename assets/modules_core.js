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

  var CoreModules = {};

  // =========================================================================
  // 1. STUDIO RPP+, LKPD PRO+, CP BANK, KKA & SLIDE 16:9
  // =========================================================================
  CoreModules.rpp = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var sub = ctx.subTab || "editor";
    var editingId = ctx.editingId || null;
    var activeDoc = st.documents.find(function (d) { return d.id === editingId; }) || null;

    var html = '<div class="ws-subtabs">' +
      '<button type="button" class="ws-subtab ' + (sub === "editor" ? "is-active" : "") + '" data-sub="editor">Studio RPP+ / LKPD / KKA</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "cpbank" ? "is-active" : "") + '" data-sub="cpbank">Bank CP BSKAP 046/2025 (' + S.CP_BANK.length + ')</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "koleksi" ? "is-active" : "") + '" data-sub="koleksi">Koleksi &amp; Supervisi (' + st.documents.length + ')</button>' +
      '</div>';

    if (sub === "cpbank") {
      html += '<div class="sub-card" style="margin-bottom:12px;">' +
        '<strong>Bank Capaian Pembelajaran Resmi (BSKAP No. 046/H/KR/2025 &amp; KKA 127/P/2025)</strong>' +
        '<p style="font-size:0.82rem;color:var(--text-muted);margin-top:3px;">Pilih salah satu CP di bawah untuk langsung mengisi rancangan Modul Ajar / RPP+ Anda.</p>' +
        '</div>' +
        '<div class="grid-2">' +
        S.CP_BANK.map(function (c) {
          return '<div class="panel-card">' +
            '<span class="badge">' + S.esc(c.fase) + '</span>' +
            '<h4 style="margin:6px 0 4px;">' + S.esc(c.mapel) + '</h4>' +
            '<p style="font-size:0.8rem;color:var(--text-muted);margin-bottom:10px;">' + S.esc(c.cp) + '</p>' +
            '<button type="button" class="btn-outline btn-sm" data-use-cp="' + S.esc(c.id) + '">' + ico("zap", 14) + ' Gunakan ke Studio RPP+</button>' +
            '</div>';
        }).join("") +
        '</div>';
    } else if (sub === "koleksi") {
      html += '<div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:12px;">' +
        '<button type="button" class="btn-primary btn-sm" id="btnNewDoc">' + ico("plus", 14) + ' Buat Perangkat Baru</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnSupervisiBundle">' + ico("printer", 14) + ' Cetak Bundel Supervisi PDF</button>' +
        '</div>';
      if (!st.documents.length) {
        html += '<div class="sub-card">Belum ada perangkat ajar tersimpan. Buat di tab Studio RPP+ atau muat data contoh.</div>';
      } else {
        html += '<div class="grid-2">' +
          st.documents.map(function (d) {
            return '<div class="panel-card">' +
              '<div style="display:flex;justify-content:space-between;gap:8px;align-items:center;">' +
              '<span class="badge">' + S.esc(d.type) + '</span>' +
              '<span style="font-size:0.75rem;color:var(--text-muted);">' + S.esc(d.createdAt || "") + '</span>' +
              '</div>' +
              '<h4 style="margin:6px 0 4px;">' + S.esc(d.title) + '</h4>' +
              '<p style="font-size:0.8rem;color:var(--text-muted);margin-bottom:10px;">' + S.esc(d.subject) + ' • ' + S.esc(d.className) + ' • ' + S.esc(d.duration) + '</p>' +
              '<div style="display:flex;flex-wrap:wrap;gap:6px;">' +
              '<button type="button" class="btn-outline btn-sm" data-edit-doc="' + S.esc(d.id) + '">Sunting</button>' +
              '<button type="button" class="btn-outline btn-sm" data-dup-doc="' + S.esc(d.id) + '">Duplikasi</button>' +
              '<button type="button" class="btn-outline btn-sm" data-print-doc="' + S.esc(d.id) + '">' + ico("printer", 13) + ' PDF</button>' +
              '<button type="button" class="btn-outline btn-sm" data-slide-doc="' + S.esc(d.id) + '">' + ico("presentation", 13) + ' Slide 16:9</button>' +
              '<button type="button" class="btn-outline btn-sm" data-word-doc="' + S.esc(d.id) + '">Word</button>' +
              '<button type="button" class="btn-danger btn-sm" data-del-doc="' + S.esc(d.id) + '">Hapus</button>' +
              '</div></div>';
          }).join("") +
          '</div>';
      }
    } else {
      var seed = activeDoc || (ctx.cpDraft || {
        type: "MODUL_AJAR",
        title: "RPP+ Deep Learning Terstruktur",
        fase: "Fase D (SMP 7-9)",
        subject: st.school.defaultSubject || "IPA",
        className: "VII-A",
        duration: "2 x 40 Menit",
        objectives: "",
        steps: "",
        assessment: ""
      });
      html += '<form id="rppForm" class="panel-card">' +
        '<div class="grid-3">' +
        '<div class="field-group"><label class="field-label">Jenis Perangkat (7 Modul + KKA)</label>' +
        '<select id="rppType" class="select">' +
        ["MODUL_AJAR", "LKPD", "CP_TP_ATP", "ASESMEN", "PROSEM_PROTA", "KOKURIKULER", "JURNAL_REFLEKSI", "MODUL_KKA"].map(function (t) {
          return '<option value="' + t + '" ' + (seed.type === t ? "selected" : "") + '>' + t.replace(/_/g, " ") + '</option>';
        }).join("") +
        '</select></div>' +
        '<div class="field-group"><label class="field-label">Fase / Jenjang</label>' +
        '<input id="rppFase" class="input" value="' + S.esc(seed.fase || "Fase D (SMP 7-9)") + '" required /></div>' +
        '<div class="field-group"><label class="field-label">Mata Pelajaran</label>' +
        '<input id="rppSubject" class="input" value="' + S.esc(seed.subject || "") + '" required /></div>' +
        '</div>' +
        '<div class="grid-3">' +
        '<div class="field-group"><label class="field-label">Judul / Topik Utama</label>' +
        '<input id="rppTitle" class="input" value="' + S.esc(seed.title || "") + '" required /></div>' +
        '<div class="field-group"><label class="field-label">Kelas</label>' +
        '<input id="rppClass" class="input" value="' + S.esc(seed.className || "VII-A") + '" /></div>' +
        '<div class="field-group"><label class="field-label">Alokasi Waktu</label>' +
        '<input id="rppDuration" class="input" value="' + S.esc(seed.duration || "2 x 40 Menit") + '" /></div>' +
        '</div>' +
        '<div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:10px;">' +
        '<button type="button" class="btn-outline btn-sm" id="btnAutoTemplateRpp">' + ico("sparkles", 14) + ' Isi Kerangka Deep Learning Otomatis</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnAutoLkpdSvg">' + ico("image", 14) + ' Sisipkan Template LKPD Pro+ / KKA</button>' +
        '</div>' +
        '<div class="field-group"><label class="field-label">Tujuan Pembelajaran (TP) &amp; 8 Dimensi Profil Lulusan</label>' +
        '<textarea id="rppObjectives" class="textarea" rows="2" placeholder="Peserta didik mampu...">' + S.esc(seed.objectives || "") + '</textarea></div>' +
        '<div class="field-group"><label class="field-label">Langkah Pembelajaran Mendalam (Memahami • Mengaplikasi • Merefleksi)</label>' +
        '<textarea id="rppSteps" class="textarea" rows="4" placeholder="1. Awal ... 2. Memahami ... 3. Mengaplikasi ... 4. Merefleksi ...">' + S.esc(seed.steps || "") + '</textarea></div>' +
        '<div class="field-group"><label class="field-label">Asesmen Formatif/Sumatif &amp; Rubrik KKTP</label>' +
        '<textarea id="rppAssessment" class="textarea" rows="2" placeholder="Observasi proses, rubrik produk, tes lisan/tulis...">' + S.esc(seed.assessment || "") + '</textarea></div>' +
        '<div style="display:flex;flex-wrap:wrap;gap:8px;">' +
        '<button type="submit" class="btn-primary">' + ico("fileCheck", 15) + ' Simpan ke Koleksi</button>' +
        '<button type="button" class="btn-outline" id="btnPrintCurrentRpp">' + ico("printer", 15) + ' Pratinjau &amp; Cetak PDF A4</button>' +
        '<button type="button" class="btn-outline" id="btnWordCurrentRpp">' + ico("download", 15) + ' Ekspor Word (.doc)</button>' +
        '<button type="button" class="btn-outline" id="btnSlideCurrentRpp">' + ico("presentation", 15) + ' Slide Presentasi 16:9</button>' +
        '</div></form>';
    }

    root.innerHTML = html;

    root.querySelectorAll("[data-sub]").forEach(function (b) {
      b.addEventListener("click", function () { ctx.setSubTab(b.getAttribute("data-sub")); });
    });
    root.querySelectorAll("[data-use-cp]").forEach(function (b) {
      b.addEventListener("click", function () {
        var cp = S.CP_BANK.find(function (x) { return x.id === b.getAttribute("data-use-cp"); });
        if (!cp) return;
        ctx.cpDraft = {
          type: cp.mapel.indexOf("KKA") >= 0 ? "MODUL_KKA" : "MODUL_AJAR",
          title: "Modul Ajar " + cp.mapel + " — " + cp.fase,
          fase: cp.fase,
          subject: cp.mapel,
          className: "VII-A",
          duration: "2 x 40 Menit",
          objectives: "Capaian BSKAP 046/2025: " + cp.cp,
          steps: "1. Pendahuluan Berkesadaran (Pemantik & Tujuan)\n2. Inti Memahami: Eksplorasi konsep & studi kasus bermakna\n3. Inti Mengaplikasi: Kolaborasi proyek/LKPD Pro+\n4. Inti Merefleksi: Umpan balik metakognitif & 7 Kebiasaan\n5. Penutup: Penguatan & tindak lanjut",
          assessment: "Asesmen Awal (Diagnostik), Asesmen Formatif (Observasi & Diskusi), Sumatif (Rubrik KKTP 4 Level: Baru Berkembang, Layak, Cakap, Mahir)."
        };
        ctx.editingId = null;
        ctx.setSubTab("editor");
      });
    });

    var btnAuto = root.querySelector("#btnAutoTemplateRpp");
    if (btnAuto) {
      btnAuto.addEventListener("click", function () {
        var subj = root.querySelector("#rppSubject").value.trim() || "Mata Pelajaran";
        var tit = root.querySelector("#rppTitle").value.trim() || "Topik Inti";
        root.querySelector("#rppObjectives").value = "Peserta didik mampu memahami konsep utama " + tit + " pada mapel " + subj + ", menerapkannya dalam konteks nyata secara kolaboratif (Dimensi Penalaran Kritis, Kreativitas, Kolaborasi & Kemandirian).";
        root.querySelector("#rppSteps").value = "A. Kegiatan Awal (10 mnt): Salam, doa, asesmen kesiapan & pertanyaan pemantik kontekstual.\nB. Memahami (20 mnt): Eksplorasi sumber belajar & diskusi terbimbing berkesadaran.\nC. Mengaplikasi (30 mnt): Praktik kolaboratif LKPD Pro+ / pemecahan masalah nyata.\nD. Merefleksi (15 mnt): Presentasi, umpan balik sejawat & refleksi kebermaknaan.\nE. Penutup (5 mnt): Simpulan bersama & penguatan 7 Kebiasaan Anak Indonesia Hebat.";
        root.querySelector("#rppAssessment").value = "Asesmen Formatif (lembar observasi & presentasi) + Asesmen Sumatif (rubrik KKTP skor >= " + st.kktpThreshold + ").";
      });
    }

    var btnLkpd = root.querySelector("#btnAutoLkpdSvg");
    if (btnLkpd) {
      btnLkpd.addEventListener("click", function () {
        root.querySelector("#rppType").value = "LKPD";
        var tit = root.querySelector("#rppTitle").value.trim() || "Aktivitas Eksplorasi";
        root.querySelector("#rppSteps").value = "[LKPD PRO+ BERGAMBAR TEMA]\nPetunjuk Kerja Kelompok:\n1. Amati diagram/ilustrasi konsep " + tit + ".\n2. Diskusikan 3 pertanyaan pemicu HOTS di bawah ini dan tuliskan jawabannya.\n3. Buat kesimpulan visual/mind-map pada kotak aktivitas.\n4. Lakukan penilaian diri (Ceklis Refleksi Deep Learning).";
        root.querySelector("#rppAssessment").value = "Penilaian LKPD: Ketepatan Konsep (40%), Analisis Masalah (35%), Kerja Sama & Kerapian (25%).";
      });
    }

    function readFormDoc() {
      return {
        id: editingId || S.uid("doc"),
        type: root.querySelector("#rppType").value,
        fase: root.querySelector("#rppFase").value.trim(),
        subject: root.querySelector("#rppSubject").value.trim(),
        title: root.querySelector("#rppTitle").value.trim(),
        className: root.querySelector("#rppClass").value.trim(),
        duration: root.querySelector("#rppDuration").value.trim(),
        objectives: root.querySelector("#rppObjectives").value.trim(),
        steps: root.querySelector("#rppSteps").value.trim(),
        assessment: root.querySelector("#rppAssessment").value.trim(),
        createdAt: S.todayIso()
      };
    }

    function buildDocBodyHtml(doc) {
      var diagramHtml = "";
      if (doc.type === "LKPD" || doc.type === "MODUL_KKA") {
        diagramHtml = '<div style="border:1px solid #cbd5e1;border-radius:10px;padding:10px;margin:10px 0;text-align:center;background:#f8fafc;">' +
          '<svg width="420" height="86" viewBox="0 0 420 86" xmlns="http://www.w3.org/2000/svg">' +
          '<rect x="10" y="18" width="110" height="48" rx="10" fill="#e6f4f2" stroke="#0d6e66" stroke-width="1.5"/>' +
          '<text x="65" y="46" font-size="11" font-weight="bold" text-anchor="middle" fill="#0d6e66">1. MEMAHAMI</text>' +
          '<line x1="120" y1="42" x2="152" y2="42" stroke="#0d6e66" stroke-width="2"/>' +
          '<rect x="155" y="18" width="110" height="48" rx="10" fill="#fef3c7" stroke="#b45309" stroke-width="1.5"/>' +
          '<text x="210" y="46" font-size="11" font-weight="bold" text-anchor="middle" fill="#92400e">2. MENGAPLIKASI</text>' +
          '<line x1="265" y1="42" x2="297" y2="42" stroke="#0d6e66" stroke-width="2"/>' +
          '<rect x="300" y="18" width="110" height="48" rx="10" fill="#dbeafe" stroke="#1d4ed8" stroke-width="1.5"/>' +
          '<text x="355" y="46" font-size="11" font-weight="bold" text-anchor="middle" fill="#1e40af">3. MEREFLEKSI</text>' +
          '</svg><div style="font-size:8.5pt;color:#475569;">Alur Visual Pembelajaran Mendalam • ' + S.esc(doc.title) + '</div></div>';
      }
      return diagramHtml +
        '<h4>A. Tujuan Pembelajaran</h4><p style="white-space:pre-line">' + S.esc(doc.objectives || "-") + '</p>' +
        '<h4>B. Langkah Pembelajaran</h4><p style="white-space:pre-line">' + S.esc(doc.steps || "-") + '</p>' +
        '<h4>C. Asesmen &amp; Rubrik KKTP</h4><p style="white-space:pre-line">' + S.esc(doc.assessment || "-") + '</p>' +
        (doc.type === "LKPD" ? '<h4>D. Lembar Jawaban Peserta Didik</h4><div style="border:1px solid #94a3b8;height:95px;border-radius:6px;margin-top:6px;"></div>' : "");
    }

    var form = root.querySelector("#rppForm");
    if (form) {
      form.addEventListener("submit", function (e) {
        e.preventDefault();
        var doc = readFormDoc();
        S.mutate(function (s) {
          var idx = s.documents.findIndex(function (x) { return x.id === doc.id; });
          if (idx >= 0) s.documents[idx] = doc;
          else s.documents.unshift(doc);
        }, "Simpan Perangkat Ajar", doc.type + ": " + doc.title);
        ctx.editingId = null;
        ctx.cpDraft = null;
        ctx.setSubTab("koleksi");
      });
      root.querySelector("#btnPrintCurrentRpp").addEventListener("click", function () {
        var d = readFormDoc();
        S.openPrintReport({
          title: d.title,
          docType: d.type,
          metaRows: [["Fase / Kelas", d.fase + " • " + d.className], ["Mata Pelajaran", d.subject], ["Alokasi Waktu", d.duration]],
          bodyHtml: buildDocBodyHtml(d)
        });
      });
      root.querySelector("#btnWordCurrentRpp").addEventListener("click", function () {
        var d = readFormDoc();
        S.exportWordDoc("Perangkat_" + d.subject + "_" + d.className, d.title, buildDocBodyHtml(d));
      });
      root.querySelector("#btnSlideCurrentRpp").addEventListener("click", function () {
        var d = readFormDoc();
        var slidesHtml = '<div style="border:2px solid #0d6e66;border-radius:12px;padding:18px;margin-bottom:14px;"><h3>Slide 1: ' + S.esc(d.title) + '</h3><p>' + S.esc(d.subject) + ' • ' + S.esc(d.className) + ' • ' + S.esc(d.duration) + '</p></div>' +
          '<div style="border:1px solid #94a3b8;border-radius:12px;padding:18px;margin-bottom:14px;"><h3>Slide 2: Tujuan Pembelajaran</h3><p style="white-space:pre-line">' + S.esc(d.objectives) + '</p></div>' +
          '<div style="border:1px solid #94a3b8;border-radius:12px;padding:18px;margin-bottom:14px;"><h3>Slide 3: Aktivitas Kelas (Deep Learning)</h3><p style="white-space:pre-line">' + S.esc(d.steps) + '</p></div>' +
          '<div style="border:1px solid #94a3b8;border-radius:12px;padding:18px;"><h3>Slide 4: Asesmen &amp; Refleksi</h3><p style="white-space:pre-line">' + S.esc(d.assessment) + '</p></div>';
        S.openPrintReport({ title: "Slide Presentasi 16:9 — " + d.title, docType: "SLIDE 16:9", landscape: true, bodyHtml: slidesHtml });
      });
    }

    var btnNew = root.querySelector("#btnNewDoc");
    if (btnNew) btnNew.addEventListener("click", function () { ctx.editingId = null; ctx.cpDraft = null; ctx.setSubTab("editor"); });

    var btnSup = root.querySelector("#btnSupervisiBundle");
    if (btnSup) {
      btnSup.addEventListener("click", function () {
        var body = '<p><strong>Ringkasan Kelengkapan Administrasi Guru</strong></p><table class="rpt"><thead><tr><th>No</th><th>Jenis</th><th>Judul Perangkat</th><th>Mapel / Kelas</th><th>Tanggal</th></tr></thead><tbody>' +
          (st.documents.length ? st.documents.map(function (d, i) {
            return '<tr><td>' + (i + 1) + '</td><td>' + S.esc(d.type) + '</td><td>' + S.esc(d.title) + '</td><td>' + S.esc(d.subject + " / " + d.className) + '</td><td>' + S.esc(d.createdAt) + '</td></tr>';
          }).join("") : '<tr><td colspan="5">Belum ada dokumen tersimpan.</td></tr>') +
          '</tbody></table><p style="margin-top:10px;">Data Nilai Siswa Tercatat: <strong>' + st.grades.length + '</strong> • Catatan Kehadiran: <strong>' + st.attendance.length + '</strong> • Jurnal 7 Kebiasaan: <strong>' + st.habits.length + '</strong></p>';
        S.openPrintReport({ title: "Bundel Supervisi Akademik & Bukti Dukung", docType: "SUPERVISI AKADEMIK", bodyHtml: body });
      });
    }

    root.querySelectorAll("[data-edit-doc]").forEach(function (b) {
      b.addEventListener("click", function () {
        ctx.editingId = b.getAttribute("data-edit-doc");
        ctx.setSubTab("editor");
        try { root.scrollIntoView({ behavior: "smooth", block: "start" }); } catch (e) {}
      });
    });
    root.querySelectorAll("[data-dup-doc]").forEach(function (b) {
      b.addEventListener("click", function () {
        var src = st.documents.find(function (x) { return x.id === b.getAttribute("data-dup-doc"); });
        if (!src) return;
        var copy = Object.assign({}, src, { id: S.uid("doc"), title: src.title + " (Salinan)", createdAt: S.todayIso() });
        S.mutate(function (s) { s.documents.unshift(copy); }, "Duplikasi Dokumen", copy.title);
        ui().toast("Dokumen Diduplikasi", copy.title, "DUPLIKAT");
      });
    });
    root.querySelectorAll("[data-del-doc]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-doc");
        var doc = st.documents.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Perangkat Ajar", "Hapus perangkat \"" + (doc ? doc.title : id) + "\" dari koleksi?", function () {
          S.mutate(function (s) { s.documents = s.documents.filter(function (x) { return x.id !== id; }); }, "Hapus Dokumen", doc ? doc.title : id);
          ui().toast("Perangkat Dihapus", doc ? doc.title : id, "HAPUS");
        }, "Hapus");
      });
    });
    root.querySelectorAll("[data-print-doc]").forEach(function (b) {
      b.addEventListener("click", function () {
        var d = st.documents.find(function (x) { return x.id === b.getAttribute("data-print-doc"); });
        if (!d) return;
        S.openPrintReport({
          title: d.title, docType: d.type,
          metaRows: [["Fase / Kelas", d.fase + " • " + d.className], ["Mata Pelajaran", d.subject], ["Alokasi Waktu", d.duration]],
          bodyHtml: buildDocBodyHtml(d)
        });
      });
    });
    root.querySelectorAll("[data-word-doc]").forEach(function (b) {
      b.addEventListener("click", function () {
        var d = st.documents.find(function (x) { return x.id === b.getAttribute("data-word-doc"); });
        if (d) S.exportWordDoc("Perangkat_" + d.subject, d.title, buildDocBodyHtml(d));
      });
    });
    root.querySelectorAll("[data-slide-doc]").forEach(function (b) {
      b.addEventListener("click", function () {
        var d = st.documents.find(function (x) { return x.id === b.getAttribute("data-slide-doc"); });
        if (!d) return;
        S.openPrintReport({
          title: "Slide 16:9 — " + d.title, docType: "SLIDE PRESENTASI", landscape: true,
          bodyHtml: '<h3>1. Tujuan</h3><p>' + S.esc(d.objectives) + '</p><h3>2. Aktivitas</h3><p style="white-space:pre-line">' + S.esc(d.steps) + '</p><h3>3. Asesmen</h3><p>' + S.esc(d.assessment) + '</p>'
        });
      });
    });
  };

  // =========================================================================
  // 2. DAFTAR SISWA, BUKU INDUK (PPDB/MUTASI) & CETAK KARTU QR BATCH
  // =========================================================================
  CoreModules.students = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var editStu = ctx.editStudentId ? st.students.find(function (x) { return x.id === ctx.editStudentId; }) : null;
    if (ctx.editStudentId && !editStu) ctx.editStudentId = null;

    var q = String(ctx.stuQuery || "").trim().toLowerCase();
    var clsFilter = String(ctx.stuClass || "ALL");
    var classList = Array.from(new Set(st.students.map(function (x) { return x.className; }).filter(Boolean))).sort();
    var filtered = st.students.filter(function (s) {
      var matchCls = clsFilter === "ALL" || s.className === clsFilter;
      var matchQ = !q || [s.name, s.nis, s.nisn, s.className, s.parentPhone].join(" ").toLowerCase().indexOf(q) >= 0;
      return matchCls && matchQ;
    });
    var malformedCount = typeof S.countMalformedStudents === "function" ? S.countMalformedStudents() : 0;

    var html = '<div class="grid-kpi">' +
      '<div class="kpi-box"><div class="kpi-label">Total Siswa Terdata</div><div class="kpi-val">' + st.students.length + '</div></div>' +
      '<div class="kpi-box"><div class="kpi-label">Siswa Aktif / PPDB</div><div class="kpi-val">' + st.students.filter(function (x) { return x.status !== "Pindah/Lulus"; }).length + '</div></div>' +
      '<div class="kpi-box"><div class="kpi-label">Jumlah Rombel / Kelas</div><div class="kpi-val">' + classList.length + '</div></div>' +
      '</div>' +
      (malformedCount > 0
        ? '<div class="sub-card" style="margin-bottom:14px;background:var(--warn-soft);border-color:rgba(180,83,9,0.35);display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;">' +
          '<div style="font-size:0.84rem;"><strong>Terdeteksi ' + malformedCount + ' Data Siswa dengan Kolom Tertukar</strong><br><span style="color:var(--text-muted);">Contoh: Nama lengkap masuk ke kolom NISN, Kelas masuk ke kolom Nama, atau L/P terisi "A" akibat pemisah/urutan kolom CSV impor.</span></div>' +
          '<button type="button" class="btn-primary btn-sm" id="btnFixCsvStudents">' + ico("refresh", 14) + ' Perbaiki Otomatis (' + malformedCount + ' Data)</button>' +
          '</div>'
        : "") +
      '<form id="studentForm" class="sub-card ' + (editStu ? "edit-form-active" : "") + '" style="margin-bottom:14px;">' +
      (editStu ? '<div class="edit-banner"><span>Sedang Mengedit Siswa: ' + S.esc(editStu.name) + '</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditStu">Batal Edit</button></div>' : "") +
      '<h4 style="margin-bottom:8px;">' + (editStu ? "Edit Data Siswa (Sinkron Otomatis ke Nilai, Presensi &amp; 7 Kebiasaan)" : "Tambah Siswa / Buku Induk (Otomatis Sinkron ke Nilai, Presensi &amp; 7 Kebiasaan)") + '</h4>' +
      '<div class="grid-3">' +
      '<div class="field-group"><label class="field-label">Nama Lengkap Siswa</label><input id="stuName" class="input" required value="' + S.esc(editStu ? editStu.name : "") + '" placeholder="Contoh: Aisyah Rahmawati" /></div>' +
      '<div class="field-group"><label class="field-label">NIS</label><input id="stuNis" class="input" required value="' + S.esc(editStu ? editStu.nis : "") + '" placeholder="2401001" /></div>' +
      '<div class="field-group"><label class="field-label">NISN</label><input id="stuNisn" class="input" value="' + S.esc(editStu ? editStu.nisn : "") + '" placeholder="0091200001" /></div>' +
      '<div class="field-group"><label class="field-label">Kelas / Rombel</label><input id="stuClass" class="input" value="' + S.esc(editStu ? editStu.className : "VII-A") + '" required /></div>' +
      '<div class="field-group"><label class="field-label">Tgl Lahir (Login Ortu)</label><input id="stuDob" class="input" value="' + S.esc(editStu ? editStu.birthDate : "") + '" placeholder="15-08-2013" /></div>' +
      '<div class="field-group"><label class="field-label">No. WA Orang Tua</label><input id="stuWa" class="input" value="' + S.esc(editStu ? editStu.parentPhone : "") + '" placeholder="08xxxxxxxxxx" /></div>' +
      '</div>' +
      '<div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;">' +
      '<select id="stuGender" class="select" style="width:90px;"><option value="L" ' + (editStu && editStu.gender === "L" ? "selected" : "") + '>L</option><option value="P" ' + (editStu && editStu.gender === "P" ? "selected" : "") + '>P</option></select>' +
      '<select id="stuStatus" class="select" style="width:140px;">' +
      ["Aktif", "PPDB Baru", "Pindah/Lulus"].map(function (opt) { return '<option value="' + opt + '" ' + (editStu && editStu.status === opt ? "selected" : "") + '>' + opt + '</option>'; }).join("") +
      '</select>' +
      '<button type="submit" class="btn-primary btn-sm">' + ico(editStu ? "checkCircle" : "plus", 14) + (editStu ? " Simpan Perubahan" : " Simpan Siswa") + '</button>' +
      '<select id="stuImportMode" class="select" style="width:155px;" title="Mode impor CSV/Excel"><option value="append">Impor: Tambah Baru</option><option value="replace">Impor: Ganti Semua</option></select>' +
      '<label class="btn-outline btn-sm" style="cursor:pointer;">' + ico("download", 14) + ' Impor CSV/XLSX<input type="file" id="stuCsvInput" accept=".csv,.tsv,.txt,.xlsx" style="display:none;" /></label>' +
      '<button type="button" class="btn-outline btn-sm" id="btnDlStuTpl">Template CSV</button>' +
      '<button type="button" class="btn-outline btn-sm" id="btnExportStuCsv">Ekspor CSV</button>' +
      '<button type="button" class="btn-outline btn-sm" id="btnPrintCardsQr">' + ico("idCard", 14) + ' Cetak Kartu QR 2x4 PDF</button>' +
      '<button type="button" class="btn-outline btn-sm" id="btnPrintBukuInduk">' + ico("printer", 14) + ' Cetak Buku Induk PDF</button>' +
      '</div></form>' +
      '<div class="sub-card" style="margin-bottom:12px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;justify-content:space-between;">' +
      '<div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;flex:1;">' +
      '<input id="stuSearchInp" class="input" style="max-width:260px;" value="' + S.esc(ctx.stuQuery || "") + '" placeholder="Cari nama, NIS, NISN, atau kelas..." />' +
      '<select id="stuClsFilter" class="select" style="width:160px;"><option value="ALL">Semua Kelas (' + st.students.length + ')</option>' +
      classList.map(function (c) { return '<option value="' + S.esc(c) + '" ' + (clsFilter === c ? "selected" : "") + '>' + S.esc(c) + '</option>'; }).join("") +
      '</select>' +
      '<span style="font-size:0.8rem;color:var(--text-muted);">Menampilkan <strong>' + filtered.length + '</strong> dari ' + st.students.length + ' siswa</span>' +
      '</div>' +
      (st.students.length ? '<button type="button" class="btn-danger btn-sm" id="btnClearStuAll">' + ico("trash", 13) + ' Kosongkan Daftar</button>' : "") +
      '</div>' +
      '<div class="table-wrap"><table class="data-table"><thead><tr><th>NIS / NISN</th><th>Nama Siswa</th><th>L/P</th><th>Kelas</th><th>Tgl Lahir</th><th>WA Ortu</th><th>Status</th><th>Aksi</th></tr></thead><tbody>' +
      (filtered.length ? filtered.map(function (s) {
        return '<tr><td><strong>' + S.esc(s.nis || "-") + '</strong><br><span style="color:var(--text-muted)">' + S.esc(s.nisn || "-") + '</span></td>' +
          '<td><strong>' + S.esc(s.name) + '</strong></td><td>' + S.esc(s.gender || "L") + '</td><td>' + S.esc(s.className || "-") + '</td>' +
          '<td>' + S.esc(s.birthDate || "-") + '</td><td>' + S.esc(s.parentPhone || "-") + '</td>' +
          '<td><span class="badge">' + S.esc(s.status || "Aktif") + '</span></td>' +
          '<td><div class="action-row">' +
          '<button type="button" class="btn-outline btn-sm" data-edit-stu="' + S.esc(s.id) + '">' + ico("edit", 13) + ' Edit</button>' +
          '<button type="button" class="btn-outline btn-sm" data-mutasi-stu="' + S.esc(s.id) + '">Mutasi PDF</button>' +
          '<button type="button" class="btn-danger btn-sm" data-del-stu="' + S.esc(s.id) + '">' + ico("trash", 13) + ' Hapus</button>' +
          '</div></td></tr>';
      }).join("") : '<tr><td colspan="8" style="text-align:center;color:var(--text-muted);padding:18px;">Belum ada data siswa yang cocok. Tambah manual, impor CSV/XLSX, atau muat data contoh di header workspace.</td></tr>') +
      '</tbody></table></div>';

    root.innerHTML = html;

    var btnFixCsv = root.querySelector("#btnFixCsvStudents");
    if (btnFixCsv) {
      btnFixCsv.addEventListener("click", function () {
        var fixed = 0;
        S.mutate(function () { fixed = S.fixMalformedStudentsCascade(); }, "Perbaiki Kolom CSV Siswa");
        ui().toast("Data Siswa Dirapikan", fixed + " baris data siswa yang tertukar berhasil dinormalisasi & disinkronkan.", "SUKSES");
      });
    }

    var searchInp = root.querySelector("#stuSearchInp");
    if (searchInp) {
      searchInp.addEventListener("input", function () {
        ctx.stuQuery = searchInp.value;
        ctx.render();
        var nextInp = root.querySelector("#stuSearchInp");
        if (nextInp) { nextInp.focus(); nextInp.setSelectionRange(nextInp.value.length, nextInp.value.length); }
      });
    }

    var clsPick = root.querySelector("#stuClsFilter");
    if (clsPick) {
      clsPick.addEventListener("change", function () {
        ctx.stuClass = clsPick.value;
        ctx.render();
      });
    }

    var btnClearAll = root.querySelector("#btnClearStuAll");
    if (btnClearAll) {
      btnClearAll.addEventListener("click", function () {
        ui().confirm("Kosongkan Daftar Siswa?", "Semua " + st.students.length + " data siswa akan dihapus agar Anda dapat mengimpor ulang daftar baru yang bersih.", function () {
          S.mutate(function (s) { s.students = []; ctx.editStudentId = null; }, "Kosongkan Daftar Siswa");
          ui().toast("Daftar Siswa Dikosongkan", "Silakan impor CSV/XLSX atau tambah siswa baru.", "BERSIH");
        }, "Ya, Kosongkan");
      });
    }

    var btnDlTpl = root.querySelector("#btnDlStuTpl");
    if (btnDlTpl) {
      btnDlTpl.addEventListener("click", function () {
        S.downloadBlob("template_impor_siswa.csv", S.sampleStudentCsvTemplate(), "text/csv;charset=utf-8");
        ui().toast("Template Diunduh", "Gunakan file template_impor_siswa.csv sebagai acuan kolom NIS;NISN;Nama;LP;Kelas;TglLahir;WAOrtu;Status.", "CSV");
      });
    }

    var btnCancelStu = root.querySelector("#btnCancelEditStu");
    if (btnCancelStu) btnCancelStu.addEventListener("click", function () { ctx.editStudentId = null; ctx.render(); });

    root.querySelector("#studentForm").addEventListener("submit", function (e) {
      e.preventDefault();
      var rec = {
        id: editStu ? editStu.id : S.uid("stu"),
        name: root.querySelector("#stuName").value.trim(),
        nis: root.querySelector("#stuNis").value.trim(),
        nisn: root.querySelector("#stuNisn").value.trim(),
        className: root.querySelector("#stuClass").value.trim(),
        birthDate: root.querySelector("#stuDob").value.trim(),
        parentPhone: root.querySelector("#stuWa").value.trim(),
        gender: root.querySelector("#stuGender").value,
        status: root.querySelector("#stuStatus").value
      };
      ctx.editStudentId = null;
      S.mutate(function (s) {
        if (editStu) {
          s.students = s.students.map(function (x) { return x.id === rec.id ? rec : x; });
          S.updateStudentCascade(rec.id, rec);
        } else {
          s.students.push(rec);
          S.syncStudentsToModules();
        }
      }, editStu ? "Edit Siswa" : "Tambah Siswa", rec.name + " (" + rec.className + ")");
      ui().toast(editStu ? "Data Siswa Diperbarui" : "Siswa Ditambahkan", rec.name + " (" + rec.className + ") disinkronkan ke Nilai & Presensi.", "SUKSES");
    });

    root.querySelector("#stuCsvInput").addEventListener("change", function (e) {
      var file = e.target.files && e.target.files[0];
      if (!file) return;
      var mode = (root.querySelector("#stuImportMode") && root.querySelector("#stuImportMode").value) || "append";
      function applyParsed(parsed) {
        if (!parsed || !parsed.students.length) {
          ui().toast("Impor Gagal / Kosong", "Tidak ada baris siswa valid ditemukan. Unduh Template CSV untuk format contoh.", "PERINGATAN");
          return;
        }
        S.mutate(function (s) {
          if (mode === "replace") s.students = parsed.students.slice();
          else parsed.students.forEach(function (stu) { s.students.push(stu); });
          S.syncStudentsToModules();
        }, "Impor Siswa", parsed.students.length + " siswa (" + mode + ")");
        ui().toast("Impor Siswa Berhasil", parsed.students.length + " siswa berhasil diimpor" + (parsed.skipped ? " (" + parsed.skipped + " baris dilewati)" : "") + " & disinkronkan otomatis.", "IMPOR");
      }
      if (/\.xlsx$/i.test(file.name)) {
        file.arrayBuffer().then(function (buf) { return S.readXlsxRowsFromArrayBuffer(buf); }).then(function (rows) {
          applyParsed(S.parseStudentRows(rows));
        }).catch(function (err) {
          ui().toast("Gagal Membaca Excel", err && err.message ? err.message : "Format .xlsx tidak terbaca.", "ERROR");
        });
      } else {
        var reader = new FileReader();
        reader.onload = function () { applyParsed(S.parseStudentsCsv(String(reader.result || ""))); };
        reader.readAsText(file);
      }
    });

    root.querySelector("#btnExportStuCsv").addEventListener("click", function () {
      S.exportCsv("daftar_siswa.csv", ["NIS", "NISN", "Nama", "LP", "Kelas", "TglLahir", "WAOrtu", "Status"], st.students.map(function (x) {
        return [x.nis, x.nisn, x.name, x.gender, x.className, x.birthDate, x.parentPhone, x.status];
      }));
    });

    root.querySelector("#btnPrintCardsQr").addEventListener("click", function () {
      if (!st.students.length) { ui().toast("Data Kosong", "Tambahkan siswa terlebih dahulu sebelum mencetak kartu QR.", "INFO"); return; }
      var cardsHtml = '<div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">' +
        filtered.map(function (x) {
          var qr = "SIMSEKOLAH|NIS:" + (x.nis || x.nisn || "-") + "|NAMA:" + x.name + "|KELAS:" + x.className + "|NPSN:" + (st.school.npsn || "-");
          return '<div style="border:1.5px solid #0d6e66;border-radius:10px;padding:10px;page-break-inside:avoid;">' +
            '<div style="background:#0d6e66;color:#fff;padding:5px 8px;border-radius:6px;font-weight:bold;font-size:9pt;">KARTU PELAJAR • ' + S.esc(st.school.schoolName || "SIM Sekolah") + '</div>' +
            '<div style="display:flex;justify-content:space-between;align-items:center;margin-top:8px;gap:8px;">' +
            '<div style="font-size:8.5pt;"><strong>' + S.esc(x.name) + '</strong><br>NIS: ' + S.esc(x.nis || "-") + '<br>NISN: ' + S.esc(x.nisn || "-") + '<br>Kelas: ' + S.esc(x.className) + '</div>' +
            S.buildQrMatrixSvg(qr, 60) +
            '</div></div>';
        }).join("") + '</div>';
      S.openPrintReport({ title: "Cetak Batch Kartu Pelajar QR (2x4 A4)", docType: "KARTU PELAJAR QR", bodyHtml: cardsHtml });
    });

    root.querySelector("#btnPrintBukuInduk").addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>No</th><th>NIS</th><th>NISN</th><th>Nama Lengkap</th><th>L/P</th><th>Kelas</th><th>Status</th></tr></thead><tbody>' +
        filtered.map(function (x, i) {
          return '<tr><td>' + (i + 1) + '</td><td>' + S.esc(x.nis) + '</td><td>' + S.esc(x.nisn) + '</td><td>' + S.esc(x.name) + '</td><td>' + S.esc(x.gender) + '</td><td>' + S.esc(x.className) + '</td><td>' + S.esc(x.status) + '</td></tr>';
        }).join("") + '</tbody></table>';
      S.openPrintReport({ title: "Buku Induk Peserta Didik", docType: "BUKU INDUK", bodyHtml: tbl });
    });

    root.querySelectorAll("[data-mutasi-stu]").forEach(function (b) {
      b.addEventListener("click", function () {
        var s = st.students.find(function (x) { return x.id === b.getAttribute("data-mutasi-stu"); });
        if (!s) return;
        S.openPrintReport({
          title: "Surat Keterangan Mutasi / Pindah Sekolah",
          docType: "SURAT MUTASI",
          qrPayload: "SIMSEKOLAH|MUTASI|NIS:" + s.nis + "|NAMA:" + s.name,
          bodyHtml: '<p>Yang bertanda tangan di bawah ini Kepala ' + S.esc(st.school.schoolName || "Sekolah") + ' menerangkan bahwa peserta didik:</p>' +
            '<p><strong>Nama:</strong> ' + S.esc(s.name) + '<br><strong>NIS / NISN:</strong> ' + S.esc(s.nis + " / " + (s.nisn || "-")) + '<br><strong>Kelas:</strong> ' + S.esc(s.className) + '</p>' +
            '<p>Telah tercatat dan dinyatakan dapat melanjutkan administrasi pindah/mutasi sesuai ketentuan yang berlaku.</p>'
        });
      });
    });

    root.querySelectorAll("[data-edit-stu]").forEach(function (b) {
      b.addEventListener("click", function () {
        var sid = b.getAttribute("data-edit-stu");
        var target = S.getState().students.find(function (x) { return x.id === sid; });
        if (!target) {
          ui().toast("Siswa Tidak Ditemukan", "Data siswa dengan ID tersebut tidak ditemukan.", "INFO");
          return;
        }
        var u = ui();
        if (typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Data Siswa — " + target.name,
            fields: [
              { id: "nis", label: "NIS", value: target.nis, required: true, placeholder: "Contoh: 10007" },
              { id: "nisn", label: "NISN", value: target.nisn, placeholder: "Contoh: 0091200001" },
              { id: "name", label: "Nama Lengkap Siswa", value: target.name, required: true, full: true },
              { id: "className", label: "Kelas / Rombel", value: target.className, required: true, placeholder: "VII-A / IX-D" },
              { id: "gender", label: "Jenis Kelamin (L/P)", type: "select", value: target.gender === "P" ? "P" : "L", options: [["L", "L (Laki-laki)"], ["P", "P (Perempuan)"]] },
              { id: "birthDate", label: "Tanggal Lahir (Login Ortu)", value: target.birthDate, placeholder: "15-08-2013" },
              { id: "parentPhone", label: "No. WA Orang Tua", value: target.parentPhone, placeholder: "08xxxxxxxxxx" },
              { id: "status", label: "Status Siswa", type: "select", value: target.status || "Aktif", options: ["Aktif", "PPDB Baru", "Pindah/Lulus"], full: true }
            ],
            onSave: function (vals, setErr) {
              if (!vals.name || !vals.nis) {
                setErr("Nama Lengkap Siswa dan NIS wajib diisi.");
                return false;
              }
              var rec = {
                id: target.id,
                nis: vals.nis,
                nisn: vals.nisn || "",
                name: vals.name,
                className: vals.className || "VII-A",
                gender: vals.gender === "P" ? "P" : "L",
                birthDate: vals.birthDate || "",
                parentPhone: vals.parentPhone || "",
                status: vals.status || "Aktif"
              };
              S.mutate(function (s) {
                s.students = s.students.map(function (x) { return x.id === rec.id ? rec : x; });
                S.updateStudentCascade(rec.id, rec);
              }, "Edit Siswa", rec.name + " (" + rec.className + ")");
              u.toast("Data Siswa Diperbarui", rec.name + " (" + rec.className + ") disinkronkan ke Nilai, Presensi & 7 Kebiasaan.", "TERSIMPAN");
            }
          });
        } else {
          ctx.editStudentId = sid;
          ctx.render();
        }
      });
    });

    root.querySelectorAll("[data-del-stu]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-stu");
        var target = st.students.find(function (x) { return x.id === id; });
        if (!target) return;
        ui().confirm("Hapus Data Siswa", "Hapus siswa \"" + target.name + "\" (" + target.className + ") dari Daftar Siswa?", function () {
          S.mutate(function (s) {
            s.students = s.students.filter(function (x) { return x.id !== id; });
            if (ctx.editStudentId === id) ctx.editStudentId = null;
          }, "Hapus Siswa", target.name);
          ui().toast("Siswa Dihapus", target.name, "HAPUS");
        }, "Hapus");
      });
    });
  };

  // =========================================================================
  // 3. ABSENSI QR + TTS KIOSK, MATRIKS 1-31 & IZIN ONLINE ORANG TUA
  // =========================================================================
  CoreModules.attendance = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var sub = ctx.subTab || "daily";
    var dateIso = ctx.attDate || S.todayIso();

    var html = '<div class="ws-subtabs">' +
      '<button type="button" class="ws-subtab ' + (sub === "daily" ? "is-active" : "") + '" data-sub="daily">Presensi Harian &amp; Mode Kiosk QR/TTS</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "matrix" ? "is-active" : "") + '" data-sub="matrix">Matriks 1–31 &amp; WA Belum Hadir</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "leave" ? "is-active" : "") + '" data-sub="leave">Izin &amp; Sakit Online (' + st.leaveRequests.filter(function (l) { return l.status === "PENDING"; }).length + ')</button>' +
      '</div>';

    if (sub === "matrix") {
      var monthPrefix = dateIso.slice(0, 7);
      var days = [];
      for (var d = 1; d <= 31; d++) days.push(String(d).padStart(2, "0"));
      html += '<div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;margin-bottom:12px;">' +
        '<input type="month" id="attMonthPick" class="input" style="width:170px;" value="' + S.esc(monthPrefix) + '" />' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintMatrix">' + ico("printer", 14) + ' Cetak Matriks 1–31 PDF</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnCsvMatrix">Ekspor CSV Matriks</button>' +
        '<button type="button" class="btn-primary btn-sm" id="btnWaAbsent">' + ico("message", 14) + ' WA Semua Belum Hadir Hari Ini</button>' +
        '</div>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Siswa</th><th>Kls</th>' +
        days.map(function (dd) { return '<th style="padding:4px;text-align:center;">' + dd + '</th>'; }).join("") +
        '<th>H</th><th>S/I</th><th>A</th></tr></thead><tbody>' +
        st.students.map(function (stu) {
          var map = {};
          st.attendance.filter(function (a) { return a.studentId === stu.id && a.date.indexOf(monthPrefix) === 0; }).forEach(function (a) {
            map[a.date.slice(8, 10)] = a.status;
          });
          var h = 0, si = 0, al = 0;
          var cells = days.map(function (dd) {
            var v = map[dd] || "-";
            if (v === "H" || v === "T") h++;
            else if (v === "S" || v === "I") si++;
            else if (v === "A") al++;
            return '<td style="padding:4px;text-align:center;font-weight:700;">' + S.esc(v) + '</td>';
          }).join("");
          return '<tr><td><strong>' + S.esc(stu.name) + '</strong></td><td>' + S.esc(stu.className) + '</td>' + cells + '<td>' + h + '</td><td>' + si + '</td><td>' + al + '</td></tr>';
        }).join("") +
        '</tbody></table></div>';
    } else if (sub === "leave") {
      html += '<div class="panel-card" style="margin-bottom:12px;"><h4>Antrean Pengajuan Izin / Sakit Orang Tua</h4>' +
        '<p style="font-size:0.8rem;color:var(--text-muted);margin-bottom:10px;">Menyetujui pengajuan otomatis mencatat presensi siswa sebagai Izin (I) atau Sakit (S).</p>' +
        (st.leaveRequests.length ? st.leaveRequests.map(function (lr) {
          return '<div class="agenda-item" style="margin-bottom:8px;"><div>' +
            '<span class="badge">' + S.esc(lr.type) + ' • ' + S.esc(lr.status) + '</span>' +
            '<div style="font-weight:700;margin-top:3px;">' + S.esc(lr.studentName) + ' (' + S.esc(lr.className) + ') — ' + S.esc(lr.date) + '</div>' +
            '<div style="font-size:0.8rem;color:var(--text-muted);">Alasan: ' + S.esc(lr.reason) + '</div></div>' +
            '<div class="action-row">' +
            (lr.status === "PENDING" ? '<button type="button" class="btn-primary btn-sm" data-approve-lr="' + S.esc(lr.id) + '">Setujui</button><button type="button" class="btn-outline btn-sm" data-reject-lr="' + S.esc(lr.id) + '">Tolak</button>' : "") +
            '<button type="button" class="btn-danger btn-sm" data-del-lr="' + S.esc(lr.id) + '">' + ico("trash", 13) + ' Hapus</button></div>' +
            '</div>';
        }).join("") : '<div class="sub-card">Belum ada pengajuan izin/sakit. Orang tua dapat mengirimnya melalui Portal Siswa / Orang Tua.</div>') +
        '</div>';
    } else {
      html += '<div class="grid-2" style="margin-bottom:14px;">' +
        '<div class="sub-card"><h4>Mode Kiosk Gerbang (Scan QR / Input NIS + Suara TTS)</h4>' +
        '<div style="display:flex;gap:8px;margin:8px 0;">' +
        '<input id="kioskInput" class="input" placeholder="Ketik/Scan NIS atau Payload QR (SIMSEKOLAH|NIS:...)" />' +
        '<button type="button" class="btn-primary btn-sm" id="btnKioskCheckIn">' + ico("volume", 14) + ' Absen</button>' +
        '</div><div id="kioskStatus" style="font-size:0.8rem;color:var(--accent);font-weight:700;">Siap mencatat kehadiran &amp; menyapa suara siswa.</div></div>' +
        '<div class="sub-card"><h4>Tanggal Presensi Harian</h4>' +
        '<div style="display:flex;gap:8px;align-items:center;margin-top:8px;">' +
        '<input type="date" id="attDatePick" class="input" value="' + S.esc(dateIso) + '" />' +
        '<button type="button" class="btn-outline btn-sm" id="btnMarkAllHadir">Semua Hadir</button>' +
        '</div></div></div>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>NIS</th><th>Nama Siswa</th><th>Kelas</th><th>Status Hari Ini</th><th>Catatan &amp; Aksi</th></tr></thead><tbody>' +
        (st.students.length ? st.students.map(function (stu) {
          var rec = st.attendance.find(function (a) { return a.studentId === stu.id && a.date === dateIso; });
          var cur = rec ? rec.status : "-";
          var btns = ["H", "T", "I", "S", "A"].map(function (code) {
            return '<button type="button" class="ws-subtab ' + (cur === code ? "is-active" : "") + '" data-att-stu="' + S.esc(stu.id) + '" data-att-val="' + code + '">' + code + '</button>';
          }).join(" ");
          return '<tr><td>' + S.esc(stu.nis) + '</td><td><strong>' + S.esc(stu.name) + '</strong>' + (rec && rec.note ? '<br><small style="color:var(--text-muted);">' + S.esc(rec.note) + '</small>' : "") + '</td><td>' + S.esc(stu.className) + '</td><td>' + btns + '</td>' +
            '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-att="' + S.esc(stu.id) + '">' + ico("edit", 13) + ' Edit</button><button type="button" class="btn-outline btn-sm" data-wa-stu="' + S.esc(stu.id) + '">' + ico("message", 13) + ' WA Ortu</button></div></td></tr>';
        }).join("") : '<tr><td colspan="5" style="text-align:center;padding:16px;color:var(--text-muted);">Belum ada siswa. Tambahkan di modul Daftar Siswa.</td></tr>') +
        '</tbody></table></div>';
    }

    root.innerHTML = html;

    root.querySelectorAll("[data-sub]").forEach(function (b) {
      b.addEventListener("click", function () { ctx.setSubTab(b.getAttribute("data-sub")); });
    });

    function speakIndo(txt) {
      try {
        if ("speechSynthesis" in window) {
          var u = new SpeechSynthesisUtterance(txt);
          u.lang = "id-ID";
          window.speechSynthesis.cancel();
          window.speechSynthesis.speak(u);
        }
      } catch (e) {}
    }

    function setAtt(stu, statusVal, noteTxt) {
      S.mutate(function (s) {
        s.attendance = s.attendance.filter(function (a) { return !(a.studentId === stu.id && a.date === dateIso); });
        s.attendance.unshift({ id: S.uid("att"), date: dateIso, studentId: stu.id, name: stu.name, nis: stu.nis, className: stu.className, status: statusVal, note: noteTxt || "" });
      }, "Presensi Siswa", stu.name + " -> " + statusVal + " (" + dateIso + ")");
    }

    var datePick = root.querySelector("#attDatePick");
    if (datePick) datePick.addEventListener("change", function () { ctx.attDate = datePick.value; ctx.render(); });

    var btnAll = root.querySelector("#btnMarkAllHadir");
    if (btnAll) {
      btnAll.addEventListener("click", function () {
        S.mutate(function (s) {
          s.students.forEach(function (stu) {
            s.attendance = s.attendance.filter(function (a) { return !(a.studentId === stu.id && a.date === dateIso); });
            s.attendance.unshift({ id: S.uid("att"), date: dateIso, studentId: stu.id, name: stu.name, nis: stu.nis, className: stu.className, status: "H", note: "" });
          });
        }, "Presensi Massal", "Semua siswa hadir pada " + dateIso);
      });
    }

    var btnKiosk = root.querySelector("#btnKioskCheckIn");
    if (btnKiosk) {
      btnKiosk.addEventListener("click", function () {
        var raw = (root.querySelector("#kioskInput").value || "").trim();
        var m = raw.match(/NIS:([^|]+)/i);
        var key = (m ? m[1] : raw).toLowerCase();
        var stu = st.students.find(function (x) {
          return (x.nis && x.nis.toLowerCase() === key) || (x.nisn && x.nisn.toLowerCase() === key) || x.name.toLowerCase().indexOf(key) >= 0;
        });
        if (!stu) { ui().toast("Siswa Tidak Ditemukan", "Tidak ada siswa cocok dengan kode: " + raw, "INFO"); return; }
        var now = new Date();
        var startParts = (st.school.schoolStartHm || "07:00").split(":");
        var limitMin = Number(startParts[0] || 7) * 60 + Number(startParts[1] || 0);
        var nowMin = now.getHours() * 60 + now.getMinutes();
        var isLate = nowMin > limitMin;
        setAtt(stu, isLate ? "T" : "H", isLate ? "Terlambat Kiosk" : "Tepat waktu");
        var greet = "Selamat pagi " + stu.name + ", tercatat " + (isLate ? "terlambat" : "hadir tepat waktu");
        speakIndo(greet);
      });
    }

    root.querySelectorAll("[data-att-stu]").forEach(function (b) {
      b.addEventListener("click", function () {
        var stu = st.students.find(function (x) { return x.id === b.getAttribute("data-att-stu"); });
        if (stu) setAtt(stu, b.getAttribute("data-att-val"), "");
      });
    });

    root.querySelectorAll("[data-wa-stu]").forEach(function (b) {
      b.addEventListener("click", function () {
        var stu = st.students.find(function (x) { return x.id === b.getAttribute("data-wa-stu"); });
        if (!stu) return;
        var rec = st.attendance.find(function (a) { return a.studentId === stu.id && a.date === dateIso; });
        var stLabel = rec ? rec.status : "Belum Hadir";
        var msg = "Info Kehadiran " + (st.school.schoolName || "Sekolah") + " (" + dateIso + ")\nSiswa: " + stu.name + " (" + stu.className + ")\nStatus: " + stLabel;
        var phone = (stu.parentPhone || "").replace(/\D/g, "").replace(/^0/, "62");
        window.open("https://wa.me/" + (phone || "628315882350") + "?text=" + encodeURIComponent(msg), "_blank");
      });
    });

    var btnWaAbs = root.querySelector("#btnWaAbsent");
    if (btnWaAbs) {
      btnWaAbs.addEventListener("click", function () {
        var notPresent = st.students.filter(function (stu) {
          var rec = st.attendance.find(function (a) { return a.studentId === stu.id && a.date === dateIso; });
          return !rec || (rec.status !== "H" && rec.status !== "T");
        });
        var txt = "Daftar Siswa Belum Hadir (" + dateIso + "):\n" + (notPresent.length ? notPresent.map(function (x, i) { return (i + 1) + ". " + x.name + " (" + x.className + ")"; }).join("\n") : "Semua siswa hadir!");
        window.open("https://wa.me/628315882350?text=" + encodeURIComponent(txt), "_blank");
      });
    }

    var btnPrintM = root.querySelector("#btnPrintMatrix");
    if (btnPrintM) {
      btnPrintM.addEventListener("click", function () {
        var m = root.querySelector("#attMonthPick").value;
        var tbl = '<table class="rpt"><thead><tr><th>Nama</th><th>Kelas</th><th>Hadir</th><th>Sakit/Izin</th><th>Alpa</th></tr></thead><tbody>' +
          st.students.map(function (stu) {
            var list = st.attendance.filter(function (a) { return a.studentId === stu.id && a.date.indexOf(m) === 0; });
            return '<tr><td>' + S.esc(stu.name) + '</td><td>' + S.esc(stu.className) + '</td><td>' + list.filter(function (a) { return a.status === "H" || a.status === "T"; }).length + '</td><td>' + list.filter(function (a) { return a.status === "S" || a.status === "I"; }).length + '</td><td>' + list.filter(function (a) { return a.status === "A"; }).length + '</td></tr>';
          }).join("") + '</tbody></table>';
        S.openPrintReport({ title: "Rekap Kehadiran Bulanan (" + m + ")", docType: "MATRIKS PRESENSI", bodyHtml: tbl });
      });
    }

    var btnCsvM = root.querySelector("#btnCsvMatrix");
    if (btnCsvM) {
      btnCsvM.addEventListener("click", function () {
        var m = root.querySelector("#attMonthPick").value;
        S.exportCsv("matriks_absen_" + m + ".csv", ["Nama", "Kelas", "Tanggal", "Status"], st.attendance.filter(function (a) { return a.date.indexOf(m) === 0; }).map(function (a) { return [a.name, a.className, a.date, a.status]; }));
      });
    }

    root.querySelectorAll("[data-edit-att]").forEach(function (b) {
      b.addEventListener("click", function () {
        var stuId = b.getAttribute("data-edit-att");
        var stu = st.students.find(function (x) { return x.id === stuId; });
        if (!stu) return;
        var rec = st.attendance.find(function (a) { return a.studentId === stu.id && a.date === dateIso; });
        var u = ui();
        if (typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Presensi — " + stu.name + " (" + dateIso + ")",
            fields: [
              { id: "status", label: "Status Kehadiran", type: "select", value: rec ? rec.status : "H", options: [["H", "H (Hadir)"], ["T", "T (Terlambat)"], ["I", "I (Izin)"], ["S", "S (Sakit)"], ["A", "A (Alpa)"]] },
              { id: "note", label: "Keterangan / Jam Datang", value: rec ? (rec.note || "") : "", full: true, placeholder: "Contoh: Hadir tepat waktu / Izin acara keluarga" }
            ],
            onSave: function (vals) {
              setAtt(stu, vals.status || "H", vals.note || "");
              u.toast("Presensi Diperbarui", stu.name + " -> " + (vals.status || "H"), "TERSIMPAN");
            }
          });
        }
      });
    });

    root.querySelectorAll("[data-approve-lr]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-approve-lr");
        S.mutate(function (s) {
          var lr = s.leaveRequests.find(function (x) { return x.id === id; });
          if (!lr) return;
          lr.status = "DISETUJUI";
          var stu = s.students.find(function (x) { return x.nis === lr.nis || x.name.toLowerCase() === lr.studentName.toLowerCase(); });
          if (stu) {
            s.attendance = s.attendance.filter(function (a) { return !(a.studentId === stu.id && a.date === lr.date); });
            s.attendance.unshift({ id: S.uid("att"), date: lr.date, studentId: stu.id, name: stu.name, nis: stu.nis, className: stu.className, status: lr.type === "SAKIT" ? "S" : "I", note: lr.reason });
          }
        }, "Setujui Izin Siswa", id);
        ui().toast("Pengajuan Disetujui", "Presensi siswa otomatis diperbarui.", "DISETUJUI");
      });
    });

    root.querySelectorAll("[data-reject-lr]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-reject-lr");
        S.mutate(function (s) {
          var lr = s.leaveRequests.find(function (x) { return x.id === id; });
          if (lr) lr.status = "DITOLAK";
        }, "Tolak Izin Siswa", id);
        ui().toast("Pengajuan Ditolak", "Status pengajuan diperbarui.", "DITOLAK");
      });
    });

    root.querySelectorAll("[data-del-lr]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-lr");
        ui().confirm("Hapus Pengajuan Izin", "Hapus catatan pengajuan izin/sakit ini?", function () {
          S.mutate(function (s) { s.leaveRequests = s.leaveRequests.filter(function (x) { return x.id !== id; }); }, "Hapus Pengajuan Izin", id);
          ui().toast("Pengajuan Dihapus", "Catatan izin dihapus.", "HAPUS");
        }, "Hapus");
      });
    });
  };

  // =========================================================================
  // 4. BUKU NILAI PRO, FORMATIF HARIAN, KATROL 5 METODE, LJK & ANALISIS REMEDIAL
  // =========================================================================
  CoreModules.gradebook = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var sub = ctx.subTab || "rekap";

    var html = '<div class="ws-subtabs">' +
      '<button type="button" class="ws-subtab ' + (sub === "rekap" ? "is-active" : "") + '" data-sub="rekap">Rekap KKTP &amp; Multi-Kolom</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "harian" ? "is-active" : "") + '" data-sub="harian">Nilai Harian (Formatif)</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "katrol" ? "is-active" : "") + '" data-sub="katrol">Katrol Nilai (5 Metode)</button>' +
      '<button type="button" class="ws-subtab ' + (sub === "ljk" ? "is-active" : "") + '" data-sub="ljk">Koreksi LJK &amp; Analisis Remedial</button>' +
      '</div>';

    if (sub === "harian") {
      var editFmt = ctx.editFmtId ? st.formativeSessions.find(function (x) { return x.id === ctx.editFmtId; }) : null;
      if (ctx.editFmtId && !editFmt) ctx.editFmtId = null;
      html += '<form id="fmtForm" class="sub-card ' + (editFmt ? "edit-form-active" : "") + '" style="margin-bottom:12px;">' +
        (editFmt ? '<div class="edit-banner"><span>Mengedit Sesi: ' + S.esc(editFmt.title) + '</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditFmt">Batal Edit</button></div>' : "") +
        '<h4>' + (editFmt ? "Edit Sesi Nilai Harian" : "Tambah Sesi Nilai Harian (Kuis / Tugas / UH)") + '</h4>' +
        '<div class="grid-3">' +
        '<div class="field-group"><label class="field-label">Judul Sesi</label><input id="fmtTitle" class="input" required value="' + S.esc(editFmt ? editFmt.title : "") + '" placeholder="Kuis Bab 1" /></div>' +
        '<div class="field-group"><label class="field-label">Kategori</label><select id="fmtCat" class="select">' +
        ["Kuis", "Tugas/PR", "Ulangan Harian", "Praktik"].map(function (c) { return '<option ' + (editFmt && editFmt.category === c ? "selected" : "") + '>' + c + '</option>'; }).join("") +
        '</select></div>' +
        '<div class="field-group"><label class="field-label">Nilai Default Kelas</label><input id="fmtDef" type="number" class="input" value="80" min="0" max="100" ' + (editFmt ? "disabled" : "") + ' /></div>' +
        '</div>' +
        '<div style="display:flex;gap:8px;flex-wrap:wrap;">' +
        '<button type="submit" class="btn-primary btn-sm">' + ico(editFmt ? "checkCircle" : "plus", 14) + (editFmt ? " Simpan Perubahan Sesi" : " Buat Sesi Harian") + '</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnSyncFmtToGradebook">' + ico("refresh", 14) + ' Sinkron Rata-Rata ke Kolom Formatif</button>' +
        '</div></form>' +
        (st.formativeSessions.length ? st.formativeSessions.map(function (fs) {
          return '<div class="panel-card" style="margin-bottom:10px;"><div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:8px;">' +
            '<strong>' + S.esc(fs.title) + ' (' + S.esc(fs.category) + ' • ' + S.esc(fs.date) + ')</strong>' +
            '<div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-fmt="' + S.esc(fs.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-fmt="' + S.esc(fs.id) + '">' + ico("trash", 13) + ' Hapus</button></div></div>' +
            '<div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(170px,1fr));gap:6px;">' +
            st.students.map(function (stu) {
              var sc = fs.scores[stu.id] != null ? fs.scores[stu.id] : 80;
              return '<div class="sub-card" style="padding:8px;"><div style="font-size:0.75rem;font-weight:700;">' + S.esc(stu.name) + '</div>' +
                '<input type="number" min="0" max="100" class="input" style="margin-top:4px;padding:5px 8px;" data-fmt-sid="' + S.esc(fs.id) + '" data-fmt-stu="' + S.esc(stu.id) + '" value="' + S.esc(sc) + '" /></div>';
            }).join("") +
            '</div></div>';
        }).join("") : '<div class="sub-card">Belum ada sesi nilai harian. Buat sesi di atas lalu sinkronkan ke Buku Nilai!</div>');
    } else if (sub === "katrol") {
      html += '<div class="panel-card" style="margin-bottom:12px;">' +
        '<h4>Studio Katrol Nilai Transparan (Nilai Asli Terkunci Aman)</h4>' +
        '<p style="font-size:0.8rem;color:var(--text-muted);margin-bottom:10px;">Pilih metode penyesuaian. Nilai asli tetap dipertahankan untuk transparansi supervisi dan dapat direset kapan saja.</p>' +
        '<div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:10px;">' +
        '<button type="button" class="btn-outline btn-sm" data-curve="kktp">1. Tuntas Batas KKTP (' + st.kktpThreshold + ')</button>' +
        '<button type="button" class="btn-outline btn-sm" data-curve="minmax">2. Skala Linear (75–96)</button>' +
        '<button type="button" class="btn-outline btn-sm" data-curve="plus5">3. Tambah +5 Poin (Max 98)</button>' +
        '<button type="button" class="btn-outline btn-sm" data-curve="sqrt">4. Kurva Akar Kuadrat (√x × 10)</button>' +
        '<button type="button" class="btn-outline btn-sm" data-curve="att">5. Bonus Kehadiran (+3 jika ≥90%)</button>' +
        '<button type="button" class="btn-danger btn-sm" id="btnResetCurve">Reset ke Nilai Asli</button>' +
        '<button type="button" class="btn-primary btn-sm" id="btnPrintKatrol">' + ico("printer", 14) + ' Berita Acara Katrol PDF</button>' +
        '</div></div>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Siswa</th><th>Kelas</th><th>Nilai Asli</th><th>Nilai Akhir (Terkoreksi)</th><th>Selisih</th><th>Status KKTP</th></tr></thead><tbody>' +
        st.grades.map(function (g) {
          var raw = S.computeRawFinal(g);
          var fin = S.computeWeightedFinal(g);
          var diff = Math.round((fin - raw) * 10) / 10;
          var pass = fin >= st.kktpThreshold;
          return '<tr><td><strong>' + S.esc(g.name) + '</strong></td><td>' + S.esc(g.className) + '</td><td>' + raw + '</td><td><strong>' + fin + '</strong></td>' +
            '<td>' + (diff > 0 ? "+" + diff : diff) + '</td>' +
            '<td><span class="badge ' + (pass ? "badge-ok" : "badge-danger") + '">' + (pass ? "Tuntas" : "Remedial") + '</span></td></tr>';
        }).join("") + '</tbody></table></div>';
    } else if (sub === "ljk") {
      var editLjk = ctx.editLjkId ? st.ljkSessions.find(function (x) { return x.id === ctx.editLjkId; }) : null;
      if (ctx.editLjkId && !editLjk) ctx.editLjkId = null;
      html += '<div class="grid-2" style="margin-bottom:14px;">' +
        '<form id="ljkForm" class="panel-card ' + (editLjk ? "edit-form-active" : "") + '">' +
        (editLjk ? '<div class="edit-banner"><span>Edit LJK: ' + S.esc(editLjk.studentName) + '</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditLjk">Batal</button></div>' : "") +
        '<h4>' + (editLjk ? "Edit Lembar LJK Siswa" : "Koreksi LJK Pintar &amp; Analisis Butir") + '</h4>' +
        '<div class="field-group"><label class="field-label">Kunci Jawaban PG (contoh 10 soal: ABCDABCDAB)</label><input id="ljkKey" class="input" value="' + S.esc(editLjk ? editLjk.key : (ctx.ljkKey || "ABCDABCDAB")) + '" required /></div>' +
        '<div class="field-group"><label class="field-label">Pilih Siswa</label><select id="ljkStu" class="select">' +
        st.students.map(function (stu) { return '<option value="' + S.esc(stu.id) + '" ' + (editLjk && editLjk.studentId === stu.id ? "selected" : "") + '>' + S.esc(stu.name + " (" + stu.className + ")") + '</option>'; }).join("") +
        '</select></div>' +
        '<div class="field-group"><label class="field-label">Jawaban Siswa (Ketik / Scan)</label><input id="ljkAns" class="input" value="' + S.esc(editLjk ? editLjk.answer : "") + '" placeholder="ABCDABCCAB" required /></div>' +
        '<div style="display:flex;gap:8px;flex-wrap:wrap;">' +
        '<button type="submit" class="btn-primary btn-sm">' + (editLjk ? "Simpan Koreksi LJK" : "Koreksi &amp; Simpan LJK") + '</button>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintLjkBlank">' + ico("printer", 14) + ' Cetak Template LJK Kosong A4</button>' +
        '</div></form>' +
        '<div class="panel-card"><h4>Ringkasan Program Remedial &amp; Pengayaan (MAX)</h4>' +
        '<p style="font-size:0.8rem;color:var(--text-muted);margin-bottom:8px;">Siswa di bawah KKTP (' + st.kktpThreshold + ') masuk daftar Remedial; nilai akhir menggunakan MAX(Awal, Remedial).</p>' +
        '<button type="button" class="btn-outline btn-sm" id="btnPrintRemedial">' + ico("printer", 14) + ' Cetak Analisis &amp; Remedial PDF</button> ' +
        '<button type="button" class="btn-outline btn-sm" id="btnSyncLjkToSas">' + ico("refresh", 14) + ' Sinkron Nilai LJK ke Kolom SAS</button>' +
        '<div style="margin-top:10px;max-height:220px;overflow-y:auto;">' +
        (st.ljkSessions.length ? st.ljkSessions.map(function (l) {
          return '<div class="sub-card" style="padding:8px;margin-bottom:6px;display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">' +
            '<div><strong>' + S.esc(l.studentName) + '</strong> • Skor: <strong>' + l.score + '</strong> (' + l.correct + '/' + l.total + ') ' +
            '<span class="badge ' + (l.score >= st.kktpThreshold ? "badge-ok" : "badge-warn") + '">' + (l.score >= st.kktpThreshold ? "Tuntas" : "Remedial") + '</span></div>' +
            '<div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-ljk="' + S.esc(l.id) + '">' + ico("edit", 13) + ' Edit</button>' +
            '<button type="button" class="btn-danger btn-sm" data-del-ljk="' + S.esc(l.id) + '">' + ico("trash", 13) + ' Hapus</button></div></div>';
        }).join("") : '<div style="font-size:0.8rem;color:var(--text-muted);">Belum ada lembar LJK dikoreksi.</div>') +
        '</div></div></div>';
    } else {
      var avgClass = st.grades.length ? Math.round(st.grades.reduce(function (a, g) { return a + S.computeWeightedFinal(g); }, 0) / st.grades.length * 10) / 10 : 0;
      var passCount = st.grades.filter(function (g) { return S.computeWeightedFinal(g) >= st.kktpThreshold; }).length;
      html += '<div class="grid-kpi">' +
        '<div class="kpi-box"><div class="kpi-label">Siswa Dinilai</div><div class="kpi-val">' + st.grades.length + '</div></div>' +
        '<div class="kpi-box"><div class="kpi-label">Rata-Rata Kelas</div><div class="kpi-val">' + avgClass + '</div></div>' +
        '<div class="kpi-box"><div class="kpi-label">Ketuntasan (≥' + st.kktpThreshold + ')</div><div class="kpi-val">' + passCount + '/' + st.grades.length + '</div></div>' +
        '</div>' +
        '<div class="sub-card" style="margin-bottom:12px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;justify-content:space-between;">' +
        '<div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">' +
        '<label class="field-label">Batas KKTP:</label><input id="kktpInput" type="number" class="input" style="width:76px;" value="' + st.kktpThreshold + '" />' +
        '<button type="button" class="btn-outline btn-sm" id="btnSyncStuGrades">Tarik dari Daftar Siswa</button>' +
        '</div>' +
        '<div style="display:flex;gap:6px;flex-wrap:wrap;">' +
        '<button type="button" class="btn-outline btn-sm" id="btnExportGradeCsv">Ekspor CSV e-Rapor</button>' +
        '<button type="button" class="btn-primary btn-sm" id="btnPrintGradePdf">' + ico("printer", 14) + ' Cetak Leger Nilai PDF</button>' +
        '</div></div>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>Siswa</th><th>Kls</th><th>Fmt</th><th>Tgs</th><th>Prk</th><th>STS</th><th>SAS</th><th>Pry</th><th>Akhir</th><th>Status</th><th>Aksi</th></tr></thead><tbody>' +
        (st.grades.length ? st.grades.map(function (g) {
          var fin = S.computeWeightedFinal(g);
          var pass = fin >= st.kktpThreshold;
          var cols = ["formatif", "tugas", "praktik", "sts", "sas", "proyek"].map(function (k) {
            return '<td><input type="number" min="0" max="100" class="input" style="width:58px;padding:4px 6px;" data-grd-id="' + S.esc(g.id) + '" data-grd-col="' + k + '" value="' + S.esc(g[k] || 0) + '" /></td>';
          }).join("");
          return '<tr><td><strong>' + S.esc(g.name) + '</strong></td><td>' + S.esc(g.className) + '</td>' + cols +
            '<td><strong>' + fin + '</strong></td><td><span class="badge ' + (pass ? "badge-ok" : "badge-danger") + '">' + (pass ? "Tuntas" : "Remedial") + '</span></td>' +
            '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-grd="' + S.esc(g.id) + '">' + ico("edit", 13) + ' Edit</button><button type="button" class="btn-danger btn-sm" data-del-grd="' + S.esc(g.id) + '">' + ico("trash", 13) + ' Hapus</button></div></td></tr>';
        }).join("") : '<tr><td colspan="11" style="text-align:center;padding:16px;color:var(--text-muted);">Belum ada data nilai.</td></tr>') +
        '</tbody></table></div>';
    }

    root.innerHTML = html;

    root.querySelectorAll("[data-sub]").forEach(function (b) {
      b.addEventListener("click", function () { ctx.setSubTab(b.getAttribute("data-sub")); });
    });

    root.querySelectorAll("[data-grd-id]").forEach(function (inp) {
      inp.addEventListener("change", function () {
        var id = inp.getAttribute("data-grd-id");
        var col = inp.getAttribute("data-grd-col");
        var val = Math.min(100, Math.max(0, Number(inp.value) || 0));
        S.mutate(function (s) {
          var g = s.grades.find(function (x) { return x.id === id; });
          if (g) { g[col] = val; g.curved = null; }
        });
      });
    });

    var kktpInp = root.querySelector("#kktpInput");
    if (kktpInp) kktpInp.addEventListener("change", function () {
      S.mutate(function (s) { s.kktpThreshold = Math.min(100, Math.max(1, Number(kktpInp.value) || 75)); }, "Ubah KKTP", "Batas KKTP: " + kktpInp.value);
    });

    var btnSyncStu = root.querySelector("#btnSyncStuGrades");
    if (btnSyncStu) btnSyncStu.addEventListener("click", function () {
      S.mutate(function () { S.syncStudentsToModules(); }, "Sinkron Daftar Siswa ke Nilai");
    });

    var btnCsv = root.querySelector("#btnExportGradeCsv");
    if (btnCsv) btnCsv.addEventListener("click", function () {
      S.exportCsv("rekap_nilai_kktp.csv", ["NIS", "Nama", "Kelas", "Formatif", "Tugas", "Praktik", "STS", "SAS", "Proyek", "NilaiAkhir", "Status"], st.grades.map(function (g) {
        var fin = S.computeWeightedFinal(g);
        return [g.nis, g.name, g.className, g.formatif, g.tugas, g.praktik, g.sts, g.sas, g.proyek, fin, fin >= st.kktpThreshold ? "Tuntas" : "Remedial"];
      }));
    });

    var btnPrintG = root.querySelector("#btnPrintGradePdf");
    if (btnPrintG) btnPrintG.addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>No</th><th>Nama</th><th>Kls</th><th>Fmt</th><th>Tgs</th><th>STS</th><th>SAS</th><th>Akhir</th><th>Ket</th></tr></thead><tbody>' +
        st.grades.map(function (g, i) {
          var fin = S.computeWeightedFinal(g);
          return '<tr><td>' + (i + 1) + '</td><td>' + S.esc(g.name) + '</td><td>' + S.esc(g.className) + '</td><td>' + g.formatif + '</td><td>' + g.tugas + '</td><td>' + g.sts + '</td><td>' + g.sas + '</td><td><strong>' + fin + '</strong></td><td>' + (fin >= st.kktpThreshold ? "Tuntas" : "Remedial") + '</td></tr>';
        }).join("") + '</tbody></table>';
      S.openPrintReport({ title: "Rekap Daftar Nilai & Ketuntasan KKTP", docType: "BUKU NILAI PRO", bodyHtml: tbl });
    });

    var btnCancelFmt = root.querySelector("#btnCancelEditFmt");
    if (btnCancelFmt) btnCancelFmt.addEventListener("click", function () { ctx.editFmtId = null; ctx.render(); });

    var fmtForm = root.querySelector("#fmtForm");
    if (fmtForm) {
      fmtForm.addEventListener("submit", function (e) {
        e.preventDefault();
        var title = root.querySelector("#fmtTitle").value.trim();
        var cat = root.querySelector("#fmtCat").value;
        if (ctx.editFmtId) {
          var targetId = ctx.editFmtId;
          ctx.editFmtId = null;
          S.mutate(function (s) {
            var fs = s.formativeSessions.find(function (x) { return x.id === targetId; });
            if (fs) { fs.title = title; fs.category = cat; }
          }, "Edit Sesi Formatif", title);
          return;
        }
        var def = Number(root.querySelector("#fmtDef").value) || 80;
        var scores = {};
        st.students.forEach(function (stu) { scores[stu.id] = def; });
        S.mutate(function (s) {
          s.formativeSessions.unshift({
            id: S.uid("fmt"), title: title, category: cat, date: S.todayIso(), scores: scores
          });
        }, "Buat Sesi Formatif", title);
      });
    }

    root.querySelectorAll("[data-edit-fmt]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-fmt");
        var fs = st.formativeSessions.find(function (x) { return x.id === id; });
        var u = ui();
        if (fs && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Sesi Nilai Harian — " + fs.title,
            fields: [
              { id: "title", label: "Judul Sesi", value: fs.title, required: true, full: true },
              { id: "category", label: "Kategori", type: "select", value: fs.category, options: ["Kuis", "Tugas/PR", "Ulangan Harian", "Praktik"], full: true }
            ],
            onSave: function (vals, setErr) {
              if (!vals.title) { setErr("Judul sesi wajib diisi."); return false; }
              S.mutate(function (s) {
                var target = s.formativeSessions.find(function (x) { return x.id === id; });
                if (target) { target.title = vals.title; target.category = vals.category; }
              }, "Edit Sesi Formatif", vals.title);
              u.toast("Sesi Harian Diperbarui", vals.title, "TERSIMPAN");
            }
          });
        } else {
          ctx.editFmtId = id;
          ctx.render();
        }
      });
    });

    root.querySelectorAll("[data-fmt-sid]").forEach(function (inp) {
      inp.addEventListener("change", function () {
        var sid = inp.getAttribute("data-fmt-sid"), stuId = inp.getAttribute("data-fmt-stu");
        S.mutate(function (s) {
          var fs = s.formativeSessions.find(function (x) { return x.id === sid; });
          if (fs) fs.scores[stuId] = Math.min(100, Math.max(0, Number(inp.value) || 0));
        });
      });
    });

    root.querySelectorAll("[data-del-fmt]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-fmt");
        var fs = st.formativeSessions.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Sesi Nilai Harian", "Hapus sesi \"" + (fs ? fs.title : id) + "\"?", function () {
          S.mutate(function (s) { s.formativeSessions = s.formativeSessions.filter(function (x) { return x.id !== id; }); if (ctx.editFmtId === id) ctx.editFmtId = null; }, "Hapus Sesi Formatif", id);
          ui().toast("Sesi Formatif Dihapus", fs ? fs.title : id, "HAPUS");
        }, "Hapus");
      });
    });

    root.querySelectorAll("[data-edit-grd]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-grd");
        var g = st.grades.find(function (x) { return x.id === id; });
        var u = ui();
        if (!g || typeof u.openEditModal !== "function") return;
        u.openEditModal({
          title: "Edit Nilai Siswa — " + g.name + " (" + g.className + ")",
          fields: [
            { id: "formatif", label: "Formatif (0-100)", type: "number", min: 0, max: 100, value: g.formatif || 0 },
            { id: "tugas", label: "Tugas (0-100)", type: "number", min: 0, max: 100, value: g.tugas || 0 },
            { id: "praktik", label: "Praktik (0-100)", type: "number", min: 0, max: 100, value: g.praktik || 0 },
            { id: "sts", label: "STS / UTS (0-100)", type: "number", min: 0, max: 100, value: g.sts || 0 },
            { id: "sas", label: "SAS / UAS (0-100)", type: "number", min: 0, max: 100, value: g.sas || 0 },
            { id: "proyek", label: "Proyek / P5 (0-100)", type: "number", min: 0, max: 100, value: g.proyek || 0 }
          ],
          onSave: function (vals) {
            function clamp(v) { return Math.min(100, Math.max(0, Number(v) || 0)); }
            S.mutate(function (s) {
              var target = s.grades.find(function (x) { return x.id === id; });
              if (!target) return;
              target.formatif = clamp(vals.formatif);
              target.tugas = clamp(vals.tugas);
              target.praktik = clamp(vals.praktik);
              target.sts = clamp(vals.sts);
              target.sas = clamp(vals.sas);
              target.proyek = clamp(vals.proyek);
              target.curved = null;
            }, "Edit Nilai Siswa", g.name);
            u.toast("Nilai Diperbarui", g.name + " berhasil disimpan.", "TERSIMPAN");
          }
        });
      });
    });

    root.querySelectorAll("[data-del-grd]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-grd");
        var g = st.grades.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Baris Nilai", "Hapus baris nilai milik \"" + (g ? g.name : id) + "\"?", function () {
          S.mutate(function (s) { s.grades = s.grades.filter(function (x) { return x.id !== id; }); }, "Hapus Baris Nilai", id);
          ui().toast("Baris Nilai Dihapus", g ? g.name : id, "HAPUS");
        }, "Hapus");
      });
    });

    var btnSyncFmt = root.querySelector("#btnSyncFmtToGradebook");
    if (btnSyncFmt) {
      btnSyncFmt.addEventListener("click", function () {
        S.mutate(function (s) {
          S.syncStudentsToModules();
          s.grades.forEach(function (g) {
            var vals = [];
            s.formativeSessions.forEach(function (fs) { if (fs.scores[g.studentId] != null) vals.push(Number(fs.scores[g.studentId])); });
            if (vals.length) g.formatif = Math.round(vals.reduce(function (a, b) { return a + b; }, 0) / vals.length * 10) / 10;
          });
        }, "Sinkron Formatif ke Buku Nilai");
        ui().toast("Nilai Formatif Disinkronkan", "Rata-rata nilai harian berhasil disalin ke kolom Formatif Buku Nilai.", "SINKRON");
      });
    }

    root.querySelectorAll("[data-curve]").forEach(function (b) {
      b.addEventListener("click", function () {
        var mode = b.getAttribute("data-curve");
        S.mutate(function (s) {
          var raws = s.grades.map(function (g) { return S.computeRawFinal(g); });
          var minR = Math.min.apply(null, raws.length ? raws : [0]);
          var maxR = Math.max.apply(null, raws.length ? raws : [100]);
          s.grades.forEach(function (g) {
            var raw = S.computeRawFinal(g);
            if (mode === "kktp") g.curved = Math.max(raw, s.kktpThreshold);
            else if (mode === "minmax") g.curved = maxR === minR ? Math.max(raw, 75) : Math.round((75 + ((raw - minR) / (maxR - minR)) * 21) * 10) / 10;
            else if (mode === "plus5") g.curved = Math.min(98, raw + 5);
            else if (mode === "sqrt") g.curved = Math.min(100, Math.round(Math.sqrt(Math.max(0, raw)) * 10 * 10) / 10);
            else if (mode === "att") {
              var att = s.attendance.filter(function (a) { return a.studentId === g.studentId; });
              var pct = att.length ? (att.filter(function (a) { return a.status === "H" || a.status === "T"; }).length * 100) / att.length : 100;
              g.curved = Math.min(100, raw + (pct >= 90 ? 3 : 0));
            }
          });
        }, "Katrol Nilai", "Metode: " + mode);
      });
    });

    var btnResetC = root.querySelector("#btnResetCurve");
    if (btnResetC) btnResetC.addEventListener("click", function () {
      S.mutate(function (s) { s.grades.forEach(function (g) { g.curved = null; }); }, "Reset Katrol ke Nilai Asli");
    });

    var btnPrintKat = root.querySelector("#btnPrintKatrol");
    if (btnPrintKat) btnPrintKat.addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>Nama</th><th>Kelas</th><th>Nilai Asli</th><th>Nilai Terkoreksi</th><th>Status</th></tr></thead><tbody>' +
        st.grades.map(function (g) {
          var fin = S.computeWeightedFinal(g);
          return '<tr><td>' + S.esc(g.name) + '</td><td>' + S.esc(g.className) + '</td><td>' + S.computeRawFinal(g) + '</td><td><strong>' + fin + '</strong></td><td>' + (fin >= st.kktpThreshold ? "Tuntas" : "Remedial") + '</td></tr>';
        }).join("") + '</tbody></table>';
      S.openPrintReport({ title: "Berita Acara Penyesuaian / Katrol Nilai Transparan", docType: "BERITA ACARA KATROL", bodyHtml: tbl });
    });

    var btnCancelLjk = root.querySelector("#btnCancelEditLjk");
    if (btnCancelLjk) btnCancelLjk.addEventListener("click", function () { ctx.editLjkId = null; ctx.render(); });

    var ljkForm = root.querySelector("#ljkForm");
    if (ljkForm) {
      ljkForm.addEventListener("submit", function (e) {
        e.preventDefault();
        var key = root.querySelector("#ljkKey").value.trim().toUpperCase().replace(/[^A-E]/g, "");
        var ans = root.querySelector("#ljkAns").value.trim().toUpperCase().replace(/[^A-E]/g, "");
        var stuId = root.querySelector("#ljkStu").value;
        var stu = st.students.find(function (x) { return x.id === stuId; });
        if (!key || !stu) return;
        ctx.ljkKey = key;
        var correct = 0;
        for (var i = 0; i < key.length; i++) if (ans[i] === key[i]) correct++;
        var score = Math.round((correct / key.length) * 1000) / 10;
        var editId = ctx.editLjkId;
        ctx.editLjkId = null;
        S.mutate(function (s) {
          var rec = { id: editId || S.uid("ljk"), studentId: stu.id, studentName: stu.name, className: stu.className, key: key, answer: ans, correct: correct, total: key.length, score: score, date: S.todayIso() };
          if (editId) s.ljkSessions = s.ljkSessions.map(function (x) { return x.id === editId ? rec : x; });
          else s.ljkSessions.unshift(rec);
        }, editId ? "Edit LJK" : "Koreksi LJK", stu.name + ": " + score);
      });
    }

    root.querySelectorAll("[data-edit-ljk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-ljk");
        var l = st.ljkSessions.find(function (x) { return x.id === id; });
        var u = ui();
        if (l && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Koreksi LJK — " + l.studentName,
            fields: [
              { id: "key", label: "Kunci Jawaban PG", value: l.key, required: true, full: true },
              { id: "answer", label: "Jawaban Siswa", value: l.answer, required: true, full: true }
            ],
            onSave: function (vals, setErr) {
              var k = String(vals.key || "").toUpperCase().replace(/[^A-E]/g, "");
              var a = String(vals.answer || "").toUpperCase().replace(/[^A-E]/g, "");
              if (!k) { setErr("Kunci jawaban wajib diisi huruf A–E."); return false; }
              var correct = 0;
              for (var i = 0; i < k.length; i++) if (a[i] === k[i]) correct++;
              var score = Math.round((correct / k.length) * 1000) / 10;
              S.mutate(function (s) {
                var target = s.ljkSessions.find(function (x) { return x.id === id; });
                if (target) { target.key = k; target.answer = a; target.correct = correct; target.total = k.length; target.score = score; }
              }, "Edit LJK", l.studentName + ": " + score);
              u.toast("Koreksi LJK Diperbarui", l.studentName + ": skor " + score, "TERSIMPAN");
            }
          });
        } else {
          ctx.editLjkId = id;
          ctx.render();
        }
      });
    });

    root.querySelectorAll("[data-del-ljk]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-ljk");
        var l = st.ljkSessions.find(function (x) { return x.id === id; });
        ui().confirm("Hapus Hasil LJK", "Hapus koreksi LJK milik \"" + (l ? l.studentName : id) + "\"?", function () {
          S.mutate(function (s) { s.ljkSessions = s.ljkSessions.filter(function (x) { return x.id !== id; }); if (ctx.editLjkId === id) ctx.editLjkId = null; }, "Hapus LJK", id);
          ui().toast("Hasil LJK Dihapus", l ? l.studentName : id, "HAPUS");
        }, "Hapus");
      });
    });

    var btnSyncLjk = root.querySelector("#btnSyncLjkToSas");
    if (btnSyncLjk) btnSyncLjk.addEventListener("click", function () {
      S.mutate(function (s) {
        S.syncStudentsToModules();
        s.ljkSessions.forEach(function (l) {
          var g = s.grades.find(function (x) { return x.studentId === l.studentId; });
          if (g) g.sas = l.score;
        });
      }, "Sinkron LJK ke Kolom SAS");
      ui().toast("Skor LJK Disinkronkan", "Skor LJK berhasil disinkronkan ke kolom SAS di Buku Nilai.", "SINKRON");
    });

    var btnLjkBlank = root.querySelector("#btnPrintLjkBlank");
    if (btnLjkBlank) btnLjkBlank.addEventListener("click", function () {
      var rows = "";
      for (var i = 1; i <= 30; i++) rows += '<tr><td>' + i + '</td><td>(A) (B) (C) (D)</td></tr>';
      S.openPrintReport({ title: "Lembar Jawaban Komputer (LJK) Standar ASAS/SAS", docType: "TEMPLATE LJK A4", bodyHtml: '<p>Nama: _______________________ | Kelas: _________ | No. Peserta: ____________</p><table class="rpt"><thead><tr><th>No</th><th>Pilihan Jawaban (Hitamkan Bulatan)</th></tr></thead><tbody>' + rows + '</tbody></table>' });
    });

    var btnRemPdf = root.querySelector("#btnPrintRemedial");
    if (btnRemPdf) btnRemPdf.addEventListener("click", function () {
      var rem = st.grades.filter(function (g) { return S.computeWeightedFinal(g) < st.kktpThreshold; });
      var peng = st.grades.filter(function (g) { return S.computeWeightedFinal(g) >= st.kktpThreshold; });
      var body = '<h4>1. Daftar Program Remedial (Nilai &lt; ' + st.kktpThreshold + ')</h4><table class="rpt"><thead><tr><th>Nama</th><th>Nilai Awal</th><th>Target KKTP</th><th>Tindak Lanjut</th></tr></thead><tbody>' +
        (rem.length ? rem.map(function (g) { return '<tr><td>' + S.esc(g.name) + '</td><td>' + S.computeWeightedFinal(g) + '</td><td>' + st.kktpThreshold + '</td><td>Bimbingan ulang &amp; tes perbaikan</td></tr>'; }).join("") : '<tr><td colspan="4">Semua siswa tuntas!</td></tr>') +
        '</tbody></table><h4>2. Daftar Program Pengayaan (≥ ' + st.kktpThreshold + ')</h4><p>' + (peng.map(function (g) { return S.esc(g.name) + " (" + S.computeWeightedFinal(g) + ")"; }).join(", ") || "-") + '</p>';
      S.openPrintReport({ title: "Analisis Hasil Ujian, Program Remedial & Pengayaan", docType: "KEMENDIKDASMEN", bodyHtml: body });
    });
  };

  // =========================================================================
  // 5. BANK SOAL HOTS, GENERATOR .CBT.JSON & INTEGRASI UJIAN.HTML
  // =========================================================================
  CoreModules.questionbank = function (root, ctx) {
    var S = getStore();
    var st = S.getState();
    var editQ = ctx.editQId ? st.questions.find(function (x) { return x.id === ctx.editQId; }) : null;
    if (ctx.editQId && !editQ) ctx.editQId = null;

    var html = '<div class="grid-2" style="margin-bottom:14px;">' +
      '<form id="qForm" class="panel-card ' + (editQ ? "edit-form-active" : "") + '">' +
      (editQ ? '<div class="edit-banner"><span>Sedang Mengedit Soal</span><button type="button" class="btn-outline btn-sm" id="btnCancelEditQ">Batal Edit</button></div>' : "") +
      '<h4>' + (editQ ? "Sunting Butir Soal HOTS / AKM" : "Tambah Butir Soal HOTS / AKM") + '</h4>' +
      '<div class="grid-3">' +
      '<div class="field-group"><label class="field-label">Tipe Soal</label><select id="qType" class="select">' +
      [["PG", "Pilihan Ganda"], ["BENAR_SALAH", "Benar-Salah"], ["ISIAN", "Isian Singkat"], ["URAIAN", "Uraian"]].map(function (t) {
        return '<option value="' + t[0] + '" ' + (editQ && editQ.type === t[0] ? "selected" : "") + '>' + t[1] + '</option>';
      }).join("") +
      '</select></div>' +
      '<div class="field-group"><label class="field-label">Mapel</label><input id="qSubj" class="input" value="' + S.esc(editQ ? editQ.subject : (st.school.defaultSubject || "IPA")) + '" /></div>' +
      '<div class="field-group"><label class="field-label">Level</label><input id="qLvl" class="input" value="' + S.esc(editQ ? editQ.level : "C4 (HOTS)") + '" /></div>' +
      '</div>' +
      '<div class="field-group"><label class="field-label">Pertanyaan / Stimulus Soal</label><textarea id="qPrompt" class="textarea" rows="2" required>' + S.esc(editQ ? editQ.prompt : "") + '</textarea></div>' +
      '<div class="field-group"><label class="field-label">Opsi PG (pisahkan dengan | mis: Opsi A | Opsi B | Opsi C | Opsi D)</label><input id="qOpts" class="input" value="' + S.esc(editQ && editQ.options ? editQ.options.join(" | ") : "") + '" placeholder="Jawaban A | Jawaban B | Jawaban C | Jawaban D" /></div>' +
      '<div class="field-group"><label class="field-label">Kunci Jawaban (A/B/C/D atau Benar/Salah)</label><input id="qAns" class="input" value="' + S.esc(editQ ? editQ.answer : "A") + '" required /></div>' +
      '<button type="submit" class="btn-primary btn-sm">' + ico(editQ ? "checkCircle" : "plus", 14) + (editQ ? " Simpan Perubahan Soal" : " Simpan ke Bank Soal") + '</button>' +
      '</form>' +
      '<div class="panel-card">' +
      '<h4>Rilis Paket Ujian Online CBT (Terhubung ke ujian.html)</h4>' +
      '<div class="grid-2">' +
      '<div class="field-group"><label class="field-label">Judul Ujian</label><input id="cbtTitle" class="input" value="Sumatif Tengah Semester" /></div>' +
      '<div class="field-group"><label class="field-label">Token 6 Digit</label><input id="cbtToken" class="input" value="SIM26A" maxlength="8" /></div>' +
      '<div class="field-group"><label class="field-label">Durasi (Menit)</label><input id="cbtDur" type="number" class="input" value="60" /></div>' +
      '<div class="field-group"><label class="field-label">Maks Pindah Tab</label><input id="cbtMaxV" type="number" class="input" value="3" /></div>' +
      '</div>' +
      '<div style="display:flex;flex-wrap:wrap;gap:8px;margin-top:6px;">' +
      '<button type="button" class="btn-primary btn-sm" id="btnLaunchCbt">' + ico("play", 14) + ' Buka &amp; Uji Langsung di Portal CBT</button>' +
      '<button type="button" class="btn-outline btn-sm" id="btnDlCbtJson">' + ico("download", 14) + ' Unduh .cbt.json</button>' +
      '<label class="btn-outline btn-sm" style="cursor:pointer;">Impor Hasil CBT (.json)<input type="file" id="cbtResImport" accept=".json" style="display:none;" /></label>' +
      '<button type="button" class="btn-outline btn-sm" id="btnPrintKisi">' + ico("printer", 14) + ' Cetak Kisi-Kisi PDF</button>' +
      '<button type="button" class="btn-outline btn-sm" id="btnCsvQuizizz">CSV Quizizz</button>' +
      '</div></div></div>' +
      '<div class="table-wrap"><table class="data-table"><thead><tr><th>No</th><th>Tipe / Level</th><th>Pertanyaan</th><th>Kunci</th><th>Aksi</th></tr></thead><tbody>' +
      (st.questions.length ? st.questions.map(function (q, i) {
        return '<tr><td>' + (i + 1) + '</td><td><span class="badge">' + S.esc(q.type) + '</span><br><small>' + S.esc(q.level || "") + '</small></td><td>' + S.esc(q.prompt) + '</td><td><strong>' + S.esc(q.answer) + '</strong></td>' +
          '<td><div class="action-row"><button type="button" class="btn-outline btn-sm" data-edit-q="' + S.esc(q.id) + '">' + ico("edit", 13) + ' Edit</button>' +
          '<button type="button" class="btn-danger btn-sm" data-del-q="' + S.esc(q.id) + '">' + ico("trash", 13) + ' Hapus</button></div></td></tr>';
      }).join("") : '<tr><td colspan="5" style="text-align:center;padding:16px;color:var(--text-muted);">Belum ada butir soal.</td></tr>') +
      '</tbody></table></div>';

    root.innerHTML = html;

    var btnCancelQ = root.querySelector("#btnCancelEditQ");
    if (btnCancelQ) btnCancelQ.addEventListener("click", function () { ctx.editQId = null; ctx.render(); });

    root.querySelector("#qForm").addEventListener("submit", function (e) {
      e.preventDefault();
      var optsRaw = root.querySelector("#qOpts").value.trim();
      var t = root.querySelector("#qType").value;
      var opts = t === "BENAR_SALAH" ? ["Benar", "Salah"] : (optsRaw ? optsRaw.split("|").map(function (s) { return s.trim(); }).filter(Boolean) : ["Opsi A", "Opsi B", "Opsi C", "Opsi D"]);
      var qId = ctx.editQId;
      ctx.editQId = null;
      S.mutate(function (s) {
        var rec = {
          id: qId || S.uid("q"), type: t, subject: root.querySelector("#qSubj").value.trim(),
          level: root.querySelector("#qLvl").value.trim(), prompt: root.querySelector("#qPrompt").value.trim(),
          options: opts, answer: root.querySelector("#qAns").value.trim()
        };
        if (qId) s.questions = s.questions.map(function (x) { return x.id === qId ? rec : x; });
        else s.questions.push(rec);
      }, qId ? "Edit Soal HOTS" : "Tambah Soal HOTS");
    });

    function buildCbtPkg() {
      return {
        sessionId: "cbt_" + Date.now(),
        schoolName: st.school.schoolName || "SIM Sekolah",
        title: root.querySelector("#cbtTitle").value.trim() || "Ujian Online",
        subject: st.school.defaultSubject || "Umum",
        className: "VII-A",
        token: (root.querySelector("#cbtToken").value.trim() || "SIM26A").toUpperCase(),
        durationMinutes: Math.max(5, Number(root.querySelector("#cbtDur").value) || 60),
        maxViolations: Math.max(1, Number(root.querySelector("#cbtMaxV").value) || 3),
        shuffleQuestions: true,
        shuffleOptions: true,
        teacherWhatsApp: "628315882350",
        questions: st.questions.map(function (q) {
          return { id: q.id, type: q.type, prompt: q.prompt, options: q.options || [], answerKey: q.answer };
        })
      };
    }

    root.querySelector("#btnLaunchCbt").addEventListener("click", function () {
      if (!st.questions.length) { ui().toast("Bank Soal Kosong", "Tambahkan minimal 1 butir soal terlebih dahulu.", "INFO"); return; }
      var pkg = buildCbtPkg();
      try { localStorage.setItem(S.CBT_LAUNCH_KEY, JSON.stringify(pkg)); } catch (e) {}
      window.open("ujian.html?bridge=1", "_blank");
    });

    root.querySelector("#btnDlCbtJson").addEventListener("click", function () {
      if (!st.questions.length) { ui().toast("Bank Soal Kosong", "Tambahkan minimal 1 butir soal terlebih dahulu.", "INFO"); return; }
      var pkg = buildCbtPkg();
      S.downloadBlob("PAKET_CBT_" + pkg.token + ".cbt.json", JSON.stringify(pkg, null, 2), "application/json");
    });

    root.querySelector("#cbtResImport").addEventListener("change", function (e) {
      var file = e.target.files && e.target.files[0];
      if (!file) return;
      var r = new FileReader();
      r.onload = function () {
        try {
          var res = JSON.parse(String(r.result || "{}"));
          var totalObj = 0, correctObj = 0;
          st.questions.forEach(function (q) {
            if (q.type === "PG" || q.type === "BENAR_SALAH") {
              totalObj++;
              if (res.answers && String(res.answers[q.id] || "").toUpperCase() === String(q.answer).toUpperCase()) correctObj++;
            }
          });
          var score = totalObj ? Math.round((correctObj / totalObj) * 1000) / 10 : 0;
          S.mutate(function (s) {
            var stu = s.students.find(function (x) { return x.name.toLowerCase() === String(res.studentName || "").toLowerCase(); });
            if (stu) {
              S.syncStudentsToModules();
              var g = s.grades.find(function (x) { return x.studentId === stu.id; });
              if (g) g.sts = score;
            }
          }, "Impor Hasil CBT", (res.studentName || "Peserta") + " -> Skor " + score);
          ui().toast("Hasil CBT Dikoreksi", (res.studentName || "Peserta") + ": " + score + " (" + correctObj + "/" + totalObj + ") disinkronkan ke Buku Nilai.", "CBT");
        } catch (err) { ui().toast("File Tidak Valid", "File hasil CBT JSON tidak dapat dibaca.", "ERROR"); }
      };
      r.readAsText(file);
    });

    root.querySelector("#btnPrintKisi").addEventListener("click", function () {
      var tbl = '<table class="rpt"><thead><tr><th>No</th><th>Tipe</th><th>Level</th><th>Butir Soal</th><th>Kunci</th></tr></thead><tbody>' +
        st.questions.map(function (q, i) { return '<tr><td>' + (i + 1) + '</td><td>' + S.esc(q.type) + '</td><td>' + S.esc(q.level) + '</td><td>' + S.esc(q.prompt) + '</td><td>' + S.esc(q.answer) + '</td></tr>'; }).join("") +
        '</tbody></table>';
      S.openPrintReport({ title: "Kisi-Kisi & Kartu Soal HOTS", docType: "BANK SOAL", bodyHtml: tbl });
    });

    root.querySelector("#btnCsvQuizizz").addEventListener("click", function () {
      S.exportCsv("bank_soal_quizizz.csv", ["Question Text", "Question Type", "Option 1", "Option 2", "Option 3", "Option 4", "Correct Answer"], st.questions.map(function (q) {
        var o = q.options || [];
        return [q.prompt, q.type === "PG" ? "Multiple Choice" : q.type, o[0] || "", o[1] || "", o[2] || "", o[3] || "", q.answer];
      }));
    });

    root.querySelectorAll("[data-edit-q]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-edit-q");
        var q = st.questions.find(function (x) { return x.id === id; });
        var u = ui();
        if (q && typeof u.openEditModal === "function") {
          u.openEditModal({
            title: "Edit Butir Soal HOTS",
            fields: [
              { id: "type", label: "Tipe Soal", type: "select", value: q.type, options: [["PG", "Pilihan Ganda"], ["BENAR_SALAH", "Benar-Salah"], ["ISIAN", "Isian Singkat"], ["URAIAN", "Uraian"]] },
              { id: "subject", label: "Mata Pelajaran", value: q.subject || (st.school.defaultSubject || "IPA") },
              { id: "level", label: "Level Kognitif", value: q.level || "C4 (HOTS)" },
              { id: "answer", label: "Kunci Jawaban", value: q.answer, required: true },
              { id: "prompt", label: "Pertanyaan / Stimulus Soal", type: "textarea", value: q.prompt, required: true, full: true },
              { id: "options", label: "Opsi PG (pisahkan dengan |)", value: (q.options || []).join(" | "), full: true }
            ],
            onSave: function (vals, setErr) {
              if (!vals.prompt || !vals.answer) { setErr("Pertanyaan dan kunci jawaban wajib diisi."); return false; }
              var opts = vals.type === "BENAR_SALAH" ? ["Benar", "Salah"] : (vals.options ? vals.options.split("|").map(function (s) { return s.trim(); }).filter(Boolean) : ["Opsi A", "Opsi B", "Opsi C", "Opsi D"]);
              S.mutate(function (s) {
                var target = s.questions.find(function (x) { return x.id === id; });
                if (!target) return;
                target.type = vals.type; target.subject = vals.subject; target.level = vals.level;
                target.prompt = vals.prompt; target.options = opts; target.answer = vals.answer;
              }, "Edit Soal HOTS");
              u.toast("Butir Soal Diperbarui", vals.prompt.slice(0, 60), "TERSIMPAN");
            }
          });
        } else {
          ctx.editQId = id;
          ctx.render();
        }
      });
    });

    root.querySelectorAll("[data-del-q]").forEach(function (b) {
      b.addEventListener("click", function () {
        var id = b.getAttribute("data-del-q");
        ui().confirm("Hapus Butir Soal", "Hapus butir soal ini dari Bank Soal?", function () {
          S.mutate(function (s) { s.questions = s.questions.filter(function (x) { return x.id !== id; }); if (ctx.editQId === id) ctx.editQId = null; }, "Hapus Soal", id);
          ui().toast("Butir Soal Dihapus", "Soal dihapus dari Bank Soal.", "HAPUS");
        }, "Hapus");
      });
    });
  };

  global.SimCoreModules = CoreModules;
})(window);
