package dev.peanuts.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;

import java.io.IOException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.function.Consumer;

import dev.peanuts.build.BuildLogBundle;
import dev.peanuts.build.Kits;
import dev.peanuts.build.KitsAhead;
import dev.peanuts.build.ModKits;
import dev.peanuts.mods.ModPort;

/**
 * The mod kit of a mod that is being added or converted (peanuts-docs/development/BUILD-KITS.md, "Mod kits"): the newest one this app can run, from the releases when the player
 * allowed downloads, else from this device. Called by the worker that installs the mod, which waits here for the player's answer when there is something to ask:
 * whether to download (a kit is 64 KB), or what to do when that failed. Nothing is fetched before the yes.
 */
public final class ModKitGet {
    private ModKitGet() {}

    /** No kit, and why, in player words: nothing was installed or changed */
    public static final class NoKit extends IOException { NoKit(String why) { super(why); } }

    private enum Answer { ALLOW, HERE, FILE, AGAIN, CANCEL }

    private static boolean offered;   // in this run of the app, the player kept to the kit that is here: not asked again at the next mod

    /** Off the UI thread. say: what goes on, for the row or the dialog that shows the install */
    public static ModPort port(Activity a, ModKits.Mod mod, Consumer<String> say) throws NoKit {
        Context app = a.getApplicationContext();
        Kits.Log log = s -> android.util.Log.i("peanuts", s);
        boolean picked = false;   // the player gave a kit file: that is the kit then
        while (true) {
            String failed = null;
            boolean may = ModKits.fetches() && Kits.allowed(app);
            if (may) {
                say.accept("正在获取 Mod 套件…");
                ModKits.refresh(app, log);
                ModKits.Kit k = ModKits.newest(app, mod.titleId, mod.port, false);
                if (k != null && !ModKits.here(app, k)) {
                    try { ModKits.download(app, k); } catch (IOException e) { failed = e.getMessage() == null ? "无网络连接" : e.getMessage(); log.line("mod kit " + k + ": " + failed); }
                }
            }
            ModKits.Kit newest = ModKits.newest(app, mod.titleId, mod.port, false);
            if (newest == null) throw new NoKit(mod.name + " 的 Mod 套件需要更新版本的 Peanuts Native，未作任何更改。");
            ModPort here = ModKits.here(app, mod.titleId, mod.port, log);
            boolean ask = here == null || !may && ModKits.fetches() && !offered && !picked;
            if (!ask) { say.accept("Mod 套件 " + here.version + "。"); return here; }
            switch (ask(a, mod, newest, here, may, failed)) {
                case ALLOW: Kits.allow(app, true); KitsAhead.schedule(app); break;
                case HERE: offered = true; break;
                case FILE: file(a); picked = true; break;
                case AGAIN: break;
                default: throw new NoKit(mod.name + " 是为另一版本的游戏制作的，需要其 Mod 套件进行转换；未安装套件，未作任何更改。");
            }
        }
    }

    /** The question, on the UI thread, and the player's answer; a page that goes away under it is a Cancel */
    private static Answer ask(Activity a, ModKits.Mod mod, ModKits.Kit k, ModPort here, boolean may, String failed) {
        BlockingQueue<Answer> answer = new ArrayBlockingQueue<>(1);
        a.runOnUiThread(() -> {
            if (a.isFinishing() || a.isDestroyed()) { answer.offer(Answer.CANCEL); return; }
            Sheet.Body box = new Sheet.Body(a);
            String size = BuildLogBundle.size(k.size);
            box.text(here != null ? mod.name + " 需要配合其 Mod 套件安装。本设备上已有版本 " + here.version + "。请允许下载以安装最新版本。"
                    : !ModKits.fetches() ? mod.name + " 是为另一版本的游戏制作的，需要其 Mod 套件转换，但本应用已关闭套件下载。请选择套件文件。"
                    : !may ? mod.name + " 是为另一版本的游戏制作的，其 Mod 套件可转换为你的版本，只需下载一次（" + size + "）。"
                    : mod.name + " 的 Mod 套件版本 " + k.version + " 下载失败" + (failed == null ? "。" : "（" + dev.peanuts.ui.Zh.t(failed) + "）。"));
            box.note("套件来自 GitHub 上的 Peanuts Native 发行版，可在设置中再次关闭下载。Mod 本身绝不会被下载。");
            AlertDialog.Builder d = PUi.sheet(a, here != null ? mod.name + " 的 Mod 套件" : may ? "Mod 套件未下载" : mod.name + " 需要其 Mod 套件", box);
            if (ModKits.fetches()) d.setPositiveButton(may ? "重试" : "允许下载", Feel.confirm((x, w) -> answer.offer(may ? Answer.AGAIN : Answer.ALLOW)));
            if (here != null) d.setNegativeButton("使用 " + here.version, (x, w) -> answer.offer(Answer.HERE));
            else {
                d.setNeutralButton("使用套件文件…", (x, w) -> answer.offer(Answer.FILE));
                d.setNegativeButton("取消", (x, w) -> answer.offer(Answer.CANCEL));
            }
            d.setOnDismissListener(x -> answer.offer(here != null ? Answer.HERE : Answer.CANCEL));   // after a button's own answer, which is the first
            d.show();
        });
        try { return answer.take(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return Answer.CANCEL; }
    }

    /** Use a kit file…, and its end: the loop above looks whether the kit is here now */
    private static void file(Activity a) {
        BlockingQueue<Boolean> end = new ArrayBlockingQueue<>(1);
        a.runOnUiThread(() -> KitImportUi.pick(a, null, () -> end.offer(true)));
        try { end.take(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
