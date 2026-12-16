package dev.nxnative.android;
// Settings › Library › Saves folder: the rules DefaultSaves acts on, without Android classes, so SavesFolderJvmTest (peanuts/tests/test_save_folder.py)
// runs them on the JVM with SaveStore, SaveMigrate and UserSaveDirs: which save a game plays, when the folder is out of reach, and the checked copy.

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * One folder that holds every game's save (issue #1270): {@code <saves folder>/<TITLE ID>}, its device save ({@code _device}) and other users' saves
 * ({@code _user_<uid>}) beside it. A copy into it never goes over a save and never deletes the one it came from; a folder that is out of reach is said, never
 * replaced by the app's older copy or a new empty save.
 */
final class SavesFolder {
    private SavesFolder() {}

    private static final Pattern TITLE_ID = Pattern.compile("[0-9A-Fa-f]{16}");
    static final String STAGING = ".copying";

    /**
     * Which of the two plays (AppStorage.save): the saves folder's, unless the app's holds a save and the saves folder's holds none, so a save made before the
     * folder was set (or one not copied yet) is never hidden. A game that lives in the saves folder always plays the folder's (a folder that is gone stops the
     * start instead: AppStorage.saveFolderProblem). Any part counts: the main save, its device save, another user's save, or a swap into it that is unfinished
     */
    static File pick(File app, File def, boolean lives) {
        if (def == null || SaveStore.same(def, app)) return app;
        if (lives || holds(def)) return def;
        return holds(app) ? app : def;
    }

    /** Whether a game's save holds anything: its main save, its device save, another user's save, or an unfinished swap */
    static boolean holds(File save) {
        if (SaveMigrate.hasSave(save) || SaveStore.pending(save)) return true;
        for (File u : UserSaveDirs.others(save).values()) if (SaveStore.hasFiles(u)) return true;
        return false;
    }

    /** The title ID a folder in the saves folder belongs to (named the title ID alone), else null; a device or user save beside it is not one */
    static String idOf(String folder) {
        return TITLE_ID.matcher(folder).matches() ? folder.toUpperCase(Locale.ROOT) : null;
    }

    /** A game's folder in a saves folder root: &lt;root&gt;/&lt;TITLE ID&gt; */
    static File folderIn(File root, String id) { return new File(root, id.toUpperCase(Locale.ROOT)); }

    /**
     * Why the saves folder cannot be used now, null when it can (or none is set): the app lacks All files access for a folder outside its own storage, or the
     * folder is gone (an SD card that is out, a folder renamed or moved). One sentence for a game's start, the launcher's card, Turn off and Pick another
     */
    static String unreachable(String root, boolean allFiles, File appRoot) {
        if (root == null || root.isEmpty()) return null;
        File r = new File(root);
        if (!allFiles && !SaveStore.inside(r, appRoot))
            return "存档文件夹 " + root + " 需要“所有文件访问权限”，应用当前没有该权限。请在 设置 › 资料库 › 允许文件访问 中重新授予。";
        if (!r.isDirectory())
            return "无法访问存档文件夹 " + root + "：SD 卡是否已取出，或文件夹被重命名/移动？请将其放回原位。"
                    + "如果确实已永久丢失，可在 设置 › 资料库 › 存档文件夹 › 关闭 中选择处理方式。";
        return null;
    }

    /** Why a game that lives in the saves folder cannot play: its folder there is gone. Null when it is there, or the game does not live there (name: read only then) */
    static String gameGone(File root, String id, boolean lives, Supplier<String> name) {
        if (!lives) return null;
        File d = folderIn(root, id);
        if (d.isDirectory()) return null;
        return "存档文件夹 " + root + " 中的文件夹 " + d.getName() + " 不见了，而 " + name.get() + " 之前从那里读取存档。"
                + "是否被移动、删除或被同步应用移除？请将其放回原位。";
    }

    /** One part into place through a staging folder beside it; a part with no file is skipped, and so is a target part that holds a file already */
    static void copyPart(File from, File to) throws IOException {
        if (!SaveStore.hasFiles(from) || SaveStore.hasFiles(to)) return;
        File parent = to.getAbsoluteFile().getParentFile();
        if (parent == null || !parent.isDirectory() && !parent.mkdirs()) throw new IOException("无法创建 " + parent);
        File stage = new File(parent, "." + to.getName() + STAGING);
        SaveStore.deleteTree(stage);   // this copy's own staging folder, left by one that stopped
        long[] want = new long[2], got = new long[2];
        copyTree(from, stage, want);
        count(stage, got);
        if (want[0] != got[0] || want[1] != got[1]) throw new IOException("复制 " + from + " 的结果与原件不一致（" + got[0] + " / " + want[0] + " 个文件）");
        String diff = SaveStore.scan(from).diff(SaveStore.scan(stage));   // every file's SHA-256 as well, as a backup is checked: a short read keeps the size of nothing
        if (diff != null) throw new IOException("复制 " + from + " 的结果与原件不一致（" + diff + "）");
        if (to.exists() && !deleteEmpty(to)) throw new IOException(to + " 已被占用");
        if (!stage.renameTo(to)) throw new IOException("无法将 " + stage + " 重命名为 " + to);
    }

    /** Copies a tree, counting files and bytes; no attributes (FUSE /sdcard has no xattrs), but each file keeps its time (shown in the question: DefaultSaves.ask) */
    private static void copyTree(File from, File to, long[] n) throws IOException {
        if (Files.isSymbolicLink(from.toPath())) return;
        if (from.isDirectory()) {
            if (!to.isDirectory() && !to.mkdirs()) throw new IOException("无法创建 " + to);
            File[] l = from.listFiles();
            if (l != null) for (File f : l) copyTree(f, new File(to, f.getName()), n);
        } else {
            Files.copy(from.toPath(), to.toPath());
            to.setLastModified(from.lastModified());   // a filesystem that refuses keeps the copy's time
            n[0]++; n[1] += from.length();
        }
    }

    private static void count(File d, long[] n) {
        File[] l = d.listFiles();
        if (l == null) return;
        for (File f : l) { if (f.isDirectory()) count(f, n); else { n[0]++; n[1] += f.length(); } }
    }

    /** Removes a tree of empty folders; false when a file is anywhere in it (then nothing more is removed) */
    private static boolean deleteEmpty(File d) {
        if (!d.isDirectory()) return false;
        File[] l = d.listFiles();
        if (l != null) for (File f : l) if (!deleteEmpty(f)) return false;
        return d.delete();
    }
}
