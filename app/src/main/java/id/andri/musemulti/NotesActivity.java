package id.andri.musemulti;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Catatan bersama: papan catatan lokal yang bisa disalin ke akun mana pun. */
public class NotesActivity extends Activity {
    private Palette pal;
    private LinearLayout listBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pal = Palette.current(this);
        getWindow().setStatusBarColor(pal.bg);
        getWindow().setNavigationBarColor(pal.bg);
        if (!pal.dark) getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(pal.bg);
        Cute.fruitBackground(this, pal, root);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.TRANSPARENT);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Cute.dp(this, 18), Cute.dp(this, 26),
                Cute.dp(this, 18), Cute.dp(this, 110));
        scroll.addView(col);
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        col.addView(Cute.header(this, pal, "Catatan Bersama 📝"));
        TextView sub = Cute.text(this,
                "Catatan tersimpan di HP ini. Salin, lalu tempel ke akun Muse mana pun "
                        + "buat oper konteks antar akun.", 13, pal.muted, false);
        sub.setLineSpacing(0, 1.2f);
        sub.setPadding(0, Cute.dp(this, 10), 0, 0);
        col.addView(sub);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lbLp = Cute.wrap();
        lbLp.topMargin = Cute.dp(this, 16);
        col.addView(listBox, lbLp);

        TextView add = Cute.pill(this, pal, "+ Catatan Baru", Color.WHITE, pal.primaryBtn);
        add.setOnClickListener(v -> editNote(null));
        Cute.pressable(add);
        FrameLayout.LayoutParams addLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Cute.dp(this, 52));
        addLp.gravity = Gravity.BOTTOM;
        addLp.setMargins(Cute.dp(this, 18), 0, Cute.dp(this, 18), Cute.dp(this, 18));
        root.addView(add, addLp);

        setContentView(root);
        render();
    }

    private void render() {
        listBox.removeAllViews();
        List<Store.Note> notes = Store.loadNotes(this);
        if (notes.isEmpty()) {
            listBox.addView(Cute.emptyState(this, pal,
                    "Belum ada catatan.\nTekan + Catatan Baru di bawah."));
            return;
        }
        for (int i = 0; i < notes.size(); i++) {
            View cardView = noteCard(notes.get(i));
            listBox.addView(cardView);
            Cute.popIn(cardView, Math.min(i, 8) * 45L);
        }
    }

    private View noteCard(Store.Note note) {
        LinearLayout card = Cute.card(this, pal);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cLp = Cute.wrap();
        cLp.bottomMargin = Cute.dp(this, 12);
        card.setLayoutParams(cLp);

        TextView title = Cute.text(this,
                note.title.isEmpty() ? "(tanpa judul)" : note.title, 16, pal.text, true);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(title);
        if (!note.body.isEmpty()) {
            TextView body = Cute.text(this, note.body, 13, pal.muted, false);
            body.setMaxLines(4);
            body.setEllipsize(android.text.TextUtils.TruncateAt.END);
            body.setLineSpacing(0, 1.2f);
            body.setPadding(0, Cute.dp(this, 6), 0, 0);
            card.addView(body);
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams aLp = Cute.wrap();
        aLp.topMargin = Cute.dp(this, 12);
        actions.setLayoutParams(aLp);
        TextView copy = Cute.pill(this, pal, "📋 Salin", Color.WHITE, pal.primaryBtn);
        copy.setOnClickListener(v -> copyNote(note));
        Cute.pressable(copy);
        actions.addView(copy, new LinearLayout.LayoutParams(0, Cute.dp(this, 44), 1f));
        TextView edit = Cute.pill(this, pal, "✏️ Edit", pal.deep, pal.soft);
        edit.setOnClickListener(v -> editNote(note));
        Cute.pressable(edit);
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                0, Cute.dp(this, 44), 1f);
        eLp.leftMargin = Cute.dp(this, 8);
        actions.addView(edit, eLp);
        TextView del = Cute.pill(this, pal, "🗑", pal.deep, pal.soft);
        del.setContentDescription("Hapus catatan");
        del.setOnClickListener(v -> confirmDelete(note));
        Cute.pressable(del);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                Cute.dp(this, 56), Cute.dp(this, 44));
        dLp.leftMargin = Cute.dp(this, 8);
        actions.addView(del, dLp);
        card.addView(actions);
        return card;
    }

    private void copyNote(Store.Note note) {
        String text = note.title.isEmpty() ? note.body
                : note.title + "\n" + note.body;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("catatan", text));
        Toast.makeText(this, "Catatan tersalin, tinggal tempel.", Toast.LENGTH_SHORT).show();
    }

    private void editNote(Store.Note existing) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText title = CuteDialog.input(this, pal, "Judul catatan");
        title.setSingleLine(true);
        EditText body = CuteDialog.input(this, pal, "Isi catatan...");
        body.setMinLines(4);
        body.setGravity(Gravity.TOP);
        if (existing != null) {
            title.setText(existing.title);
            body.setText(existing.body);
        }
        LinearLayout.LayoutParams bLp = Cute.wrap();
        bLp.topMargin = Cute.dp(this, 10);
        box.addView(title);
        box.addView(body, bLp);
        new CuteDialog(this, pal)
                .title(existing == null ? "Catatan Baru 📝" : "Edit Catatan")
                .content(box)
                .buttons("Batal", null, "Simpan", () -> {
                    String t = title.getText().toString().trim();
                    String b = body.getText().toString().trim();
                    if (t.isEmpty() && b.isEmpty()) {
                        Toast.makeText(this, "Catatan kosong, tidak disimpan.",
                                Toast.LENGTH_SHORT).show();
                        return false;
                    }
                    List<Store.Note> notes = Store.loadNotes(this);
                    if (existing == null) {
                        notes.add(0, new Store.Note(t, b, System.currentTimeMillis()));
                    } else {
                        for (Store.Note n : notes) {
                            if (n.ts == existing.ts && n.title.equals(existing.title)) {
                                n.title = t;
                                n.body = b;
                                break;
                            }
                        }
                    }
                    Store.saveNotes(this, notes);
                    render();
                    return true;
                }, false)
                .show();
    }

    private void confirmDelete(Store.Note note) {
        new CuteDialog(this, pal)
                .title("Hapus catatan?")
                .message(note.title.isEmpty() ? note.body : note.title)
                .buttons("Batal", null, "Hapus", () -> {
                    List<Store.Note> notes = Store.loadNotes(this);
                    notes.removeIf(n -> n.ts == note.ts && n.title.equals(note.title));
                    Store.saveNotes(this, notes);
                    render();
                    return true;
                }, true)
                .show();
    }
}
