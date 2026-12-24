package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.CbtAnalyticsEngine
import com.example.data.model.CbtSession
import com.example.data.model.TeacherProfile
import java.io.File

/**
 * Generates and shares a standalone zero-dependency HTML Student CBT Exam Portal
 * without embedding plaintext answer keys. Features: fullscreen lock, timer,
 * shuffled questions/options, localStorage auto-save, tab-switch anti-cheat
 * detector with violation counter & auto-submit, copy/paste block, and
 * WhatsApp/JSON result submission back to the teacher's Android app.
 */
object CbtExamExporter {

    fun exportAndShareStudentHtml(
        context: Context,
        session: CbtSession,
        profile: TeacherProfile
    ): Result<File> = runCatching {
        val pkgJson = CbtAnalyticsEngine.encodeSessionPackageJson(session, profile.schoolName)
            .replace("</", "<\\/")
        val html = buildStudentPortalHtml(pkgJson, session.title, profile.schoolName)
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val safeToken = session.token.replace(Regex("[^A-Z0-9]"), "").ifBlank { "CBT" }
        val file = File(dir, "Ujian_CBT_${safeToken}_${System.currentTimeMillis()}.html")
        file.writeText(html, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Portal Ujian Online: ${session.title} (Token: ${session.token})")
            putExtra(
                Intent.EXTRA_TEXT,
                "Buka file HTML ini di Chrome/Browser HP atau laptop untuk mengerjakan *${session.title}*.\nToken Ruang: *${session.token}*\nDurasi: ${session.durationMinutes} menit."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Portal Ujian Online (.html)"))
        file
    }

    fun exportAndSharePackageJson(
        context: Context,
        session: CbtSession,
        profile: TeacherProfile
    ): Result<File> = runCatching {
        val pkgJson = CbtAnalyticsEngine.encodeSessionPackageJson(session, profile.schoolName)
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val safeToken = session.token.replace(Regex("[^A-Z0-9]"), "").ifBlank { "CBT" }
        val file = File(dir, "Paket_Ujian_${safeToken}.cbt.json")
        file.writeText(pkgJson, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Paket CBT ${session.title} (${session.token})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Paket Soal CBT (.cbt.json)"))
        file
    }

    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun buildStudentPortalHtml(pkgJson: String, title: String, school: String): String = """<!DOCTYPE html>
<html lang="id">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>${escapeHtml(title)} — Ujian Online CBT</title>
<style>
  :root{--bg:#f4f7f6;--card:#fff;--pri:#0d6e66;--pri2:#09524c;--txt:#16201f;--mut:#5b6b69;--warn:#b45309;--err:#b91c1c;--bdr:#d8e3e1}
  *{box-sizing:border-box;user-select:none}
  input,textarea{user-select:text}
  body{margin:0;font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;background:var(--bg);color:var(--txt);padding:16px}
  .wrap{max-width:780px;margin:0 auto}
  .card{background:var(--card);border:1px solid var(--bdr);border-radius:16px;padding:18px;margin-bottom:14px;box-shadow:0 4px 16px rgba(13,110,102,.06)}
  h1,h2,h3{margin:0 0 8px}
  .mut{color:var(--mut);font-size:.9rem}
  .row{display:flex;gap:10px;flex-wrap:wrap;align-items:center}
  .btn{background:var(--pri);color:#fff;border:none;border-radius:12px;padding:12px 18px;font-weight:700;cursor:pointer;font-size:.95rem}
  .btn:hover{background:var(--pri2)}
  .btn-out{background:#fff;color:var(--pri);border:1.5px solid var(--pri)}
  .btn-err{background:var(--err)}
  input[type=text],textarea{width:100%;padding:12px;border:1.5px solid var(--bdr);border-radius:10px;font-size:1rem;margin-top:6px}
  .pill{display:inline-block;padding:6px 12px;border-radius:999px;font-weight:700;font-size:.82rem;background:#e6f4f2;color:var(--pri)}
  .pill-warn{background:#fef3c7;color:var(--warn)}
  .pill-err{background:#fee2e2;color:var(--err)}
  .opt{display:flex;align-items:center;gap:10px;padding:12px;border:1.5px solid var(--bdr);border-radius:12px;margin:8px 0;cursor:pointer}
  .opt.sel{border-color:var(--pri);background:#e6f4f2}
  .grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(42px,1fr));gap:8px;margin-top:10px}
  .num{padding:10px 0;text-align:center;border-radius:10px;border:1px solid var(--bdr);background:#fff;cursor:pointer;font-weight:700}
  .num.ans{background:var(--pri);color:#fff;border-color:var(--pri)}
  .num.flag{background:#fef3c7;border-color:#d97706;color:#92400e}
  .num.cur{outline:2px solid #0f172a}
  .hide{display:none}
  .foot{text-align:center;color:var(--mut);font-size:.8rem;margin-top:18px}
</style>
</head>
<body oncontextmenu="return false">
<div class="wrap">
  <div id="gate" class="card">
    <span class="pill">${escapeHtml(school)}</span>
    <h1 id="gTitle" style="margin-top:8px"></h1>
    <p id="gMeta" class="mut"></p>
    <label>Nama Lengkap<input id="sName" type="text" placeholder="Ketik nama lengkap sesuai absen"></label><br><br>
    <label>NISN / No. Peserta<input id="sNisn" type="text" placeholder="Contoh: 0091234567"></label><br><br>
    <label>Kelas<input id="sClass" type="text" placeholder="Contoh: Kelas 7A"></label><br><br>
    <label>Token Ruang Ujian<input id="sToken" type="text" placeholder="Masukkan 6 karakter token"></label>
    <p id="gErr" class="mut" style="color:var(--err);font-weight:700"></p>
    <button class="btn" onclick="startExam()">Mulai Ujian (Layar Penuh)</button>
  </div>

  <div id="exam" class="hide">
    <div class="card row" style="justify-content:space-between">
      <div><strong id="eTitle"></strong><div class="mut" id="eStudent"></div></div>
      <div class="row">
        <span id="vBadge" class="pill">Pelanggaran: 0</span>
        <span id="timer" class="pill pill-warn">00:00</span>
      </div>
    </div>
    <div class="card">
      <div class="row" style="justify-content:space-between">
        <span id="qMeta" class="pill"></span>
        <button class="btn btn-out" onclick="toggleFlag()" id="flagBtn">Tandai Ragu-ragu</button>
      </div>
      <h3 id="qPrompt" style="margin-top:12px;line-height:1.45"></h3>
      <div id="qInput"></div>
      <div class="row" style="justify-content:space-between;margin-top:14px">
        <button class="btn btn-out" onclick="move(-1)">Sebelumnya</button>
        <button class="btn" onclick="move(1)" id="nextBtn">Berikutnya</button>
      </div>
    </div>
    <div class="card">
      <div class="row" style="justify-content:space-between"><strong>Navigasi Soal</strong><button class="btn btn-err" onclick="confirmFinish()">Kumpulkan Ujian</button></div>
      <div id="navGrid" class="grid"></div>
    </div>
  </div>

  <div id="done" class="card hide">
    <span class="pill">Ujian Selesai &amp; Tersimpan</span>
    <h2 style="margin-top:8px">Terima kasih telah mengerjakan dengan jujur!</h2>
    <p id="dSummary" class="mut"></p>
    <div class="row" style="margin-top:10px">
      <button class="btn" onclick="sendWhatsApp()">Kirim Hasil ke WhatsApp Guru</button>
      <button class="btn btn-out" onclick="downloadJson()">Unduh File Hasil (.json)</button>
      <button class="btn btn-out" onclick="copyCode()">Salin Kode Hasil</button>
    </div>
    <textarea id="resBox" rows="4" readonly style="margin-top:12px;font-family:monospace;font-size:.82rem"></textarea>
  </div>
  <div class="foot">SIM Sekolah CBT Portal • Mode Anti-Curang &amp; Auto-Save Lokal</div>
</div>
<script id="pkg" type="application/json">$pkgJson</script>
<script>
const PKG = JSON.parse(document.getElementById('pkg').textContent);
const STORE_KEY = 'cbt_state_' + PKG.sessionId;
let state = { started:false, finished:false, studentName:'', nisn:'', className:'', idx:0, answers:{}, flags:{}, violations:0, vLog:[], startMs:0, endMs:0, order:[], optOrder:{} };
let timerId = null, lastPayload = '';

document.getElementById('gTitle').textContent = PKG.title;
document.getElementById('gMeta').textContent = PKG.subject + ' • ' + PKG.className + ' • ' + PKG.questions.length + ' Soal • ' + PKG.durationMinutes + ' Menit • Batas pindah tab: ' + PKG.maxViolations + 'x';
document.getElementById('sClass').value = PKG.className;

function shuffle(a){ const r=a.slice(); for(let i=r.length-1;i>0;i--){const j=Math.floor(Math.random()*(i+1));[r[i],r[j]]=[r[j],r[i]];} return r; }
function save(){ try{ localStorage.setItem(STORE_KEY, JSON.stringify(state)); }catch(e){} }

function startExam(){
  const name = document.getElementById('sName').value.trim();
  const nisn = document.getElementById('sNisn').value.trim();
  const cls = document.getElementById('sClass').value.trim();
  const tok = document.getElementById('sToken').value.trim().toUpperCase();
  if(!name){ return showErr('Nama lengkap wajib diisi.'); }
  if(tok !== PKG.token.toUpperCase()){ return showErr('Token ruang ujian tidak sesuai.'); }
  state.studentName=name; state.nisn=nisn; state.className=cls; state.started=true;
  state.startMs=Date.now(); state.endMs=state.startMs + PKG.durationMinutes*60000;
  const idxs = PKG.questions.map((_,i)=>i);
  state.order = PKG.shuffleQuestions ? shuffle(idxs) : idxs;
  PKG.questions.forEach(q=>{
    if(q.type==='PG' || q.type==='PG_KOMPLEKS'){
      const oi = q.options.map((_,i)=>i);
      state.optOrder[q.id] = PKG.shuffleOptions ? shuffle(oi) : oi;
    }
  });
  save(); enterExam();
  try{ document.documentElement.requestFullscreen && document.documentElement.requestFullscreen(); }catch(e){}
}
function showErr(m){ document.getElementById('gErr').textContent=m; }

function enterExam(){
  document.getElementById('gate').classList.add('hide');
  document.getElementById('exam').classList.remove('hide');
  document.getElementById('eTitle').textContent=PKG.title;
  document.getElementById('eStudent').textContent=state.studentName+' • '+state.className;
  renderQuestion(); renderGrid(); updateBadge();
  timerId=setInterval(tick,1000); tick();
}
function tick(){
  const rem = Math.max(0, Math.floor((state.endMs - Date.now())/1000));
  const m=String(Math.floor(rem/60)).padStart(2,'0'), s=String(rem%60).padStart(2,'0');
  document.getElementById('timer').textContent=m+':'+s;
  if(rem<=0) finishExam('Waktu ujian habis');
}
function renderQuestion(){
  const q = PKG.questions[state.order[state.idx]];
  document.getElementById('qMeta').textContent='Soal '+(state.idx+1)+' / '+state.order.length+' • '+q.type.replace('_',' ');
  document.getElementById('qPrompt').textContent=q.prompt;
  document.getElementById('flagBtn').textContent=state.flags[q.id]?'Batalkan Ragu':'Tandai Ragu-ragu';
  document.getElementById('nextBtn').textContent=(state.idx===state.order.length-1)?'Selesai':'Berikutnya';
  const box=document.getElementById('qInput'); box.innerHTML='';
  const curAns=state.answers[q.id]||'';
  if(q.type==='PG' || q.type==='PG_KOMPLEKS'){
    const letters=['A','B','C','D','E','F'];
    const order=state.optOrder[q.id]||q.options.map((_,i)=>i);
    const chosen=new Set(curAns.split(',').filter(Boolean));
    order.forEach(origIdx=>{
      const letter=letters[origIdx]||String(origIdx+1);
      const div=document.createElement('div');
      div.className='opt'+(chosen.has(letter)?' sel':'');
      div.textContent=letter+'. '+q.options[origIdx];
      div.onclick=()=>{
        if(q.type==='PG'){ state.answers[q.id]=letter; }
        else { if(chosen.has(letter)) chosen.delete(letter); else chosen.add(letter); state.answers[q.id]=Array.from(chosen).sort().join(','); }
        save(); renderQuestion(); renderGrid();
      };
      box.appendChild(div);
    });
  } else if(q.type==='BENAR_SALAH'){
    ['Benar','Salah'].forEach(lbl=>{
      const div=document.createElement('div');
      div.className='opt'+(curAns===lbl?' sel':'');
      div.textContent=lbl;
      div.onclick=()=>{ state.answers[q.id]=lbl; save(); renderQuestion(); renderGrid(); };
      box.appendChild(div);
    });
  } else {
    const el=document.createElement(q.type==='URAIAN'?'textarea':'input');
    if(q.type==='URAIAN') el.rows=5; else el.type='text';
    el.value=curAns; el.placeholder=q.type==='URAIAN'?'Tuliskan jawaban uraian Anda...':'Ketik jawaban singkat...';
    el.oninput=()=>{ state.answers[q.id]=el.value; save(); renderGrid(); };
    box.appendChild(el);
  }
}
function renderGrid(){
  const g=document.getElementById('navGrid'); g.innerHTML='';
  state.order.forEach((qi,pos)=>{
    const q=PKG.questions[qi];
    const b=document.createElement('button');
    b.className='num'+(state.answers[q.id]?' ans':'')+(state.flags[q.id]?' flag':'')+(pos===state.idx?' cur':'');
    b.textContent=String(pos+1);
    b.onclick=()=>{ state.idx=pos; renderQuestion(); renderGrid(); };
    g.appendChild(b);
  });
}
function move(d){ if(state.idx+d>=0 && state.idx+d<state.order.length){ state.idx+=d; renderQuestion(); renderGrid(); } else if(d>0) confirmFinish(); }
function toggleFlag(){ const q=PKG.questions[state.order[state.idx]]; state.flags[q.id]=!state.flags[q.id]; save(); renderQuestion(); renderGrid(); }
function confirmFinish(){ if(confirm('Yakin mengumpulkan jawaban sekarang?')) finishExam('Dikumpulkan peserta'); }
function updateBadge(){
  const b=document.getElementById('vBadge');
  b.textContent='Pelanggaran: '+state.violations+'/'+PKG.maxViolations;
  b.className='pill'+(state.violations>=PKG.maxViolations?' pill-err':state.violations>0?' pill-warn':'');
}
document.addEventListener('visibilitychange',()=>{
  if(document.hidden && state.started && !state.finished){
    state.violations++;
    state.vLog.push('Pindah tab '+new Date().toLocaleTimeString('id-ID'));
    save(); updateBadge();
    if(state.violations>=PKG.maxViolations){ finishExam('Otomatis dikumpulkan (melebihi batas pindah tab)'); }
    else { alert('PERINGATAN ('+state.violations+'/'+PKG.maxViolations+'): Jangan meninggalkan layar ujian!'); }
  }
});
document.addEventListener('copy',e=>e.preventDefault());
document.addEventListener('paste',e=>e.preventDefault());
function finishExam(reason){
  if(state.finished) return;
  state.finished=true; clearInterval(timerId); save();
  const payload={ sessionId:PKG.sessionId, studentName:state.studentName, nisn:state.nisn, className:state.className, answers:state.answers, violations:state.violations, violationLog:state.vLog.join('; '), durationSeconds:Math.floor((Date.now()-state.startMs)/1000), submittedAt:new Date().toISOString(), reason:reason };
  lastPayload=JSON.stringify(payload);
  document.getElementById('exam').classList.add('hide');
  document.getElementById('done').classList.remove('hide');
  document.getElementById('dSummary').textContent=state.studentName+' ('+state.className+') • Status: '+reason+' • Pindah tab: '+state.violations+'x';
  document.getElementById('resBox').value=lastPayload;
}
function sendWhatsApp(){
  const wa=(PKG.teacherWhatsApp||'628315882350').replace(/\D/g,'');
  const txt='HASIL CBT '+PKG.title+' ('+PKG.token+')%0ANama: '+encodeURIComponent(state.studentName)+'%0AKelas: '+encodeURIComponent(state.className)+'%0AKode Hasil:%0A'+encodeURIComponent(lastPayload);
  window.open('https://wa.me/'+wa+'?text='+txt,'_blank');
}
function downloadJson(){
  const blob=new Blob([lastPayload],{type:'application/json'});
  const a=document.createElement('a'); a.href=URL.createObjectURL(blob);
  a.download='HASIL_CBT_'+PKG.token+'_'+(state.nisn||state.studentName.replace(/\W+/g,'_'))+'.json'; a.click();
}
function copyCode(){ navigator.clipboard.writeText(lastPayload).then(()=>alert('Kode hasil disalin!')); }
try{
  const saved=localStorage.getItem(STORE_KEY);
  if(saved){
    const s=JSON.parse(saved);
    if(s.started && !s.finished){ state=s; enterExam(); }
  }
}catch(e){}
</script>
</body>
</html>"""
}
