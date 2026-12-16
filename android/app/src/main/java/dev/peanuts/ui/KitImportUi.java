package dev.peanuts.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;

import dev.peanuts.build.Kits;

/**
 * Use a kit file… (peanuts-docs/development/BUILD-KITS.md): the system's file picker for a build kit's or a mod kit's .zip, for a phone without internet. The file is taken only when a
 * manifest the app trusts names its SHA-256 (Kits.importFile), off the UI thread. The pick comes back through MainActivity.onActivityResult →
 * LibrarySettings.result → {@link #result}.
 */
public final class KitImportUi {
    private KitImportUi() {}

    static final int REQ_KIT = 91;
    private static Runnable after;   // what a kit that was taken goes on with (the build card's: build the game)
    private static Runnable ended;   // the end of the pick, taken or not (an install that waits for it: ModKitGet)

    public static void pick(Activity a, Runnable afterTaken) { pick(a, afterTaken, null); }

    static void pick(Activity a, Runnable afterTaken, Runnable atEnd) {
        ended = atEnd;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                .putExtra(Intent.EXTRA_MIME_TYPES, new String[] {"application/zip", "application/x-zip-compressed", "application/octet-stream"});
        try { after = afterTaken; a.startActivityForResult(i, REQ_KIT); }
        catch (android.content.ActivityNotFoundException e) { after = null; Toasts.makeText(a, "此设备没有文件选择器。", Toast.LENGTH_LONG).show(); end(); }
    }

    private static void end() { Runnable r = ended; ended = null; if (r != null) r.run(); }

    /** LibrarySettings.result: true when the request was this picker's */
    static boolean result(Activity a, int request, int result, Intent data) {
        if (request != REQ_KIT) return false;
        Runnable then = after;
        after = null;
        if (result != Activity.RESULT_OK || data == null || data.getData() == null) { end(); return true; }
        Uri u = data.getData();
        new Thread(() -> {
            String error = null;
            Kits.Taken taken = null;
            try (InputStream in = a.getContentResolver().openInputStream(u)) {
                if (in == null) throw new IOException("无法打开该文件。");
                taken = Kits.importFile(a, in);
            } catch (IOException | SecurityException e) {
                error = e.getMessage() == null ? "无法读取该文件。" : e.getMessage();
            } catch (RuntimeException e) {   // a provider's or a broken file's own failure: said, never the end of the app
                error = "无法读取该文件。";
            }
            String why = error, file = displayName(a, u);
            boolean checked = taken != null && taken.checked;
            Kits.Taken got = taken;
            dev.peanuts.build.ModKits.Kit mod = taken == null ? null : taken.mod;
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) { end(); return; }
                if (why != null) { Feel.refused(a); new Sheet(a).setTitle("未使用套件文件").setMessage(why).setPositiveButton("确定", null).setOnDismissListener(d -> end()).show(); return; }
                if (got != null && got.ask != null) { ask(a, got.ask, file, then); return; }   // an unsigned kit: the player's yes first, then (end) the rest
                if (got != null && mod == null) Library.kitsChanged();   // an unsigned kit used, or a checked one that ended it: the cover's mark at once
                if (mod != null) Toasts.makeText(a, "Mod 套件 " + mod.version + " 已校验，游戏的“Mod 与金手指”会将其用于对应 Mod。", Toast.LENGTH_LONG).show();
                else if (got != null && got.unsigned) Toasts.makeText(a, "已使用未签名构建套件。你此前已同意使用此文件。", Toast.LENGTH_LONG).show();
                else if (checked) Toasts.makeText(a, "构建套件已校验，此游戏的构建将使用它。", Toast.LENGTH_LONG).show();
                else new Sheet(a).setTitle("未校验")
                        .setMessage("没有任何发行版认可此构建套件，应用无法校验其来源。它不含代码，只修改游戏的"
                                + "数据表，因此游戏的构建会使用它，卡片与日志中也会注明。可在 设置 › 应用 › 构建套件 中停止使用。")
                        .setPositiveButton("确定", null).show();
                if (then != null) then.run();
                end();
            });
        }, "kit-import").start();
        return true;
    }

    /**
     * Allow unsigned build kits is on and no release names this kit file: the question, naming the file, kit.tsv's version and source, and the game. Yes is
     * remembered for this exact file (its SHA-256, Kits.acceptUnsigned), never for every kit; No drops the file and changes nothing
     */
    private static void ask(Activity a, Kits.Unsigned u, String file, Runnable then) {
        String game = u.adds ? u.name : Upstream.profiles().getOrDefault(u.titleId, u.name);
        StringBuilder m = new StringBuilder();
        m.append("文件：").append(file == null ? "一个套件文件" : file).append('\n');
        if (!u.version.isEmpty()) m.append("版本：").append(u.version).append('\n');
        if (!u.source.isEmpty()) m.append("来源：").append(u.source).append('\n');
        m.append("游戏：").append(game).append("（").append(u.titleId).append("）\n");
        m.append("SHA-256: ").append(u.sha256, 0, 12).append("…\n\n");
        m.append(u.adds ? "此应用版本不包含该游戏，此套件会添加它，并在应用下次启动后列出。"
                : "此游戏的构建将使用此套件而非已签名套件，可能改变游戏运行表现。");
        m.append(KitsUi.UNSIGNED_WARNING);
        android.content.Context app = a.getApplicationContext();
        new Sheet(a).setTitle("使用未签名构建套件？").setMessage(m)
                .setPositiveButton("使用此套件", (d, w) -> new Thread(() -> {
                    String err = null;
                    try { Kits.acceptUnsigned(app, u.sha256); } catch (IOException e) { err = e.getMessage(); }
                    String said = err;
                    a.runOnUiThread(() -> {
                        if (a.isFinishing() || a.isDestroyed()) { end(); return; }
                        if (said != null) { Feel.refused(a); new Sheet(a).setTitle("未使用套件文件").setMessage(said).setPositiveButton("确定", null).setOnDismissListener(x -> end()).show(); return; }
                        Library.kitsChanged();   // the game's cover says Unsigned kit at once
                        Toasts.makeText(a, u.adds ? "已使用未签名构建套件。请关闭并重新打开应用以显示 " + game + "。" : "已使用未签名构建套件，" + game + " 的构建将使用它。", Toast.LENGTH_LONG).show();
                        if (then != null) then.run();
                        end();
                    });
                }, "kit-yes").start())
                .setNegativeButton("取消", (d, w) -> { Kits.declineUnsigned(app, u.sha256); end(); })
                .setOnCancelListener(d -> { Kits.declineUnsigned(app, u.sha256); end(); })
                .show();
    }

    /** The picked file's name as the picker shows it, null when the provider gives none */
    private static String displayName(Activity a, Uri u) {
        try (android.database.Cursor c = a.getContentResolver().query(u, new String[] {android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            return c != null && c.moveToFirst() ? c.getString(0) : null;
        } catch (RuntimeException e) { return null; }
    }
}
