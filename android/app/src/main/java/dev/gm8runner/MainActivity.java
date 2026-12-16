package dev.gm8runner;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;

/** Offline launcher; imported games are copied into app-private storage. */
public final class MainActivity extends Activity {
    private static final int PICK_GAME = 1;
    private LinearLayout games;
    private TextView status;
    private Button importButton;
    private boolean importing;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(16 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);
        TextView title = new TextView(this);
        title.setText("gm8runner"); title.setTextSize(26);
        root.addView(title);
        status = new TextView(this);
        status.setText("Импортируйте ZIP с игрой и её файлами или отдельный EXE.");
        root.addView(status);
        importButton = new Button(this);
        importButton.setText("Добавить ZIP / EXE");
        importButton.setOnClickListener(v -> pickGame());
        root.addView(importButton);
        ScrollView scroll = new ScrollView(this);
        games = new LinearLayout(this); games.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(games); root.addView(scroll);
        setContentView(root);
        refreshGames();
    }
    private File library() { return new File(getFilesDir(), "games"); }
    private void pickGame() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
        try { startActivityForResult(intent, PICK_GAME); }
        catch (android.content.ActivityNotFoundException e) { status.setText("Системный выбор файлов недоступен."); }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_GAME || result != RESULT_OK || data == null || data.getData() == null || importing) return;
        Uri uri = data.getData();
        String name = displayName(uri);
        String lower = name.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".zip") && !lower.endsWith(".exe")) {
            status.setText("Выберите файл ZIP или EXE."); return;
        }
        importing = true; importButton.setEnabled(false);
        status.setText("Копирование игры…");
        new Thread(() -> {
            String error = null;
            try { importGame(uri, name); } catch (Exception ex) { error = ex.getMessage(); }
            final String message = error;
            runOnUiThread(() -> {
                importing = false; importButton.setEnabled(true);
                status.setText(message == null ? "Игра добавлена." : "Ошибка импорта: " + message);
                refreshGames();
            });
        }, "game-import").start();
    }
    private String displayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && cursor.getString(0) != null) return cursor.getString(0);
        } catch (RuntimeException ignored) { }
        return "game";
    }
    private static String safeName(String name) {
        name = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        if (name.length() > 120) name = name.substring(0, 115) + name.substring(name.length() - 4);
        return name.isEmpty() || name.equals(".") || name.equals("..") ? "game.exe" : name;
    }
    private static String idFor(Uri uri) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(uri.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < 12; i++) out.append(String.format(Locale.ROOT, "%02x", hash[i] & 255));
        return out.toString();
    }
    private void importGame(Uri uri, String originalName) throws Exception {
        File dir = new File(library(), idFor(uri));
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Не удалось создать папку игры");
        File temp = new File(dir, "import.tmp");
        File target = new File(dir, safeName(originalName));
        try {
            try (InputStream in = getContentResolver().openInputStream(uri); FileOutputStream out = new FileOutputStream(temp)) {
                if (in == null) throw new IOException("Не удалось открыть файл");
                byte[] buffer = new byte[256 * 1024]; int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                out.getFD().sync();
            }
            if (!temp.renameTo(target)) throw new IOException("Не удалось сохранить игру");
            File[] files = dir.listFiles();
            if (files != null) for (File file : files) if (!file.equals(target) && file.isFile()) file.delete();
        } finally { if (temp.exists()) temp.delete(); }
    }
    private void refreshGames() {
        games.removeAllViews();
        File[] dirs = library().listFiles(File::isDirectory);
        if (dirs == null) return;
        Arrays.sort(dirs);
        for (File dir : dirs) {
            File[] files = dir.listFiles(f -> f.isFile() && (f.getName().toLowerCase(Locale.ROOT).endsWith(".zip") || f.getName().toLowerCase(Locale.ROOT).endsWith(".exe")));
            if (files == null || files.length == 0) continue;
            File game = files[0];
            Button button = new Button(this);
            button.setText(game.getName()); button.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            button.setOnClickListener(v -> launchGame(dir, game));
            button.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this).setTitle("Удалить игру?").setMessage("Сохранения и настройки управления останутся.")
                        .setNegativeButton("Отмена", null).setPositiveButton("Удалить", (dialog, which) -> {
                            if (!game.delete()) status.setText("Не удалось удалить игру.");
                            dir.delete(); refreshGames();
                        }).show();
                return true;
            });
            games.addView(button);
        }
    }
    private void launchGame(File dir, File game) {
        File save = new File(getFilesDir(), "saves/" + dir.getName());
        File layouts = new File(getFilesDir(), "layouts");
        if ((!save.isDirectory() && !save.mkdirs()) || (!layouts.isDirectory() && !layouts.mkdirs())) {
            status.setText("Не удалось создать папку сохранений."); return;
        }
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra("game", game.getAbsolutePath());
        intent.putExtra("save", save.getAbsolutePath());
        intent.putExtra("layout", new File(layouts, dir.getName() + ".cfg").getAbsolutePath());
        startActivity(intent);
    }
}
