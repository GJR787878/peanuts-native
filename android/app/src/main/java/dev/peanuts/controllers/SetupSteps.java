package dev.peanuts.controllers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The set-up's steps ("press the button that lights up"), one input at a time, and what they add up to: the layout, the button map (the host's DM_PAD_MAP
 * form) and where each key sits on the drawing. Inputs are Android's names: a key without KEYCODE_ ("BUTTON_A", "DPAD_UP"; the triggers as BUTTON_L2 / R2,
 * the hat as DPAD_*, as the host counts them), or a stick axis pushed past half ("AXIS_X+", "AXIS_RZ-"). Plain Java, so ControllersJvmTest checks it.
 */
public final class SetupSteps {
    /** One step: the part that pulses on the drawing, and whether it wants a stick (an axis) or a button */
    public static final class Step {
        public final String part;
        final boolean stick;
        final String sw;      // the Switch button it maps to ("" for the face buttons and the layout step, which add up later)
        Step(String part, boolean stick, String sw) { this.part = part; this.stick = stick; this.sw = sw; }
    }

    // The keys the host can map (input_map.h's sources)
    static final String[] MAPPABLE = {"BUTTON_A", "BUTTON_B", "BUTTON_X", "BUTTON_Y", "BUTTON_L1", "BUTTON_R1", "BUTTON_L2", "BUTTON_R2", "BUTTON_THUMBL", "BUTTON_THUMBR",
            "BUTTON_START", "BUTTON_SELECT", "DPAD_UP", "DPAD_DOWN", "DPAD_LEFT", "DPAD_RIGHT", "BUTTON_C", "BUTTON_Z"};

    public static final int LAYOUT_STEP = 4;
    public final List<Step> steps = new ArrayList<>();
    private final String[] got;
    private int at, layout = PadSetup.UNKNOWN;
    private boolean symbols;
    /** The AYN Thor's own controls: its shoulders are called L1, R1, L2, R2 on it */
    public boolean thor;

    public SetupSteps() {
        String[][] s = {
            {"south", "", "0"}, {"east", "", "0"}, {"west", "", "0"}, {"north", "", "0"}, {"", "", "0"},
            {"l", "L", "0"}, {"r", "R", "0"}, {"zl", "ZL", "0"}, {"zr", "ZR", "0"},
            {"ls-right", "", "1"}, {"ls-down", "", "1"}, {"rs-right", "", "1"}, {"rs-down", "", "1"},   // the drawing lights the arrow to push
            {"ls", "LS", "0"}, {"rs", "RS", "0"}, {"dup", "UP", "0"}, {"dright", "RIGHT", "0"}, {"plus", "PLUS", "0"}, {"minus", "MINUS", "0"},
        };
        for (String[] x : s) steps.add(new Step(x[0], x[2].equals("1"), x[1]));
        got = new String[steps.size()];
    }

    public int at() { return at; }
    public int count() { return steps.size(); }
    public boolean done() { return at >= steps.size(); }
    public Step step() { return done() ? null : steps.get(at); }
    public int layout() { return symbols ? PadSetup.PLAYSTATION : layout; }

    /** The words for the current step, in the controller's labels once the layout is known */
    public String prompt() {
        if (done()) return "设置完成，试一试吧。";
        String[] lab = thor && layout() == PadSetup.NINTENDO ? new String[] {"L1", "R1", "L2", "R2"} : layout() == PadSetup.NINTENDO ? new String[] {"L", "R", "ZL", "ZR"} : layout() == PadSetup.PLAYSTATION ? new String[] {"L1", "R1", "L2", "R2"}
                : layout() == PadSetup.XBOX ? new String[] {"LB", "RB", "LT", "RT"} : new String[] {"L", "R", "ZL", "ZR"};
        switch (at) {
            case 0: return "按下下方按键";
            case 1: return "按下右侧按键";
            case 2: return "按下左侧按键";
            case 3: return "按下上方按键";
            case 4: return "按下标有字母 A 的按键";
            case 5: return "按下 " + lab[0] + "（左肩键）";
            case 6: return "按下 " + lab[1] + "（右肩键）";
            case 7: return "按下 " + lab[2] + "（左扳机）";
            case 8: return "按下 " + lab[3] + "（右扳机）";
            case 9: return "将左摇杆向右推";
            case 10: return "将左摇杆向下推";
            case 11: return "将右摇杆向右推";
            case 12: return "将右摇杆向下推";
            case 13: return "按下左摇杆";
            case 14: return "按下右摇杆";
            case 15: return "按下方向键上";
            case 16: return "按下方向键右";
            case 17: return "按下右侧菜单键（+ 或 Start）";
            default: return "按下左侧菜单键（− 或 Select）";
        }
    }

    /** One input; null when it was taken (the step moves on), else why not, for the player */
    public String take(String src) {
        if (done() || src == null) return "";
        Step st = step();
        boolean axis = src.startsWith("AXIS_");
        if (st.stick != axis) return st.stick ? "请推动摇杆，而不是按按键。" : "请按按键，而不是推摇杆。";
        if (axis) {   // the left stick is X / Y; the right one Z / RZ (Android's key layouts) or RX / RY (generic HID pads)
            boolean left = st.part.startsWith("ls"), right = st.part.endsWith("right"), x = src.startsWith("AXIS_X"), y = src.startsWith("AXIS_Y");
            boolean other = !x && !y;
            if (left == other) return left ? "那是右摇杆，请推动左摇杆。" : "那是左摇杆，请推动右摇杆。";
            boolean across = left ? x : src.startsWith("AXIS_Z") || src.startsWith("AXIS_RX");
            if (across != right) return right ? "请向右推。" : "请向下推。";
        }
        if (at == LAYOUT_STEP) {
            int pos = -1;
            for (int p = 0; p < 4; p++) if (src.equals(got[faceStep(p)])) pos = p;
            if (pos < 0) return "请按右侧四个按键之一。";
            layout = PadSetup.layoutFromA(pos);
            if (layout == PadSetup.UNKNOWN) return "A 可能在下方或右侧，请按标有 A 的那个。";
            got[at++] = src;
            return null;
        }
        if (!axis && !mappable(src)) return "Peanuts 暂时无法使用此按键，请跳过。";
        for (int i = 0; i < at; i++) if (i != LAYOUT_STEP && src.equals(got[i])) return "该按键已设置过，请按其他按键或点跳过。";
        got[at++] = src;
        return null;
    }

    /** No letters on the face buttons: PlayStation symbols (the layout step's own button) */
    public void symbols() { if (at == LAYOUT_STEP) { symbols = true; got[at++] = ""; } }

    public void skip() { if (!done()) got[at++] = ""; }

    public void back() { if (at > 0) { at--; got[at] = null; if (at == LAYOUT_STEP) { layout = PadSetup.UNKNOWN; symbols = false; } } }

    private static int faceStep(int pos) { return pos == PadSetup.TOP ? 3 : pos == PadSetup.RIGHT ? 1 : pos == PadSetup.BOTTOM ? 0 : 2; }

    static boolean mappable(String src) { for (String m : MAPPABLE) if (m.equals(src)) return true; return false; }

    /** The button map, the face buttons as aByLabel says; entries only for what the set-up found */
    public String map(boolean aByLabel) { return map(aByLabel, PadSetup.UNKNOWN); }

    /** The same; known: the layout the controller has so far, for a set-up whose "press A" was skipped (as PadSetup.setupMap rebuilds it later) */
    public String map(boolean aByLabel, int known) {
        String[] face = new String[4];
        for (int p = 0; p < 4; p++) face[p] = got[faceStep(p)];
        StringBuilder b = new StringBuilder(PadSetup.faceMap(face, layout() != PadSetup.UNKNOWN ? layout() : known, aByLabel));
        for (int i = 5; i < got.length; i++) {
            Step st = steps.get(i);
            if (st.sw.isEmpty() || got[i] == null || got[i].isEmpty()) continue;
            if (b.length() > 0) b.append(',');
            b.append(got[i]).append('=').append(st.sw);
        }
        return b.toString();
    }

    /** Where each found key sits on the drawing: "BUTTON_A=south,BUTTON_B=east" */
    public String parts() {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < got.length; i++) {
            Step st = steps.get(i);
            if (st.stick || i == LAYOUT_STEP || got[i] == null || got[i].isEmpty()) continue;
            m.put(got[i], st.part);
        }
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, String> e : m.entrySet()) b.append(b.length() > 0 ? "," : "").append(e.getKey()).append('=').append(e.getValue());
        return b.toString();
    }

    /** How many steps found something (not skipped) */
    public int found() { int n = 0; for (String g : got) if (g != null && !g.isEmpty()) n++; return n; }

    /** The steps in groups, as the list beside the drawing shows them: the first step of each, and its name in the controller's words */
    public static final int[] GROUP_START = {0, 4, 5, 9, 11, 13, 15, 17};

    public String groupName(int g) {
        switch (g) {
            case 0: return "面键";
            case 1: return "布局";
            case 2: return layout() == PadSetup.XBOX ? "LB、RB、LT、RT" : layout() == PadSetup.PLAYSTATION || thor && layout() == PadSetup.NINTENDO ? "L1、R1、L2、R2" : "L、R、ZL、ZR";
            case 3: return "左摇杆";
            case 4: return "右摇杆";
            case 5: return "摇杆按下";
            case 6: return "方向键";
            default: return "+ and −";
        }
    }

    public static int groupEnd(int g) { return g + 1 < GROUP_START.length ? GROUP_START[g + 1] : 19; }

    /** The group the current step is in */
    public int group() { int g = 0; while (g + 1 < GROUP_START.length && at >= GROUP_START[g + 1]) g++; return g; }

    /** How many steps of a group are behind (answered or skipped) */
    public int doneIn(int g) { return Math.max(0, Math.min(at, groupEnd(g)) - GROUP_START[g]); }

    /** How many of the steps from..to (exclusive) found something */
    public int foundIn(int from, int to) { int n = 0; for (int i = from; i < to && i < got.length; i++) if (got[i] != null && !got[i].isEmpty()) n++; return n; }

    /** The buttons the set-up looks for (every step but the layout and the four stick pushes) and how many it found */
    public int buttons() { return steps.size() - 5; }
    public int buttonsFound() { return foundIn(0, LAYOUT_STEP) + foundIn(5, 9) + foundIn(13, steps.size()); }
}
