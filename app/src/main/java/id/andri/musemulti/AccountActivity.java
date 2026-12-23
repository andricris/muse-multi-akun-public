package id.andri.musemulti;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Message;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.PermissionRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;
import java.util.List;

/**
 * Satu akun Muse dalam WebView berprofil sendiri (proses slot terpisah,
 * lihat App.java). Subclass Slot1..Slot50 cuma penanda proses di manifest.
 */
public abstract class AccountActivity extends Activity {
    private static final String HOME = "https://muse.ai/";
    private static final List<String> INTERNAL_HOSTS = Arrays.asList(
            "muse.ai", "meta.ai", "meta.com", "facebook.com", "instagram.com",
            "google.com", "gstatic.com", "googleapis.com", "appleid.apple.com", "apple.com");

    private WebView webView;
    private ProgressBar progress;
    private ValueCallback<Uri[]> fileCallback;
    private int slot = 0;
    private String accountName = "Akun Muse";
    private boolean foreground = true;
    private long lastAutoQuotaSync = 0L;
    private boolean autoQuotaRetried = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String name = getIntent().getStringExtra("name");
        if (name == null) name = "Akun Muse";
        accountName = name;
        slot = getIntent().getIntExtra("slot", 0);
        String startUrl = getIntent().getStringExtra("url");
        String broadcastMsg = getIntent().getStringExtra("broadcast_msg");

        Palette pal = Palette.current(this);
        getWindow().setStatusBarColor(pal.bg);
        if (!pal.dark) getWindow().getDecorView().setSystemUiVisibility(
                android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(pal.bg);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(pal.bg);
        bar.setPadding(dp(10), dp(8), dp(10), dp(8));

        TextView back = pillButton(pal, "‹ Akun");
        back.setOnClickListener(v -> finish());
        bar.addView(back, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));

        TextView title = new TextView(this);
        title.setText(name);
        title.setTextColor(pal.deep);
        title.setTextSize(16);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setPadding(dp(10), 0, dp(10), 0);
        title.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        TextView quotaBtn = pillButton(pal, "Kuota");
        quotaBtn.setPadding(dp(13), dp(10), dp(13), dp(10));
        quotaBtn.setContentDescription("Sync Kuota");
        quotaBtn.setOnClickListener(v -> syncQuota(true));
        LinearLayout.LayoutParams quotaLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
        quotaLp.rightMargin = dp(8);
        bar.addView(quotaBtn, quotaLp);

        TextView reload = circleBarButton(pal, "🔄");
        reload.setContentDescription("Muat ulang");
        reload.setOnClickListener(v -> webView.reload());
        bar.addView(reload, new LinearLayout.LayoutParams(dp(44), dp(44)));

        TextView home = circleBarButton(pal, "🏠");
        home.setContentDescription("Beranda Muse");
        home.setOnClickListener(v -> webView.loadUrl(HOME));
        LinearLayout.LayoutParams homeLp = new LinearLayout.LayoutParams(dp(44), dp(44));
        homeLp.leftMargin = dp(8);
        bar.addView(home, homeLp);

        root.addView(bar);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(android.view.View.GONE);
        root.addView(progress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        webView = new WebView(this);
        setupWebView();
        android.widget.FrameLayout webBox = new android.widget.FrameLayout(this);
        webBox.addView(webView, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (broadcastMsg != null && !broadcastMsg.isEmpty()) {
            TextView paste = new TextView(this);
            paste.setText("📋 Tempel Broadcast");
            paste.setSingleLine(true);
            paste.setEllipsize(android.text.TextUtils.TruncateAt.END);
            paste.setMaxWidth(dp(280));
            paste.setTextColor(Color.WHITE);
            paste.setTextSize(14);
            paste.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            paste.setGravity(android.view.Gravity.CENTER);
            paste.setBackground(Cute.roundRect(pal.primaryBtn, dp(24)));
            Cute.pressable(paste);
            Cute.popIn(paste, 300);
            paste.setElevation(dp(6));
            paste.setPadding(dp(18), dp(12), dp(18), dp(12));
            paste.setOnClickListener(v -> {
                android.content.ClipboardManager cm = (android.content.ClipboardManager)
                        getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(
                        android.content.ClipData.newPlainText("broadcast", broadcastMsg));
                Toast.makeText(this,
                        "Pesan broadcast tersalin. Tempel manual di kolom chat Muse.",
                        Toast.LENGTH_LONG).show();
            });
            android.widget.FrameLayout.LayoutParams pLp =
                    new android.widget.FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            pLp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
            pLp.setMargins(dp(16), dp(16), dp(16), dp(88));
            webBox.addView(paste, pLp);
        }
        root.addView(webBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        // Izin runtime mic/kamera supaya voice note web bisa jalan.
        java.util.List<String> need = new java.util.ArrayList<>();
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != android.content.pm.PackageManager.PERMISSION_GRANTED)
            need.add(android.Manifest.permission.RECORD_AUDIO);
        if (checkSelfPermission(android.Manifest.permission.CAMERA)
                != android.content.pm.PackageManager.PERMISSION_GRANTED)
            need.add(android.Manifest.permission.CAMERA);
        if (!need.isEmpty())
            requestPermissions(need.toArray(new String[0]), 1002);

        if (savedInstanceState != null && startUrl == null) {
            webView.restoreState(savedInstanceState);
        } else if (startUrl != null && startUrl.startsWith("https://")) {
            webView.loadUrl(startUrl);
        } else {
            webView.loadUrl(HOME);
        }
    }

    private TextView pillButton(Palette pal, String label) {
        TextView b = Cute.pill(this, pal, label, pal.deep, pal.card);
        b.setTextSize(14);
        Cute.pressable(b);
        return b;
    }

    private TextView circleBarButton(Palette pal, String label) {
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextSize(17);
        b.setGravity(android.view.Gravity.CENTER);
        android.graphics.drawable.GradientDrawable g =
                new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(pal.card);
        b.setBackground(g);
        b.setElevation(dp(2));
        Cute.pressable(b);
        return b;
    }

    private void setupWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        // UA dibuat seperti Chrome mobile (buang penanda "; wv" WebView):
        // tanpa ini login Google langsung ditolak "browser tidak aman".
        String ua = s.getUserAgentString();
        if (ua != null) {
            ua = ua.replace("; wv)", ")").replace("Version/4.0 ", "");
            s.setUserAgentString(ua);
        }

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        // Jembatan baca-saja buat hasil sinkron kuota (lihat QuotaJs).
        webView.addJavascriptInterface(new QuotaBridge(), "MuseQuotaBridge");
        // Jembatan baca-saja pemantau nama/badge/sesi (lihat WatchJs).
        webView.addJavascriptInterface(new WatchBridge(), "MuseWatchBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) {
                    if (isInternal(uri.getHost())) return false;
                    openExternal(uri);
                    return true;
                }
                openExternal(uri);
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                // Catat URL terakhir slot ini (buat default pin tautan).
                if (url != null && url.startsWith("https://muse.ai")) {
                    Store.saveLastUrl(AccountActivity.this, slot, url);
                    // Pasang pemantau nama/badge/sesi (baca-saja, WatchJs).
                    view.evaluateJavascript(WatchJs.installCall(), null);
                    view.evaluateJavascript(
                            WatchJs.backgroundCall(!foreground), null);
                    // Sinkron kuota otomatis (dijeda min. 60 dtk antar percobaan).
                    long now = System.currentTimeMillis();
                    if (now - lastAutoQuotaSync >= 60_000L) {
                        lastAutoQuotaSync = now;
                        syncQuota(false);
                    }
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    Toast.makeText(AccountActivity.this,
                            "Gagal memuat halaman. Cek koneksi lalu tekan tombol muat ulang.",
                            Toast.LENGTH_LONG).show();
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setProgress(newProgress);
                progress.setVisibility(newProgress >= 100
                        ? android.view.View.GONE : android.view.View.VISIBLE);
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = params.createIntent();
                try {
                    startActivityForResult(intent, 1001);
                } catch (ActivityNotFoundException e) {
                    fileCallback = null;
                    Toast.makeText(AccountActivity.this,
                            "Tidak ada aplikasi pemilih file.", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                // Mic/kamera web (voice note dll) hanya untuk host internal.
                String host = request.getOrigin() != null ? request.getOrigin().getHost() : null;
                if (isInternal(host)) {
                    request.grant(request.getResources());
                } else {
                    request.deny();
                }
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog,
                                          boolean isUserGesture, Message resultMsg) {
                // Popup (mis. login) dibuka di WebView yang sama.
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(webView);
                resultMsg.sendToTarget();
                return true;
            }
        });

        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            try {
                DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                req.setMimeType(mimeType);
                req.addRequestHeader("User-Agent", userAgent);
                String cookiesHeader = CookieManager.getInstance().getCookie(url);
                if (cookiesHeader != null) req.addRequestHeader("Cookie", cookiesHeader);
                req.setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType));
                req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                        URLUtil.guessFileName(url, contentDisposition, mimeType));
                DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                if (dm != null) {
                    dm.enqueue(req);
                    Toast.makeText(this, "Mengunduh file…", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Unduhan gagal dimulai.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ---------- Sinkron kuota (baca-saja, lihat QuotaJs) ----------

    private void syncQuota(boolean manual) {
        if (webView == null) return;
        String url = webView.getUrl();
        if (url == null || !url.startsWith("https://muse.ai")) {
            if (manual) Toast.makeText(this,
                    "Buka muse.ai dulu, baru sync kuota.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (manual) Toast.makeText(this, "Menyinkronkan kuota…",
                Toast.LENGTH_SHORT).show();
        webView.evaluateJavascript(QuotaJs.syncCall(manual), null);
    }

    /** Terima payload kuota dari JS; validasi + simpan per slot. */
    private class QuotaBridge {
        @android.webkit.JavascriptInterface
        public void onQuota(final String json, final boolean manual) {
            runOnUiThread(() -> {
                if (webView == null) return;
                String url = webView.getUrl();
                if (url == null || !url.startsWith("https://muse.ai")) return;
                try {
                    Quota q = Quota.fromJson(new org.json.JSONObject(json));
                    if (!q.hasData()) {
                        onQuotaFailedInternal(manual);
                        return;
                    }
                    Quota old = Quota.load(AccountActivity.this, slot);
                    q.syncedAt = System.currentTimeMillis();
                    q.failedAt = old.failedAt;
                    Quota.save(AccountActivity.this, slot, q);
                    if (manual) {
                        int left = q.weeklyLeft();
                        Toast.makeText(AccountActivity.this,
                                left >= 0
                                        ? "Kuota tersinkron: weekly sisa " + left + "%."
                                        : "Kuota tersinkron.",
                                Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    onQuotaFailedInternal(manual);
                }
            });
        }

        @android.webkit.JavascriptInterface
        public void onQuotaFailed(final boolean manual) {
            runOnUiThread(() -> onQuotaFailedInternal(manual));
        }
    }

    private void onQuotaFailedInternal(boolean manual) {
        // Satu kali coba ulang otomatis (sesi kadang belum siap saat load awal).
        if (!manual && !autoQuotaRetried && webView != null) {
            autoQuotaRetried = true;
            webView.postDelayed(() -> syncQuota(false), 2500L);
            return;
        }
        Quota.markFailed(this, slot);
        if (manual) Toast.makeText(this,
                "Sync kuota gagal. Pastikan sudah login Muse, lalu coba lagi.",
                Toast.LENGTH_LONG).show();
    }

    // ---------- Pemantau nama/badge/sesi (baca-saja, lihat WatchJs) ----------

    private boolean onMusePage() {
        if (webView == null) return false;
        String url = webView.getUrl();
        return url != null && url.startsWith("https://muse.ai");
    }

    /** Terima nama/angka/status dari JS; validasi + simpan per slot. */
    private class WatchBridge {
        @android.webkit.JavascriptInterface
        public void onDetectedName(final String raw) {
            runOnUiThread(() -> {
                if (!onMusePage()) return;
                String name = SlotState.validName(raw);
                if (name.isEmpty()) return;
                SlotState st = SlotState.load(AccountActivity.this, slot);
                if (!name.equals(st.detectedName)) {
                    st.detectedName = name;
                    SlotState.save(AccountActivity.this, slot, st);
                }
            });
        }

        @android.webkit.JavascriptInterface
        public void onApprovals(final int count) {
            runOnUiThread(() -> {
                if (!onMusePage()) return;
                int n = Math.max(0, Math.min(99, count));
                SlotState st = SlotState.load(AccountActivity.this, slot);
                int before = st.approvals;
                if (n != before) {
                    st.approvals = n;
                    SlotState.save(AccountActivity.this, slot, st);
                }
                // Notifikasi hanya saat jumlah naik & akun di latar belakang.
                if (n > before && !foreground) {
                    Notif.approval(AccountActivity.this, slot, accountName, n);
                }
            });
        }

        @android.webkit.JavascriptInterface
        public void onUnread(final int delta) {
            runOnUiThread(() -> {
                if (!onMusePage() || foreground) return;
                int d = Math.max(1, Math.min(20, delta));
                SlotState st = SlotState.load(AccountActivity.this, slot);
                st.unread = Math.min(99, st.unread + d);
                SlotState.save(AccountActivity.this, slot, st);
                Notif.message(AccountActivity.this, slot, accountName,
                        st.unread);
            });
        }

        @android.webkit.JavascriptInterface
        public void onSession(final String rawState, final String rawDetail) {
            runOnUiThread(() -> {
                if (!onMusePage()) return;
                String state = SlotState.validSession(rawState);
                if (state.isEmpty()) return;
                SlotState st = SlotState.load(AccountActivity.this, slot);
                // "unknown" (jaringan gagal) tidak menimpa status jelas.
                if ("unknown".equals(state) && !st.session.isEmpty()
                        && !"unknown".equals(st.session)) return;
                String detail = SlotState.validDetail(rawDetail);
                if (!state.equals(st.session)
                        || !detail.equals(st.sessionDetail)) {
                    st.session = state;
                    st.sessionDetail = detail;
                    SlotState.save(AccountActivity.this, slot, st);
                }
            });
        }
    }

    private boolean isInternal(String host) {
        if (host == null) return false;
        for (String h : INTERNAL_HOSTS) {
            if (host.equals(h) || host.endsWith("." + h)) return true;
        }
        return false;
    }

    private void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException ignored) {
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1001 && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount();
                    result = new Uri[n];
                    for (int i = 0; i < n; i++) {
                        result[i] = data.getClipData().getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    result = new Uri[]{data.getData()};
                }
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override
    protected void onPause() {
        super.onPause();
        foreground = false;
        CookieManager.getInstance().flush();
        if (webView != null) {
            // Baseline pesan diambil saat akun ditinggalkan; balasan yang
            // datang sesudahnya jadi badge unread (lihat WatchJs).
            webView.evaluateJavascript(WatchJs.backgroundCall(true), null);
            // WebView sengaja TIDAK di-onPause supaya pemantau badge
            // tetap hidup selama proses slot berjalan. Android tetap
            // bisa membunuh prosesnya — badge berhenti sampai akun
            // dibuka lagi (jujur di README/UI).
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        foreground = true;
        if (webView != null) {
            webView.onResume();
            webView.evaluateJavascript(WatchJs.backgroundCall(false), null);
        }
        // Akun dibuka: pesan dianggap terbaca, notifikasinya dibersihkan.
        SlotState st = SlotState.load(this, slot);
        if (st.unread > 0) {
            st.unread = 0;
            SlotState.save(this, slot, st);
        }
        Notif.cancelMessage(this, slot);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
