package id.andri.musemulti;

import android.app.Application;
import android.webkit.WebView;

/**
 * Tiap slot akun jalan di proses sendiri (:p1 .. :p50).
 * Di proses slot, suffix direktori data WebView diset sebelum WebView apa pun
 * dibuat, jadi cookie/localStorage tiap akun benar-benar terpisah permanen.
 */
public class App extends Application {
    /** Sudah lolos PIN di proses utama ini (reset tiap app dibuka dari awal). */
    public static boolean unlocked = false;

    @Override
    public void onCreate() {
        super.onCreate();
        String process = getProcessName();
        if (process != null) {
            int idx = process.lastIndexOf(":p");
            if (idx >= 0) {
                String slot = process.substring(idx + 2);
                try {
                    WebView.setDataDirectorySuffix("akun_" + slot);
                } catch (IllegalStateException ignored) {
                    // Sudah pernah diset di proses ini.
                }
            }
        }
    }
}
