package dev.nxnative.android;

import dev.peanuts.ui.Zh;   // PEANUTS: Chinese table (assets/zh.tsv)

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.widget.CheckBox;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Settings › Storage: lists what the app wrote that can go (StorageScan), grouped by kind with each item's size and the total, and removes only what the player ticks
 * and confirms. A game's pack and shaders go only through its "Remove game data…", which names every folder first. Saves are never listed or removed (StorageScan's
 * guard; the save folders of every game, picked or default, are added to it here). Refused while a game, Prepare, a copy, a save backup or a pack export runs.
 */
final class StorageUi {
    private StorageUi() {}

    /** Why nothing may be scanned now, or null */
    private static String busy(Context c, List<Game> games) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningAppProcessInfo> l = am == null ? null : am.getRunningAppProcesses();
        if (l != null) for (ActivityManager.RunningAppProcessInfo p : l) {
            if (p.processName == null) continue;
            if (p.processName.endsWith(":game")) return "游戏正在运行：请先停止（游戏内菜单 › 停止游戏）。";
            if (p.processName.endsWith(":pack")) return "准备正在运行：请等待或暂停，并先关闭应用的“准备”页面。";
        }
        if (GameCopy.running()) return "正在复制到应用：请等待。";
        for (Game g : games) if (SaveUi.busy(g.titleId) || PackUi.busy(g.titleId)) return "正在备份存档或导出整合包：" + g.name + "，请等待。";
        return null;
    }

    /** The app's folders, with every save folder the app knows of protected */
    static StorageScan.Roots roots(Context c, List<Game> games) {
        StorageScan.Roots r = new StorageScan.Roots(AppStorage.root(c), c.getFilesDir(), c.getCacheDir(), c.getNoBackupFilesDir());
        Set<String> ids = new LinkedHashSet<>();
        for (Profile p : Profile.all()) ids.add(p.titleId);
        for (Game g : games) {
            ids.add(g.titleId);
            r.save(Folders.save(c, g));
            r.save(Prefs.oldSaveDefault(new File(g.gameDir), g.titleId));
        }
        for (String id : ids) {
            String picked = Prefs.folder(c, "save_" + id);
            if (picked != null) r.save(new File(picked));
            r.save(AppStorage.save(c, id));
            r.save(AppStorage.appSave(c, id));   // PEANUTS: with a save folder set (DefaultSaves) the app's own copy is protected too
            java.io.File def = AppStorage.defaultSaveDir(c, id);
            if (def != null) r.save(def);
        }
        return r;
    }

    static List<StorageScan.Listed> listed(List<Game> games) {
        List<StorageScan.Listed> l = new ArrayList<>();
        for (Game g : games) l.add(new StorageScan.Listed(g.titleId, g.gameDir, g.packDir));
        return l;
    }

    static void dialog(MainActivity a) {
        List<Game> games = Game.load(a);
        String why = busy(a, games);
        if (why != null) { a.error(why); return; }
        AlertDialog wait = new dev.peanuts.ui.Sheet(a).setMessage(Zh.t("Looking at the app's storage…")).setCancelable(false).show();
        Context app = a.getApplicationContext();
        new Thread(() -> {
            StorageScan.Roots r = roots(app, games);
            List<StorageScan.Item> items = StorageScan.scan(r, listed(games), BuildConfig.NX_DMSH_VK_CHAIN, Updater.pending());
            a.runOnUiThread(() -> {
                wait.dismiss();
                if (!gone(a)) show(a, r, games, items);
            });
        }, "nxstorage-scan").start();
    }

    private static boolean gone(Activity a) { return a.isFinishing() || a.isDestroyed(); }

    private static void show(MainActivity a, StorageScan.Roots r, List<Game> games, List<StorageScan.Item> items) {
        dev.peanuts.ui.Sheet.Body box = new dev.peanuts.ui.Sheet.Body(a);
        TextView total = box.text("");
        List<CheckBox> boxes = new ArrayList<>();
        List<StorageScan.Item> order = new ArrayList<>();
        Runnable sum = () -> {
            long n = 0;
            for (int i = 0; i < boxes.size(); i++) if (boxes.get(i).isChecked()) n += order.get(i).bytes;
            total.setText(dev.peanuts.ui.Zh.t("可清理 " + StorageScan.bytes(StorageScan.total(items)) + "；已勾选 " + StorageScan.bytes(n) + "。存档永远不会被列出或删除。"));
        };
        if (items.isEmpty()) box.note("Nothing to clean up.");
        for (Map.Entry<StorageScan.Kind, List<StorageScan.Item>> e : StorageScan.byKind(items).entrySet()) {
            StorageScan.Kind k = e.getKey();
            box.group(Ui.section(a, k.title + " \u00b7 " + StorageScan.bytes(StorageScan.total(e.getValue()))));
            box.note(k.about);
            for (StorageScan.Item it : e.getValue()) {
                CheckBox cb = new CheckBox(a);
                cb.setText(dev.peanuts.ui.Zh.t(it.label + " · " + StorageScan.bytes(it.bytes)));
                cb.setChecked(k.preselected);
                cb.setOnCheckedChangeListener((b, on) -> sum.run());
                box.add(cb, it == e.getValue().get(0) ? dev.peanuts.ui.Sheet.LABEL : 0);   // the kind's check boxes: one block under its heading
                boxes.add(cb);
                order.add(it);
            }
        }
        sum.run();
        if (!games.isEmpty()) {
            box.group(Ui.section(a, "A game's data"));
            box.note("A game's pack and shaders are kept while it is in your list. Remove game data… shows what it takes first.");
        }
        AlertDialog[] d = {null};
        for (Game g : games) box.under(Ui.button(a, "移除 " + g.name + " 的数据…", Ui.Kind.TONAL, v -> { d[0].dismiss(); gameData(a, r, games, g); }));
        AlertDialog.Builder b = Ui.sheet(a, "Storage", box).setNegativeButton("Close", null);
        if (!items.isEmpty()) b.setPositiveButton("Remove ticked", (x, w) -> {
            List<StorageScan.Item> pick = new ArrayList<>();
            for (int i = 0; i < boxes.size(); i++) if (boxes.get(i).isChecked()) pick.add(order.get(i));
            if (pick.isEmpty()) return;
            confirm(a, r, "移除 " + pick.size() + " 个项目？", pick, null);
        });
        d[0] = b.show();
    }

    private static void gameData(MainActivity a, StorageScan.Roots r, List<Game> games, Game g) {
        List<StorageScan.Item> l = StorageScan.gameData(r, listed(List.of(g)).get(0), listed(games));
        if (l.isEmpty()) { a.error(g.name + " 在应用存储中没有可清理的数据（整合包在别处或不存在）。存档永远不会被移除。"); return; }
        confirm(a, r, "移除 " + g.name + " 的数据？", l, "游戏仍会保留在列表中；“游玩”需要重新准备（或使用“导入整合包…”）。你的存档会保留。");
    }

    /** Names exactly what goes, then removes it off the UI thread (each item checked by the guard again) */
    private static void confirm(MainActivity a, StorageScan.Roots r, String title, List<StorageScan.Item> pick, String note) {
        List<StorageScan.Item> l = StorageScan.distinct(pick);
        StringBuilder m = new StringBuilder();
        for (StorageScan.Item it : l) m.append("· ").append(it.label).append(" (").append(StorageScan.bytes(it.bytes)).append(")\n");
        m.append("\n").append("共计 ").append(StorageScan.bytes(StorageScan.total(l))).append("，此操作无法撤销。");
        if (note != null) m.append(" ").append(note);
        else m.append(" 存档永远不会被删除。");
        Ui.confirmDanger(a, title, m, "删除", () -> {
            String why = busy(a, Game.load(a));   // something may have started while the list showed
            if (why != null) { a.error(why); return; }
            AlertDialog wait = new dev.peanuts.ui.Sheet(a).setMessage(Zh.t("Removing…")).setCancelable(false).show();
            new Thread(() -> {
                StorageScan.Result res = StorageScan.delete(r, l);
                a.runOnUiThread(() -> {
                    wait.dismiss();
                    if (gone(a)) return;
                    a.refresh();
                    String done = "已释放 " + StorageScan.bytes(res.freed) + "。";
                    if (res.problems.isEmpty()) new dev.peanuts.ui.Sheet(a).setMessage(done).setPositiveButton("确定", null).show();
                    else Ui.explain(a, "未能删除全部内容", done, String.join("\n", res.problems)).setPositiveButton("确定", null).show();
                });
            }, "nxstorage-remove").start();
        });
    }
}
