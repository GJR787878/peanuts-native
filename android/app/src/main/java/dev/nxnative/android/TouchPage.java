package dev.nxnative.android;

import dev.peanuts.ui.Zh;   // PEANUTS: Chinese table (assets/zh.tsv)

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.peanuts.touch.Colors;
import dev.peanuts.touch.ControllerSettings;
import dev.peanuts.touch.ControlsDoc;
import dev.peanuts.touch.GameLayouts;
import dev.peanuts.touch.Pnc;
import dev.peanuts.touch.SkinZip;
import dev.peanuts.ui.Icons;
import dev.peanuts.ui.PUi;

/**
 * Settings › Controls › On-screen controller, for all games: a preview of the layout a game gets on this screen (TouchControls.withoutHost, laid out for the
 * game's landscape window and drawn smaller; a touch lights the control), then the rows. Layout: Edit layout (TouchEditor, the editor without a game: the
 * layout for all games), Games with their own layout (each one's pref "layout@<title ID>", GameLayouts; opening one resets it), Buttons shown, and the
 * editor's Snap to grid and Grid size. Share: Export and Import of the layout for all games (a .pnc file, or a RetroArch overlay). Show: Auto / On / Off and
 * the show / hide button. Look: Size, Opacity, Fit to screen, Spacing and offset (for landscape and portrait), Colors (TouchColors) and Skin (TouchSkins). Feel: Vibrate on
 * press, the sticks. Every row is kept at once in the touch_controls prefs, for every game (commit: a game's process reads them); the defaults are
 * ControllerSettings'. The in-game quick menu keeps Show, Opacity, Size and Edit layout (TouchControls.controlRows).
 */
public final class TouchPage extends Activity {
    private static final int SLIDER_STEP = 5;
    private static final int EXPORT = 1, IMPORT = 2, BACKDROP = 3;
    private PUi.Setting backdropRow;
    private static final String[][] SHIFT_WORDS = {{"水平间距", "更近", "更远"}, {"垂直间距", "更近", "更远"},
            {"水平偏移", "向左", "向右"}, {"垂直偏移", "向上", "向下"}};

    private TouchControls preview;
    private PUi.Setting shownRow, gamesRow, colorsRow, skinRow;
    private String titleId;   // one game's page (its game page's Controls): its own settings, else null for every game
    private final java.util.List<Runnable> sliders = new java.util.ArrayList<>();   // each slider reads its pref again (back on the page, after Import)

    static void open(Activity a) { a.startActivity(new Intent(a, TouchPage.class)); }
    /** The page for one game: what is set here is that game's own (pref "<key>@<title ID>"); what is not stays as for every game */
    static void open(Activity a, String titleId, String name) { a.startActivity(new Intent(a, TouchPage.class).putExtra("title_id", titleId).putExtra("name", name)); }

    private SharedPreferences prefs() { return Prefs.open(this, "touch_controls"); }

    /** The game page's On-screen controller row: whether the game has settings or a layout of its own */
    static String gameLabel(Activity a, String titleId) {
        java.util.Map<String, ?> all = Prefs.open(a, "touch_controls").getAll();
        boolean settings = !ControllerSettings.owned(all.keySet(), titleId).isEmpty(), layout = all.containsKey(GameLayouts.key(titleId));
        return settings && layout ? "独立设置和布局" : settings ? "独立设置" : layout ? "独立布局" : "与所有游戏相同";
    }
    /** Where a row writes: the game's own pref on a game's page, else every game's */
    private String k(String key) { return ControllerSettings.gameKey(key, titleId); }
    /** Where a row reads: the game's own pref when it has one, else every game's */
    private String r(String key) { return ControllerSettings.own(prefs().getAll().keySet(), key, titleId); }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(PUi.col(this, R.color.bn_bg));
        frame.addView(new BananaBackgroundView(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);
        LinearLayout content = PUi.page(this, frame, 900);
        titleId = getIntent().getStringExtra("title_id");
        String name = getIntent().getStringExtra("name");
        content.addView(titleId == null ? PUi.header(this, PUi.back(this, v -> finish()), "屏幕触控", "适用于所有游戏", null)
                : PUi.header(this, PUi.back(this, v -> finish()), "屏幕触控", name != null ? name + "：独立设置" : "此游戏的独立设置", null));
        preview = TouchControls.withoutHost(this);
        if (titleId != null) preview.setGame(titleId);
        preview.onLaidOut = () -> preview.post(() -> shownRow.value(ControllerSettings.shownLabel(preview.laidOut())));   // after the layout pass it runs in
        preview.onTap = () -> { if (!oldLayoutWaits()) TouchEditor.open(this, titleId); };   // full screen: edit, or Try the controls there
        View box = previewBox(this, preview);
        PUi.add(content, box, 8, (LinearLayout.LayoutParams) box.getLayoutParams());   // its own params: centred
        PUi.add(content, PUi.small(this, "点击预览可编辑并全屏试用触控。"), 6);

        LinearLayout layout = card(content, "布局");
        layout.addView(row("touch-controls", "编辑布局", titleId == null ? "适用于所有游戏。单个游戏的独立布局可在其游戏页面或游戏内编辑。" : "此游戏的独立布局。首次修改会从所有游戏的布局开始。",
                v -> { if (!oldLayoutWaits()) TouchEditor.open(this, titleId); }).chevron(this).view);
        if (titleId == null) {
            gamesRow = row("game", "拥有独立布局的游戏", null, v -> games()).chevron(this);
            layout.addView(gamesRow.view);
        }
        shownRow = row("buttons", "显示的按键", null, v -> { if (!oldLayoutWaits()) preview.buttons(() -> {}); }).chevron(this);
        layout.addView(shownRow.view);
        if (titleId == null) {   // the editor's grid, for every game
            layout.addView(toggle("view-covers", "对齐网格", "移动控件时会落在网格上", "grid", ControllerSettings.GRID).view);
            PUi.Setting grid = row("display", "网格大小", prefs().getInt("grid_size", ControllerSettings.GRID_DP) + " dp", null).chevron(this);
            grid.view.setOnClickListener(v -> {
                int[] sizes = ControllerSettings.GRID_SIZES;
                String[] names = new String[sizes.length];
                int at = 0, now = prefs().getInt("grid_size", ControllerSettings.GRID_DP);
                for (int k = 0; k < sizes.length; k++) { names[k] = sizes[k] + " dp"; if (sizes[k] == now) at = k; }
                new dev.peanuts.ui.Sheet(this).setTitle("网格大小").setSingleChoiceItems(names, at, (d, w) -> {
                    prefs().edit().putInt("grid_size", sizes[w]).commit();
                    grid.value(names[w]);
                    d.dismiss();
                }).setNegativeButton("Cancel", null).show();
            });
            layout.addView(grid.view);
            backdropRow = row("picture", "编辑器背景", backdropLabel(), v -> backdrop()).chevron(this);   // under the editor and the preview
            layout.addView(backdropRow.view);

            LinearLayout share = card(content, "分享");   // the file holds everything of the controller (Pnc)
            share.addView(row("share", "导出布局", "将所有游戏和各游戏的布局、颜色、设置及使用中的皮肤导出为 .pnc 文件", v -> startActivityForResult(
                    new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream")   // not JSON: the name keeps .pnc
                            .putExtra(Intent.EXTRA_TITLE, TouchColors.layout(this).name + ".pnc"), EXPORT)).view);
            share.addView(row("download", "导入布局", ".pnc 文件、ARMSX2 配置或皮肤、RetroArch 覆盖层或皮肤（.zip）；可同时选择配置及其皮肤", v -> startActivityForResult(
                    new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), IMPORT)).view);
        }

        LinearLayout show = card(content, "显示");
        PUi.Setting mode = row("eye", "显示", modeLabel(TouchControls.mode(this, titleId)), null).chevron(this);
        mode.view.setOnClickListener(v -> new dev.peanuts.ui.Sheet(this).setTitle(Zh.t("Show"))
                .setSingleChoiceItems(TouchControls.MODE_NAMES, TouchControls.mode(this, titleId), (d, w) -> { prefs().edit().putInt(k("mode"), w).commit(); mode.value(modeLabel(w)); d.dismiss(); })
                .setNegativeButton("Cancel", null).show());
        show.addView(mode.view);
        PUi.Setting after = row("clock", "无触控后隐藏", afterLabel(prefs().getInt(r("hide_after"), ControllerSettings.HIDE_AFTER)), null).chevron(this);
        after.view.setOnClickListener(v -> {
            int[] secs = dev.peanuts.touch.AutoHide.AFTER;
            String[] names = new String[secs.length];
            int at = 0, now = prefs().getInt(r("hide_after"), ControllerSettings.HIDE_AFTER);
            for (int k = 0; k < secs.length; k++) { names[k] = secs[k] == 0 ? "关闭" : secs[k] + " 秒"; if (secs[k] == now) at = k; }
            new dev.peanuts.ui.Sheet(this).setTitle("无触控后隐藏").setSingleChoiceItems(names, at, (d, w) -> {
                prefs().edit().putInt(k("hide_after"), secs[w]).commit();
                after.value(afterLabel(secs[w]));
                d.dismiss();
            }).setNegativeButton("Cancel", null).show();
        });
        show.addView(after.view);
        PUi.Setting button = toggle("eye", "显示 / 隐藏按钮", "顶部中央用于隐藏触控的小按钮", "button", ControllerSettings.BUTTON);
        button.toggle.setOnCheckedChangeListener((b, on) -> { prefs().edit().putBoolean(k("button"), on).commit(); Icons.tile(tile(button), on ? "eye" : "eye-off"); preview.reload(); });
        Icons.tile(tile(button), button.toggle.isChecked() ? "eye" : "eye-off");
        show.addView(button.view);

        LinearLayout look = card(content, "外观");
        look.addView(slider("scale", "大小", "scale", ControllerSettings.SIZE, 60, 150));
        look.addView(slider("layers", "不透明度", "opacity", ControllerSettings.OPACITY, 10, 100));
        look.addView(toggle("aspect", "适应屏幕", "在较矮的屏幕上缩小控件", "fit", ControllerSettings.FIT).view);
        if (titleId == null) {   // the spacing and the colours are for every game
            look.addView(row("aim", "间距与偏移", "横屏和竖屏", v -> spacing()).chevron(this).view);
            colorsRow = row("prism", "颜色", null, v -> TouchColors.open(this)).chevron(this);
            look.addView(colorsRow.view);
        }
        skinRow = row("picture", "皮肤", null, v -> TouchSkins.open(this, titleId, name)).chevron(this);   // for all games, or this game's own
        look.addView(skinRow.view);

        LinearLayout feel = card(content, "手感");
        feel.addView(toggle("haptics", "按下时振动", null, "haptics", ControllerSettings.HAPTICS).view);
        feel.addView(toggle("beside", "按键旁触控", "传递到游戏的触摸屏", "beside", ControllerSettings.BESIDE).view);
        feel.addView(stickRow(false));
        feel.addView(stickRow(true));
        feel.addView(slider("motion", "滑动灵敏度", "swipe", ControllerSettings.SWIPE, 25, 300));

        if (titleId != null) {   // a game's page: its own settings go, every game's stay
            LinearLayout reset = card(content, "此游戏");
            reset.addView(row("undo", "使用所有游戏的设置", "移除此游戏在此处的独立设置；独立布局会保留", v -> PUi.confirmDanger(this, "使用所有游戏的设置？",
                    "此游戏在本页的所有独立设置会被移除，并重新使用所有游戏的设置。其独立布局会保留（编辑布局 > 重置）。", "使用", () -> {
                        SharedPreferences.Editor e = prefs().edit();
                        for (String own : ControllerSettings.owned(prefs().getAll().keySet(), titleId)) e.remove(own);
                        e.commit();
                        recreate();
                    })).chevron(this).view);
            PadFocus.watch(getWindow());
            return;
        }

        LinearLayout reset = card(content, "重置");
        reset.addView(row("undo", "重置触控设置", "大小、不透明度、适应屏幕、振动和间距恢复默认；布局会保留", v -> PUi.confirmDanger(this, "重置触控设置？",
                "所有游戏的大小、不透明度、适应屏幕、按下时振动、间距与偏移都会恢复默认设置。布局、显示方式和网格会保留。", "重置", this::resetSettings)).chevron(this).view);
        PadFocus.watch(getWindow());
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
        String msg = getIntent().getStringExtra("import_toast");
        if (msg != null) {
            getIntent().removeExtra("import_toast");
            getWindow().getDecorView().post(() -> {
                if (!isDestroyed() && !isFinishing()) dev.peanuts.ui.Toasts.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show();
            });
        }
    }

    /** What may have changed since the rows were built (the editor, Colors, a game's quick menu, Import): read again */
    private void refresh() {
        preview.reload();
        preview.setBackdrop(EditorBackdrop.load(this, titleId));   // a game played since may have left a newer frame
        if (backdropRow != null) backdropRow.value(backdropLabel());
        if (gamesRow != null) gamesRow.value(gamesLabel(GameLayouts.games(prefs().getAll()).size()));   // a game may have made its own since
        if (colorsRow != null) colorsRow.value(Colors.name(TouchColors.look(this)));
        skinRow.value(TouchSkins.label(this, titleId));
        for (Runnable s : sliders) s.run();
    }

    /** Left stick / Right stick: Fixed, Floating, Hidden (and Swipe for the right one), for every game; the line under it says what the mode does */
    private View stickRow(boolean right) {
        int count = right ? 4 : 3;
        String[] names = java.util.Arrays.copyOf(TouchControls.STICK_NAMES, count);
        PUi.Setting row = row("controller", right ? "右摇杆" : "左摇杆", null, null).chevron(this);
        Runnable value = () -> row.value(stickLabel(StickFloat.mode(stickNow(right))));
        value.run();
        row.view.setOnClickListener(v -> new dev.peanuts.ui.Sheet(this).setTitle(right ? "右摇杆" : "左摇杆")
                .setSingleChoiceItems(names, StickFloat.mode(stickNow(right)), (d, w) -> {
                    if (titleId == null) TouchControls.stickMode(this, right, StickFloat.MODES[w]);
                    else prefs().edit().putString(k(right ? "stick_r" : "stick_l"), StickFloat.MODES[w]).commit();   // a game's own: over any layout's mode
                    value.run(); preview.reload(); d.dismiss();
                })
                .setNegativeButton("Cancel", null).show());
        return row.view;
    }

    /** A stick's mode as this page shows it: the game's own, else every game's */
    private String stickNow(boolean right) {
        String own = titleId == null ? null : prefs().getString(k(right ? "stick_r" : "stick_l"), null);
        return own != null ? own : TouchControls.stickMode(this, right);
    }

    /** A stick mode's value: what it does */
    private static String stickLabel(int m) {
        return m == StickFloat.FLOATING ? "浮动：跟随附近的拇指出现" : m == StickFloat.HIDDEN ? "隐藏：所在半屏任意位置，画在拇指下方"
                : m == StickFloat.SWIPE ? "滑动：在该半屏滑动即可转动视角" : "固定：保持在绘制位置";
    }

    /** Games with their own layout's value: how many */
    private static String gamesLabel(int n) { return n == 0 ? "无" : n == 1 ? "1 个游戏" : n + " 个游戏"; }

    /** Games with their own layout: each by name; open one to reset it, so it uses the layout for all games again */
    private void games() {
        java.util.List<String> ids = new java.util.ArrayList<>(GameLayouts.games(prefs().getAll()));
        if (ids.isEmpty()) {
            new dev.peanuts.ui.Sheet(this).setTitle("拥有独立布局的游戏")
                    .setMessage("暂无。在游戏内，“编辑布局”会先修改该游戏的独立布局。").setPositiveButton("确定", null).show();
            return;
        }
        String[] names = new String[ids.size()];
        for (int k = 0; k < names.length; k++) names[k] = dev.peanuts.build.BuildLogShare.gameName(this, ids.get(k));
        new dev.peanuts.ui.Sheet(this).setTitle("拥有独立布局的游戏")
                .setItems(names, (d, k) -> Ui.confirmDanger(this, "重置 " + names[k] + " 的布局？", "它将重新使用所有游戏的布局。", "重置", () -> {
                    prefs().edit().remove(GameLayouts.key(ids.get(k))).commit();   // only that game's own layout
                    gamesRow.value(gamesLabel(GameLayouts.games(prefs().getAll()).size()));
                }))
                .setNegativeButton("关闭", null).show();
    }

    /** Reset the controls: the Look and Feel rows back to ControllerSettings' defaults (their prefs removed), the layout untouched; the page is built again to show them */
    private void resetSettings() {
        SharedPreferences.Editor e = prefs().edit().remove("scale").remove("opacity").remove("fit").remove("haptics");
        for (String shift : ControllerSettings.SHIFTS) e.remove(ControllerSettings.shiftKey(shift, true)).remove(ControllerSettings.shiftKey(shift, false));
        e.commit();
        recreate();
    }

    /** A layout moved in groups by an earlier version moves over in the first game, where the picture's place is known: editing here would keep it for a guessed picture */
    private boolean oldLayoutWaits() {
        if (!preview.legacyPending()) return false;
        new dev.peanuts.ui.Sheet(this).setTitle("请先启动一次游戏")
                .setMessage("旧版本中移动过的控件会在游戏首次运行时迁移到新布局，因为只有那时才能确定画面的位置。请在之后编辑布局。")
                .setPositiveButton("确定", null).show();
        return true;
    }

    /** Hide after no touch's value */
    private static String afterLabel(int s) { return s <= 0 ? "关闭" : s + " 秒后隐藏。点击屏幕即可重新显示"; }

    /** Show's value: what each choice does */
    private static String modeLabel(int m) {
        return m == TouchControls.MODE_AUTO ? "自动：使用手柄时隐藏，断开后恢复"
                : m == TouchControls.MODE_ON ? "开启：使用手柄时也显示" : "关闭：从不显示";
    }

    /** The preview: the controls laid out for the game's window in landscape (so for the layout a game gets), drawn smaller, at most 480 dp wide */
    static View previewBox(Activity a, TouchControls preview) {
        android.graphics.Rect b = a.getWindowManager().getMaximumWindowMetrics().getBounds();
        int gameW = Math.max(b.width(), b.height()), gameH = Math.min(b.width(), b.height());
        preview.setPivotX(0);
        preview.setPivotY(0);
        FrameLayout box = new FrameLayout(a) {
            @Override protected void onMeasure(int ws, int hs) {
                int w = Math.min(MeasureSpec.getSize(ws), PUi.dp(getContext(), 480));
                float s = w / (float) gameW;
                preview.setScaleX(s);
                preview.setScaleY(s);
                super.onMeasure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(Math.round(gameH * s), MeasureSpec.EXACTLY));
            }
        };
        box.setContentDescription("屏幕触控预览");
        box.setBackground(PUi.round(Color.BLACK, PUi.dp(a, 12), 0, 0));
        box.setClipToOutline(true);
        box.addView(preview, new FrameLayout.LayoutParams(gameW, gameH));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        box.setLayoutParams(lp);
        return box;
    }

    // ---- Rows ----
    private LinearLayout card(LinearLayout content, String label) { return card(this, content, label); }
    static LinearLayout card(Activity a, LinearLayout content, String label) {
        PUi.add(content, PUi.section(a, label), PUi.SECTION_GAP);
        return PUi.add(content, PUi.listCard(a), 8);
    }

    private static TextView tile(PUi.Setting s) { return (TextView) s.view.getChildAt(0); }

    /** A row with its Peanuts icon, its title and the line under it */
    private PUi.Setting row(String icon, String title, String line, View.OnClickListener l) { return row(this, icon, title, line, l); }
    static PUi.Setting row(Activity a, String icon, String title, String line, View.OnClickListener l) {
        PUi.Setting s = new PUi.Setting(a, "", title, l).value(line);
        Icons.tile(tile(s), icon);
        return s;
    }

    /** A row with a switch, kept in the pref key at once; the whole row flips it */
    private PUi.Setting toggle(String icon, String title, String line, String key, boolean dflt) {
        PUi.Setting s = row(icon, title, line, null);
        s.toggle(this, prefs().getBoolean(r(key), dflt), (b, on) -> { prefs().edit().putBoolean(k(key), on).commit(); preview.reload(); });
        s.view.setOnClickListener(v -> s.toggle.toggle());
        return s;
    }

    /** A row with a slider under it, lo to hi % in steps of 5, kept in the float pref key at once (a fraction) */
    private View slider(String icon, String title, String key, float dflt, int lo, int hi) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        PUi.Setting s = row(icon, title, null, null);
        s.view.setClickable(false);
        s.view.setFocusable(false);
        SeekBar sb = new SeekBar(this);
        sb.setMax((hi - lo) / SLIDER_STEP);
        sb.setProgress(Math.round((prefs().getFloat(r(key), dflt) * 100 - lo) / SLIDER_STEP));
        sb.setContentDescription(dev.peanuts.ui.Zh.t(title));
        Runnable value = () -> s.value((lo + sb.getProgress() * SLIDER_STEP) + " %");
        value.run();
        sliders.add(() -> sb.setProgress(Math.round((prefs().getFloat(r(key), dflt) * 100 - lo) / SLIDER_STEP)));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean user) {
                value.run();
                if (!user) return;
                prefs().edit().putFloat(k(key), (lo + v * SLIDER_STEP) / 100f).commit();
                preview.reload();
            }
            @Override public void onStartTrackingTouch(SeekBar b) {}
            @Override public void onStopTrackingTouch(SeekBar b) {}
        });
        box.addView(s.view);
        int p = PUi.dp(this, 8);
        sb.setPadding(sb.getPaddingLeft() + p, sb.getPaddingTop(), sb.getPaddingRight() + p, sb.getPaddingBottom() + p);
        box.addView(sb);
        return box;
    }

    // ---- Editor background (EditorBackdrop): the last game played, a picture of your own, or none ----
    private String backdropLabel() { return EditorBackdrop.NAMES[java.util.Arrays.asList(EditorBackdrop.MODES).indexOf(EditorBackdrop.mode(this))]; }

    private void backdrop() {
        int at = java.util.Arrays.asList(EditorBackdrop.MODES).indexOf(EditorBackdrop.mode(this));
        new dev.peanuts.ui.Sheet(this).setTitle("编辑器背景")
                .setMessage("布局编辑器和预览中显示在游戏画面位置的内容。离开游戏时，游戏最后一帧会保留在你的手机上。")
                .setSingleChoiceItems(EditorBackdrop.NAMES, at, (d, k) -> {
                    d.dismiss();
                    if (EditorBackdrop.OWN.equals(EditorBackdrop.MODES[k]))
                        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), BACKDROP);
                    else { prefs().edit().putString(EditorBackdrop.PREF, EditorBackdrop.MODES[k]).commit(); refresh(); }
                }).setNegativeButton("Cancel", null).show();
    }

    private void ownBackdrop(Uri uri) {
        new Thread(() -> {   // decoded and written off the page's thread
            boolean ok = EditorBackdrop.own(this, uri);
            runOnUiThread(() -> {
                if (isFinishing()) return;
                if (ok) { prefs().edit().putString(EditorBackdrop.PREF, EditorBackdrop.OWN).commit(); refresh(); }
                else new dev.peanuts.ui.Sheet(this).setTitle("不是图片").setMessage("未做任何更改。请选择一张图片，例如截图。").setPositiveButton("确定", null).show();
            });
        }, "backdrop").start();
    }

    // ---- The file: the layout for all games, its colors, size and opacity ----
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        if (req == EXPORT && data.getData() != null) export(data.getData());
        if (req == BACKDROP && data.getData() != null) { ownBackdrop(data.getData()); return; }
        if (req != IMPORT) return;
        List<Uri> uris = new ArrayList<>();
        if (data.getClipData() != null) for (int k = 0; k < data.getClipData().getItemCount(); k++) uris.add(data.getClipData().getItemAt(k).getUri());
        else if (data.getData() != null) uris.add(data.getData());
        if (!uris.isEmpty()) importFrom(uris);
    }

    /** Export: always our format (.pnc, Pnc): the layouts for all games and each game, the colors, the settings and the skins in use */
    private void export(Uri uri) {
        ControlsDoc all = TouchColors.layout(this);
        Map<String, ?> p = new LinkedHashMap<>(prefs().getAll());
        new Thread(() -> {   // the skins' pictures are read and written: not on the page's thread
            boolean ok = false;
            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                if (out == null) throw new IOException("no stream");
                Pnc.write(Pnc.collect(all, p, Skins.root(this), new File(EditorBackdrop.dir(this), "own.jpg")), out);   // with the editor's own background
                ok = true;
            } catch (IOException | SecurityException | IllegalArgumentException e) {
                android.util.Log.w("nxnative", "on-screen controls: export failed: " + e);
            }
            boolean done = ok;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                if (done) dev.peanuts.ui.Toasts.makeText(this, "已导出布局、颜色和皮肤", android.widget.Toast.LENGTH_SHORT).show();   // the theme's note, as every screen
                else failed("文件未写入", "触控设置保持不变。请另选位置后重试。");
            });
        }, "controls-export").start();
    }

    /** Import: the picked files (Pnc.read) and their skins are read and checked before anything is kept; nothing changes when that fails, then a question */
    private void importFrom(List<Uri> uris) {
        String screen = preview.screen();
        float[] wh = preview.sizeInUnits();
        File root = Skins.root(this);
        new Thread(() -> {   // up to 64 MB a file, skins unpacked to check them: not on the page's thread
            Pnc.Bundle b = null;
            Map<String, SkinZip.Skin> skins = new LinkedHashMap<>();
            String why = null;
            try {
                List<Pnc.Input> in = new ArrayList<>();
                for (Uri u : uris) {
                    byte[] f = bytes(u);
                    if (f == null) {   // over Pnc.MAX_FILE: only an ARMSX2 backup (save states and all) is read, streamed for its touch profiles
                        try (InputStream s = getContentResolver().openInputStream(u)) { f = s == null ? null : Pnc.armsx2Backup(s); }
                        if (f == null) throw new IllegalArgumentException("它超过 " + (Pnc.MAX_FILE >> 20) + " MB，不是屏幕触控配置文件。");
                    }
                    in.add(new Pnc.Input(fileName(u), f));
                }
                b = Pnc.read(in, screen, wh[0], wh[1]);
                room(root, b);
                for (Map.Entry<String, Map<String, byte[]>> s : b.skins.entrySet()) {
                    SkinZip.Skin k = skin(root, s.getKey(), s.getValue());   // checked as the skin page checks one, then thrown away until the answer
                    SkinZip.discard(root);
                    skins.put(s.getKey(), k);
                    if (!k.unused.isEmpty()) b.left.add(k.name + " 的 " + String.join("、", k.unused));
                }
            } catch (IllegalArgumentException e) {
                why = e.getMessage();
            } catch (IOException | SecurityException e) {
                android.util.Log.w("nxnative", "on-screen controls: import failed: " + e);
                why = "无法读取。";
            }
            SkinZip.discard(root);
            Pnc.Bundle got = b;
            String w = why;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                if (w != null) failed("文件未导入", w + " 未做任何更改。");
                else ask(got, skins);
            });
        }, "controls-import").start();
    }

    /** A skin of a bundle unpacked into the skins' .installing and checked (SkinZip, Skins.check); throws IllegalArgumentException with the reason */
    private static SkinZip.Skin skin(File root, String key, Map<String, byte[]> files) throws IOException {
        try {
            SkinZip.Skin s = SkinZip.unpack(new ByteArrayInputStream(Pnc.skinZip(files)), root, key);
            Skins.check(new File(root, SkinZip.INSTALLING), s);
            return s;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("无法使用皮肤 " + key + "：" + e.getMessage());
        }
    }

    /** What the import changes, asked before it is kept */
    private void ask(Pnc.Bundle b, Map<String, SkinZip.Skin> skins) {
        File root = Skins.root(this);
        String from = b.source.get("from"), title, yes = "使用";
        StringBuilder m = new StringBuilder();
        if (b.whole) {
            title = "替换你的布局和颜色？";
            yes = "替换";
            java.util.Set<String> games = new java.util.TreeSet<>(b.games.keySet());
            games.addAll(b.gameSettings.keySet());
            m.append("所有游戏的布局、颜色和设置将改为文件中的内容");
            if (!games.isEmpty()) m.append(games.size() == 1 ? "，其中一个游戏的独立布局和设置也会被替换" : "，" + games.size() + " 个游戏的独立布局和设置也会被替换");
            m.append("。其他游戏保留各自设置。");
        } else if (b.layout != null && !b.screensOnly) {   // version 1
            title = "替换你的布局和颜色？";
            yes = "替换";
            m.append("所有游戏的布局和颜色将改为文件中的内容。拥有独立布局的游戏会保留自己的布局。");
        } else if (b.layout != null) {
            boolean ra = "RetroArch".equals(from);
            title = ra ? "使用 RetroArch 布局？" : "使用 " + from + " 配置？";
            m.append("此屏幕上所有游戏的布局将改为").append(ra ? "覆盖层的 " : "配置的 ").append(b.taken)
                    .append(" 个按键；它没有的按键会被隐藏。颜色、其他屏幕和拥有独立布局的游戏保持不变。");
        } else {
            title = skins.size() == 1 ? "使用皮肤 " + skins.values().iterator().next().name + "？" : "使用这些皮肤？";
            m.append("它们会保存在本设备上并用于所有游戏。");
        }
        List<String> names = new ArrayList<>();
        for (SkinZip.Skin s : skins.values()) names.add(s.name);
        if (b.layout != null && !skins.isEmpty()) m.append(b.whole ? " 附带的皮肤：" + String.join("、", names) + "。" : " 其皮肤 " + String.join("、", names) + " 会保存在本设备上并用于所有游戏。");
        for (SkinZip.Skin s : skins.values()) {
            SkinZip.Skin old = SkinZip.installed(root, s.folder) ? SkinZip.load(root, s.folder) : null;
            if (old != null) m.append(" 本设备上的皮肤 ").append(old.name).append(" 将被替换。");
        }
        List<String> designs = Pnc.replacedDesigns(b, prefs().getAll());
        if (!designs.isEmpty()) m.append(designs.size() == 1 ? " 你的设计 " + designs.get(0) + " 将被文件中的设计替换。" : " 你的设计 " + String.join("、", designs) + " 将被文件中的设计替换。");
        if (!b.left.isEmpty()) m.append(" 因此处没有对应位置而略过：").append(String.join("、", b.left)).append("。");
        if (b.revision > Pnc.REVISION) m.append(" 由更新版本的 Peanuts 创建：此版本未使用的内容会保留，并可在导出时一并导出。");
        Ui.confirmDanger(this, title, m.toString(), yes, () -> keep(b));
    }

    /** The answer was yes: the skins installed, then the prefs written in one go */
    private void keep(Pnc.Bundle b) {
        File root = Skins.root(this);
        ControlsDoc all = TouchColors.layout(this);
        Map<String, ?> now = new LinkedHashMap<>(prefs().getAll());
        new Thread(() -> {
            Map<String, String> folders = new LinkedHashMap<>();
            String why = null;
            try {
                room(root, b);
                for (Map.Entry<String, Map<String, byte[]>> s : b.skins.entrySet()) {
                    SkinZip.Skin k = skin(root, s.getKey(), s.getValue());
                    SkinZip.commit(root, k);
                    folders.put(s.getKey(), k.folder);
                }
                Map<String, Object> edits = Pnc.edits(b, now, all, folders);
                if (b.backdrop != null && !EditorBackdrop.own(this, b.backdrop) && EditorBackdrop.OWN.equals(edits.get(EditorBackdrop.PREF)))
                    edits.put(EditorBackdrop.PREF, EditorBackdrop.GAME);   // its picture did not decode: the last game played instead
                SharedPreferences.Editor e = prefs().edit();
                for (Map.Entry<String, Object> x : edits.entrySet()) {
                    Object v = x.getValue();
                    if (v == null) e.remove(x.getKey());
                    else if (v instanceof Float) e.putFloat(x.getKey(), (Float) v);
                    else if (v instanceof Integer) e.putInt(x.getKey(), (Integer) v);
                    else if (v instanceof Boolean) e.putBoolean(x.getKey(), (Boolean) v);
                    else e.putString(x.getKey(), String.valueOf(v));
                }
                e.commit();
            } catch (IllegalArgumentException | IOException e) {
                android.util.Log.w("nxnative", "on-screen controls: import not kept: " + e);
                SkinZip.discard(root);
                why = e.getMessage();
            }
            String w = why;
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) return;
                if (w != null) { failed("文件未导入", "无法保存在本设备上（" + w + "）。"); return; }
                getIntent().putExtra("import_toast", b.layout == null ? "皮肤已导入并启用" : "布局已导入");
                recreate();
            });
        }, "controls-import").start();
    }

    /** A picked file's bytes, null when it is larger than Pnc.MAX_FILE */
    private byte[] bytes(Uri u) throws IOException {
        try (InputStream in = getContentResolver().openInputStream(u)) {
            if (in == null) throw new IOException("no stream");
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] b = new byte[65536];
            for (int k; (k = in.read(b)) > 0; ) {
                buf.write(b, 0, k);
                if (buf.size() > Pnc.MAX_FILE) return null;
            }
            return buf.toByteArray();
        }
    }

    /** The skins of a bundle fit on the device: twice their size (unpacked to check, then kept) and 64 MB to spare; else IllegalArgumentException */
    private static void room(File root, Pnc.Bundle b) {
        long need = 2 * Pnc.skinBytes(b) + (64L << 20), free = (root.isDirectory() ? root : root.getParentFile()).getUsableSpace();
        if (Pnc.skinBytes(b) > 0 && free < need) throw new IllegalArgumentException("没有足够的可用存储空间来保存其皮肤（需要 " + (need >> 20) + " MB）。");
    }

    /** A picked file's name ("" when the picker gives none) */
    private String fileName(Uri u) {
        try (android.database.Cursor c = getContentResolver().query(u, new String[] {android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && c.getString(0) != null) return c.getString(0);
        } catch (RuntimeException e) {
            android.util.Log.w("nxnative", "on-screen controls: no name for the picked file: " + e);
        }
        return "";
    }

    private void failed(String title, String what) { new dev.peanuts.ui.Sheet(this).setTitle(title).setMessage(what).setPositiveButton("确定", null).show(); }

    /** Spacing and offset, for landscape and portrait apart: four sliders of -20 to 20 % of the screen each, kept at once */
    private void spacing() {
        int max = ControllerSettings.SHIFT_MAX;
        String[] steps = new String[2 * max + 1];
        for (int i = -max; i <= max; i++) steps[i + max] = (i > 0 ? "+" : "") + i + " %";
        dev.peanuts.ui.Sheet.Body box = new dev.peanuts.ui.Sheet.Body(this), sliders = new dev.peanuts.ui.Sheet.Body(this);
        boolean[] land = {true};
        Runnable fill = () -> {
            sliders.removeAllViews();
            for (int k = 0; k < ControllerSettings.SHIFTS.length; k++) {
                String key = ControllerSettings.shiftKey(ControllerSettings.SHIFTS[k], land[0]);
                sliders.group(dev.peanuts.ui.Sheet.slider(this, SHIFT_WORDS[k][0], steps, Math.round(prefs().getFloat(key, 0) * 100) + max,
                        SHIFT_WORDS[k][1], SHIFT_WORDS[k][2], i -> { prefs().edit().putFloat(key, (i - max) / 100f).commit(); preview.reload(); }));
            }
        };
        box.group(dev.peanuts.ui.Sheet.tabs(this, new String[] {"横屏", "竖屏"}, 0, i -> { land[0] = i == 0; fill.run(); }));
        box.group(sliders);
        fill.run();
        PUi.sheet(this, "间距与偏移", box).setPositiveButton("完成", null).show();
    }
}
