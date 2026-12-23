package id.andri.musemulti;

/**
 * JS baca-saja pemantau akun (v3.0), dijalankan di WebView akun yang
 * sedang login di muse.ai. Hanya MEMBACA halaman akun itu sendiri:
 *
 * 1. Nama companion/akun dari data halaman (kunci companionName/
 *    agentName di __NEXT_DATA__), elemen identitas, atau judul halaman
 *    beranda muse.ai.
 * 2. Jumlah approval tertunda dari tombol Approve/Setujui yang tampak
 *    (cadangan: badge/label approval berisi angka).
 * 3. Balasan asisten baru saat akun di latar belakang: perubahan jumlah
 *    node pesan asisten dari baseline yang diambil saat halaman tenang
 *    / saat akun ditinggalkan, dengan debounce supaya loading dan
 *    streaming tidak jadi false-positive.
 * 4. Status sesi dari GET same-origin /api/session (401 = kedaluwarsa).
 *
 * Hasil dikirim ke Android lewat jembatan MuseWatchBridge sebagai
 * nama/angka/status pendek yang divalidasi ulang di Java. Tidak ada
 * injeksi prompt, tidak ada intercept fetch, tidak ada klik otomatis,
 * tidak ada data dikirim ke server mana pun selain muse.ai itu
 * sendiri. Hanya jalan di hostname muse.ai.
 *
 * Ide fiturnya terinspirasi container multi-akun muse.ai lain;
 * implementasi ini ditulis sendiri. Jalur DOM internal ini tidak
 * resmi dan bisa berubah sewaktu-waktu — deteksi bisa berhenti atau
 * meleset sampai diperbarui. Badge hanya hidup selama proses WebView
 * akun masih berjalan.
 */
public class WatchJs {

    /** Pasang pemantau (idempoten per halaman). */
    public static String installCall() {
        return SCRIPT + "\nwindow.__mmaWatchInstall&&window.__mmaWatchInstall();";
    }

    /** Tandai akun masuk/keluar latar belakang + ambil baseline pesan. */
    public static String backgroundCall(boolean background) {
        return "window.__mmaWatchBackground&&window.__mmaWatchBackground("
                + (background ? "true" : "false") + ");";
    }

    private static final String SCRIPT =
            "(function(){\n"
            + "if(window.__mmaWatchInstall)return;\n"
            + "function onMuse(){var h=location.hostname||'';"
            + "return h==='muse.ai'||h.slice(-9)==='.muse.ai';}\n"
            + "function bridge(){return window.MuseWatchBridge||null;}\n"
            + "var background=false,lastName='',lastApprovals=-1;\n"
            + "var baseCount=-1,baseLastLen=0,settleTimer=null,scanTimer=null;\n"

            // ---------- Nama companion/akun ----------
            + "function cleanName(s){\n"
            + " if(typeof s!=='string')return '';\n"
            + " s=s.replace(/\\s+/g,' ').trim();\n"
            + " if(s.length<2||s.length>40)return '';\n"
            + " if(/https?:|@/.test(s))return '';\n"
            + " var low=s.toLowerCase();\n"
            + " var generic=['muse','muse ai','new chat','chat','chats',"
            + "'settings','home','login','sign in','welcome','untitled',"
            + "'loading','meta ai','assistant'];\n"
            + " if(generic.indexOf(low)>=0)return '';\n"
            + " if(!/[A-Za-z\\u00C0-\\u024F]/.test(s))return '';\n"
            + " return s;}\n"
            + "function nameFromPageData(){\n"
            + " try{\n"
            + "  var el=document.getElementById('__NEXT_DATA__');\n"
            + "  if(!el)return '';\n"
            + "  var data=JSON.parse(el.textContent||'{}');\n"
            + "  var keys=['companionName','agentName','museName'];\n"
            + "  var found='';\n"
            + "  (function walk(node,depth){\n"
            + "   if(found||!node||typeof node!=='object'||depth>6)return;\n"
            + "   for(var i=0;i<keys.length;i++){\n"
            + "    var v=node[keys[i]];\n"
            + "    if(typeof v==='string'&&cleanName(v)){found=cleanName(v);return;}}\n"
            + "   for(var k in node){walk(node[k],depth+1);if(found)return;}\n"
            + "  })(data,0);\n"
            + "  return found;\n"
            + " }catch(e){return '';}}\n"
            + "function nameFromDom(){\n"
            + " var sels=['[data-testid*=\"companion\" i]',"
            + "'[data-testid*=\"agent-name\" i]',"
            + "'[data-testid*=\"identity\" i]',"
            + "'[aria-label*=\"companion\" i]'];\n"
            + " for(var i=0;i<sels.length;i++){\n"
            + "  var nodes=document.querySelectorAll(sels[i]);\n"
            + "  for(var j=0;j<nodes.length&&j<5;j++){\n"
            + "   var t=cleanName(nodes[j].textContent||'');\n"
            + "   if(t)return t;}}\n"
            + " return '';}\n"
            + "function nameFromTitle(){\n"
            + " if(location.pathname!=='/')return '';\n"
            + " var t=(document.title||'').trim();\n"
            + " t=t.replace(/\\s*[-|·]\\s*Muse( AI)?\\s*$/i,'');\n"
            + " return cleanName(t);}\n"
            + "function detectName(){\n"
            + " var name=nameFromPageData()||nameFromDom()||nameFromTitle();\n"
            + " if(name&&name!==lastName){lastName=name;\n"
            + "  var b=bridge();if(b&&b.onDetectedName)b.onDetectedName(name);}}\n"

            // ---------- Approval tertunda ----------
            + "function visible(el){\n"
            + " try{var r=el.getBoundingClientRect();\n"
            + "  if(r.width<=0||r.height<=0)return false;\n"
            + "  var st=getComputedStyle(el);\n"
            + "  return st.visibility!=='hidden'&&st.display!=='none';\n"
            + " }catch(e){return false;}}\n"
            + "function countApprovals(){\n"
            + " var btns=document.querySelectorAll('button,[role=\"button\"]');\n"
            + " var approve=0;\n"
            + " for(var i=0;i<btns.length;i++){\n"
            + "  var t=(btns[i].textContent||'').replace(/\\s+/g,' ').trim();\n"
            + "  if(/^(approve|allow|setujui|izinkan)(\\b|\\s|:)/i.test(t)"
            + "&&!btns[i].disabled&&visible(btns[i]))approve++;}\n"
            + " if(approve>0)return Math.min(approve,99);\n"
            + " var labelled=document.querySelectorAll("
            + "'[aria-label*=\"approval\" i],[data-testid*=\"approval\" i]');\n"
            + " var best=0;\n"
            + " for(var j=0;j<labelled.length;j++){\n"
            + "  if(!visible(labelled[j]))continue;\n"
            + "  var label=labelled[j].getAttribute('aria-label')||'';\n"
            + "  var m=label.match(/(\\d{1,2})/);\n"
            + "  if(m)best=Math.max(best,parseInt(m[1],10));}\n"
            + " return Math.min(best,99);}\n"
            + "function scanApprovals(){\n"
            + " var n=countApprovals();\n"
            + " if(n!==lastApprovals){lastApprovals=n;\n"
            + "  var b=bridge();if(b&&b.onApprovals)b.onApprovals(n);}}\n"

            // ---------- Pesan masuk (latar belakang) ----------
            + "function assistantNodes(){\n"
            + " return document.querySelectorAll("
            + "'[data-message-role=\"assistant\"],"
            + "[data-message-author-role=\"assistant\"],"
            + "[data-testid*=\"assistant-message\" i],"
            + "[aria-label*=\"Assistant message\" i]');}\n"
            + "function snapshot(){\n"
            + " var nodes=assistantNodes();\n"
            + " var lastLen=0;\n"
            + " if(nodes.length>0){\n"
            + "  lastLen=(nodes[nodes.length-1].textContent||'').length;}\n"
            + " return{count:nodes.length,lastLen:lastLen};}\n"
            + "function takeBaseline(){\n"
            + " var s=snapshot();baseCount=s.count;baseLastLen=s.lastLen;}\n"
            + "function checkUnread(){\n"
            + " if(!background||baseCount<0)return;\n"
            + " var s=snapshot();\n"
            + " var grew=s.count>baseCount;\n"
            + " var textGrew=s.count===baseCount&&baseCount>0"
            + "&&s.lastLen>baseLastLen+80;\n"
            + " if(!grew&&!textGrew)return;\n"
            + " if(settleTimer)clearTimeout(settleTimer);\n"
            + " settleTimer=setTimeout(function(){\n"
            + "  if(!background)return;\n"
            + "  var now=snapshot();\n"
            + "  var delta=now.count-baseCount;\n"
            + "  var stillGrew=now.count===baseCount&&baseCount>0"
            + "&&now.lastLen>baseLastLen+80;\n"
            + "  if(delta>0||stillGrew){\n"
            + "   var b=bridge();\n"
            + "   if(b&&b.onUnread)b.onUnread(delta>0?delta:1);\n"
            + "   baseCount=now.count;baseLastLen=now.lastLen;}\n"
            + " },3000);}\n"

            // ---------- Status sesi ----------
            + "function checkSession(){\n"
            + " if(!onMuse())return;\n"
            + " fetch('/api/session',{credentials:'include',"
            + "headers:{'Accept':'application/json'}}).then(function(res){\n"
            + "  var b=bridge();if(!b||!b.onSession)return;\n"
            + "  if(res.status===401){b.onSession('expired','');return;}\n"
            + "  if(!res.ok){b.onSession('unknown','');return;}\n"
            + "  res.json().then(function(data){\n"
            + "   var detail='';\n"
            + "   if(data&&typeof data==='object'){\n"
            + "    var v=data.vm_state||data.status||data.state||'';\n"
            + "    if(typeof v==='string')detail=v.slice(0,24);}\n"
            + "   b.onSession('live',detail);\n"
            + "  }).catch(function(){b.onSession('live','');});\n"
            + " }).catch(function(){\n"
            + "  var b=bridge();if(b&&b.onSession)b.onSession('unknown','');});}\n"

            // ---------- Pasang ----------
            + "window.__mmaWatchBackground=function(bg){\n"
            + " background=!!bg;\n"
            + " takeBaseline();\n"
            + " if(!background){scanApprovals();detectName();}};\n"
            + "window.__mmaWatchInstall=function(){\n"
            + " if(!onMuse()||window.__mmaWatchOn)return;\n"
            + " window.__mmaWatchOn=true;\n"
            + " setTimeout(function(){\n"
            + "  detectName();scanApprovals();checkSession();takeBaseline();\n"
            + " },2000);\n"
            + " setTimeout(takeBaseline,5000);\n"
            + " try{\n"
            + "  var observer=new MutationObserver(function(){\n"
            + "   if(scanTimer)clearTimeout(scanTimer);\n"
            + "   scanTimer=setTimeout(function(){\n"
            + "    scanApprovals();checkUnread();\n"
            + "   },1200);});\n"
            + "  if(document.body)observer.observe(document.body,"
            + "{childList:true,subtree:true,characterData:true});\n"
            + " }catch(e){}\n"
            + " setInterval(function(){scanApprovals();detectName();},20000);\n"
            + " setInterval(checkSession,300000);};\n"
            + "})();";
}
