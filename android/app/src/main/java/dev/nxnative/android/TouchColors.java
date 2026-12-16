package dev.nxnative.android;

import dev.peanuts.ui.Zh;   // PEANUTS: Chinese table (assets/zh.tsv)

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.peanuts.touch.Colors;
import dev.peanuts.touch.ControlsDoc;
import dev.peanuts.touch.GameLayouts;
import dev.peanuts.ui.PUi;

/**
 * Settings › Controls › On-screen controller › Colors: the controls' colours for all games, kept in the layout for all games' look (pref "layout").
 * Presets (Default, Light, App theme, Red and blue, Four colors), your saved designs (pref "designs") and a custom design (a base colour, then each control
 * its own or the base). A preview at the top shows the colours on the layout a game gets. The file (Export, Import) is on the page itself (TouchPage).
 */
public final class TouchColors extends Activity {
    /** The colours a custom design picks from */
    private static final int[] SWATCHES = {0x121213, 0x5A5A63, 0xF4F4F6, 0xFFFFFF, 0xCD2D2D, 0xE63728, 0xF08C14, 0xEBB919,
            0x23964B, 0x2EB88A, 0x0096C8, 0x2D5FCD, 0x6A4BC4, 0xC2378C, 0x8A5A3C, 0x9A6400};

    private TouchControls preview;
    private LinearLayout content, rows;

    static void open(Activity a) { a.startActivity(new Intent(a, TouchColors.class)); }

    private SharedPreferences prefs() { return Prefs.open(this, "touch_controls"); }

    /** The colours in use: the look of the layout for all games (the default when it cannot be read) */
    static ControlsDoc.Look look(Activity a) { return layout(a).look; }

    /** The layout for all games (the default when it cannot be read) */
    static ControlsDoc layout(Activity a) {
        try { return ControlsDoc.read(Prefs.open(a, "touch_controls").getString(GameLayouts.ALL, null)); }
        catch (IllegalArgumentException e) { return new ControlsDoc(); }   // none kept yet, or unreadable (TouchControls logs that): the default
    }

    private int accent() { return getColor(R.color.bn_accent); }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(PUi.col(this, R.color.bn_bg));
        frame.addView(new BananaBackgroundView(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);
        content = PUi.page(this, frame, 900);
        content.addView(PUi.header(this, PUi.back(this, v -> finish()), "颜色", "适用于所有游戏", null));
        preview = TouchControls.withoutHost(this);
        PUi.add(content, TouchPage.previewBox(this, preview), 8);
        PUi.add(content, PUi.small(this, "按下的按键始终显示为白色。"), 6);
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        content.addView(rows);
        fill();
        PadFocus.watch(getWindow());
    }

    /** The rows, built again after each change so every value is current */
    private void fill() {
        rows.removeAllViews();
        ControlsDoc.Look now = look(this);
        LinearLayout presets = TouchPage.card(this, rows, "预设");
        for (int k = 0; k < Colors.PRESETS.length; k++) {
            String p = Colors.PRESETS[k];
            presets.addView(TouchPage.row(this, "prism", Colors.NAMES[k], p.equals(now.preset) && now.base == null && now.colors.isEmpty() ? "使用中" : null,
                    v -> use(Colors.preset(p))).view);
        }

        LinearLayout mine = TouchPage.card(this, rows, "我的设计");
        for (Map.Entry<String, ControlsDoc.Look> e : designs().entrySet())
            mine.addView(TouchPage.row(this, "prism", e.getKey(), null, v -> new dev.peanuts.ui.Sheet(this).setTitle(e.getKey())
                    .setPositiveButton("使用", (d, b) -> use(e.getValue()))
                    .setNeutralButton("删除", (d, b) -> Ui.confirmDanger(this, "删除 " + e.getKey() + "？", "此设计将被删除，当前使用的颜色保持不变。", "删除", () -> {
                        LinkedHashMap<String, ControlsDoc.Look> ds = designs();
                        ds.remove(e.getKey());
                        prefs().edit().putString("designs", Colors.writeDesigns(ds)).commit();
                        fill();
                    }))
                    .setNegativeButton("Cancel", null).show()).chevron(this).view);
        mine.addView(TouchPage.row(this, "add", "保存当前颜色", "保存为自己的设计", v -> saveDesign()).view);

        LinearLayout custom = TouchPage.card(this, rows, "自定义设计");
        custom.addView(TouchPage.row(this, "prism", "基础颜色", now.base != null ? now.base : "各预设自身颜色",
                v -> pick(this, "基础颜色", now.base, "各预设自身颜色", c -> custom(l -> l.base = c))).chevron(this).view);
        for (String id : ControlsDoc.IDS) {
            if (id.equals("home") || id.equals("capture")) continue;   // not drawn yet
            String own = now.colors.get(id);
            custom.addView(TouchPage.row(this, "buttons", name(id), own != null ? own : "基础颜色",
                    v -> pick(this, name(id), own, "使用基础颜色", c -> custom(l -> { if (c == null) l.colors.remove(id); else l.colors.put(id, c); }))).chevron(this).view);
        }

        preview.reload();
    }

    private static String name(String id) {
        switch (id) {
            case "stick_l": return "左摇杆";
            case "stick_r": return "右摇杆";
            case "dpad": return "方向键";
            case "minus": return "−";
            case "plus": return "+";
            default: return id.toUpperCase(java.util.Locale.ROOT);
        }
    }

    private LinkedHashMap<String, ControlsDoc.Look> designs() { return Colors.readDesigns(prefs().getString("designs", null)); }

    /** These colours for every game: into the layout for all games (read again first, so its screens stay; an unreadable one is kept as layout.bak first, as
     *  TouchControls keeps it) */
    private void use(ControlsDoc.Look look) {
        String kept = prefs().getString(GameLayouts.ALL, null);
        ControlsDoc d;
        try { d = kept == null ? new ControlsDoc() : ControlsDoc.read(kept); }
        catch (IllegalArgumentException e) {
            String bak = prefs().getString("layout.bak", null);
            if (!kept.equals(bak)) { SharedPreferences.Editor ed = prefs().edit(); if (bak != null) ed.putString("layout.bak2", bak); ed.putString("layout.bak", kept).commit(); }
            d = new ControlsDoc();
        }
        d.look = Colors.replace(d.look, look);
        d.look.opacity = Float.NaN; d.look.size = Float.NaN;
        prefs().edit().putString(GameLayouts.ALL, d.write()).commit();
        fill();
    }

    /** A change to the custom design, made from the colours in use (a preset's colours become the design's) */
    private void custom(java.util.function.Consumer<ControlsDoc.Look> change) {
        ControlsDoc.Look l = Colors.custom(look(this), accent());
        change.accept(l);
        use(l);
    }

    private void saveDesign() {
        EditText name = new EditText(this);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setHint(Zh.t("Name"));
        name.setSingleLine();
        new dev.peanuts.ui.Sheet(this).setTitle("保存当前颜色").setView(name)
                .setPositiveButton("保存", (d, b) -> {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) return;
                    LinkedHashMap<String, ControlsDoc.Look> ds = designs();
                    ds.put(n, look(this));   // the same name: replaced
                    prefs().edit().putString("designs", Colors.writeDesigns(ds)).commit();
                    fill();
                })
                .setNegativeButton("Cancel", null).show();
    }

    /** A colour from the swatches or as #RRGGBB; picked gets "#RRGGBB", or null for the neutral button (none: Use base color, Each preset's own, As the others).
     *  Also the layout editor's, for one control's own colour (TouchControls) */
    static void pick(Context ctx, String title, String now, String none, java.util.function.Consumer<String> picked) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        GridLayout grid = new GridLayout(ctx);
        grid.setColumnCount(4);
        int size = PUi.dp(ctx, 44), gap = PUi.dp(ctx, 6);
        android.app.AlertDialog[] dlg = new android.app.AlertDialog[1];
        for (int rgb : SWATCHES) {
            View sw = new View(ctx);
            String hex = Colors.hex(rgb);
            sw.setBackground(PUi.round(0xFF000000 | rgb, size / 2f, hex.equals(now) ? PUi.col(ctx, R.color.bn_accent) : 0x55FFFFFF, PUi.dp(ctx, hex.equals(now) ? 3 : 1)));
            sw.setContentDescription(dev.peanuts.ui.Zh.t(hex));
            sw.setFocusable(true);
            sw.setOnClickListener(v -> { picked.accept(hex); dlg[0].dismiss(); });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = size; lp.height = size; lp.setMargins(gap, gap, gap, gap);
            grid.addView(sw, lp);
        }
        box.addView(grid);
        EditText hex = new EditText(ctx);
        hex.setSingleLine();
        hex.setHint(Zh.t("#RRGGBB"));
        if (now != null) hex.setText(dev.peanuts.ui.Zh.t(now));
        PUi.add(box, hex, 8);
        dlg[0] = new dev.peanuts.ui.Sheet(ctx).setTitle(title).setView(box)
                .setPositiveButton("确定", (d, b) -> {
                    String t = hex.getText().toString().trim();
                    if (!t.startsWith("#")) t = "#" + t;
                    if (t.matches("#[0-9A-Fa-f]{6}")) picked.accept(t.toUpperCase(java.util.Locale.ROOT));
                    else if (!t.equals("#")) new dev.peanuts.ui.Sheet(ctx).setTitle("不是有效颜色").setMessage("未做任何更改。请写成 # 加六位数字或 A 到 F 的字母，例如 #F08C14。")
                            .setPositiveButton("确定", null).show();
                })
                .setNeutralButton(none, (d, b) -> picked.accept(null))
                .setNegativeButton("取消", null).show();
    }
}
