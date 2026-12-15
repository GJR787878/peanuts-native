package dev.peanuts.local;

/**
 * Peanuts Local's texts (CONTRACT C8, DESIGN 6, the canvas boards P1 to P10, T3 and T4), in one place for the Play together sheet, its pages, the rooms list and
 * the in-game Players tab. Where the shown words differ from the reach sentence's, the shown ones are used. Plain Java: LocalTextJvmTest.
 *
 * PEANUTS: Chinese.
 */
public final class LocalText {
    private LocalText() {}

    public static final String PLAY_TOGETHER = "一起玩";
    /** The game page's tile (GamePage), after the game's areas, and what the bottom screen says about it */
    public static final String TILE = "Peanuts 本地联机", TILE_LINE = "在同一 Wi-Fi 上一起玩",
            TILE_TEXT = "和同一 Wi-Fi 上的其他人一起玩这个游戏。用“开始”启动游戏，走游戏自带的本地联机；也可以在这里开房或加入房间。"
                    + "每台设备各跑自己的一份游戏，各用各的存档。";
    public static final String HOST = "创建房间", HOST_LINE = "同一 Wi-Fi 上的人可以加入";
    public static final String JOIN = "加入房间";
    public static final String START = "开始游戏";
    public static final String IN_GAME = "进入游戏后，打开它的本地联机。其他人用自己设备上的 Peanuts 加入。";
    public static final String NO_ROOMS = "这个 Wi-Fi 上还没有房间";
    public static final String HOTSPOT = "有些 Wi-Fi（常见于访客网络和公共网络）会把设备隔开。用手机热点就行：一个人开热点，其他人连上它。";
    public static final String REACH = "两台设备要在同一个 Wi-Fi 上。有些 Wi-Fi（常见于访客网络）会把设备隔开。用手机热点就行。";
    public static final String UNREACHABLE = "连不上这个房间。" + REACH;
    public static final String FULL = "房间已满（8 人）。";
    public static final String REMOVED = "已被房主移出。";

    /** A room of the list that cannot be reached */
    public static String unreachable(String hostName) { return "连不上" + room(hostName); }

    /** "Lena's room" */
    public static String room(String hostName) { return hostName + " 的房间"; }

    // ---- P1: the sheet ----

    /** Under the sheet's title: "Mario Kart 8 Deluxe, on this Wi-Fi" */
    public static String where(String game) { return game + "，在同一 Wi-Fi 上"; }

    public static final String READY_NOTE = "每台设备都要有这个游戏并各有自己的存档。联网联机以后再说。";
    public static final String LINK_PLAY = "从这里启动的游戏，“联机游玩”保持关闭。";

    /** Under the sheet's rows */
    public static final String PLAY_ALONE = "或者直接按“开始”，再在游戏里创建或加入房间。";
    public static final String CLOSE = "关闭", BACK = "返回", TRY_AGAIN = "重试";

    /** The Join row's line: this title's rooms on the network, null for none */
    public static String nearby(int rooms) { return rooms <= 0 ? null : rooms == 1 ? "附近 1 个房间" : "附近 " + rooms + " 个房间"; }

    // ---- P2 and T4: Host a room ----

    public static final String ROOM_CODE = "房间代码";
    public static final String CODE_LINE = "别人在“加入房间”里选你的房间，或者输入这个代码。仅限同一 Wi-Fi。";
    public static final String CODE_LINE_WIDE = "别人在“加入房间”里选你的房间，或者输入这个代码。";
    public static final String YOUR_NAME = "你的名字", CHANGE = "更改", RENAME = "改名";
    public static final String GAME_VERSION = "游戏版本", MODS = "模组", PLAYERS = "玩家", UP_TO = "最多 8 人";
    public static final String SAME_NEEDED = "别人需要相同的游戏版本和相同的模组。";
    public static final String READY_TO_HOST = "可以开房";
    public static final String KEEP_ON = "别人玩的时候别让屏幕熄灭。这个游戏一停，房间对所有人都结束。";

    /** "Address " and the host's LAN address (small, under the code) */
    public static String address(String host) { return "地址 " + host; }

    /** The mods and cheats on for a start: "None on", "2 on" */
    public static String modsOn(int n) { return n <= 0 ? "未开" : "开了 " + n + " 个"; }

    /** How a game names its local play: {its short name, the mode, where the player's name shows}; null: the general words */
    private static String mode(String[] play) { return play == null ? "它的本地联机" : play[1]; }

    /** "In Mario Kart, open Wireless Play"; "In the game, open its local play" */
    private static String open(String[] play) { return play == null ? "进入游戏后，打开它的本地联机" : "进入 " + play[0] + " 后，打开 " + play[1]; }

    /** P2: what the host does after Start game */
    public static String hostSteps(String[] play) {
        return "游戏启动后，打开它的本地联机。" + (play == null ? "" : " 在 " + play[0] + " 里：" + play[1] + "。")
                + " 游戏运行期间房间一直开着。这个屏幕关掉，所有人都会离开房间。";
    }

    /** T4: the same beside the code on a wide screen */
    public static String hostNow(String[] play) {
        return "游戏启动后，打开 " + mode(play) + " 并建房。游戏一跑起来，其他人在 Peanuts 里就能看到。";
    }

    // ---- P3, P4 and T3: Join a room ----

    public static final String JOIN_SUB = "这个 Wi-Fi 上的房间";
    public static final String OTHER_GAMES = "其他游戏";
    public static final String LOOKING = "正在找更多房间";
    public static final String CODE_FIELD = "房间代码或地址";
    public static final String CODE_HINT = "房主可以在游戏的快捷菜单 →“玩家”里看到代码，也能在“创建房间”里看到。";
    public static final String JOIN_BUTTON = "加入", CODE_BUTTON = "用代码或地址加入", CODE_SHORT = "代码";
    public static final String NOT_OPEN = "房间还没开";

    /** Under "No rooms on this Wi-Fi yet" */
    public static String empty(String game) { return "有人在 Wi-Fi 上开 " + game + " 的房间后，会显示在这里。"; }

    /** A room's players: "2 of 8 players"; "Room not open yet" while the host's game has not opened it */
    public static String players(int count, int max) { return max <= 0 ? NOT_OPEN : count + " / " + max + " 人"; }

    /** The list's state for another version */
    public static String otherVersion(String theirs, String ours) {
        return theirs != null && ours != null && !theirs.equals(ours) ? "其它版本：" + theirs + "。你的：" + ours : "其它版本";
    }

    /** Why a room of the list cannot be joined, for its tap (P6) */
    public static final class Why {
        public final String title, text;
        public final boolean again;   // a failed reach: Try again
        Why(String title, String text, boolean again) { this.title = title; this.text = text; this.again = again; }
    }

    /** The explanation of a room's state. Null when nothing stands in the way */
    public static Why why(RoomCompat compat, String host, String game, boolean inLibrary, boolean built, String theirs, String ours, int count, int max,
                          boolean newer) {
        String room = room(host), what = game != null ? game : "这个游戏";
        switch (compat) {
            case OTHER_PROTOCOL:
                return newer ? new Why(room + " 需要更新的 Peanuts", "先更新这台设备上的 Peanuts，再加入。", false)
                        : new Why(room + " 用的是旧版 Peanuts", "房主需要先更新 Peanuts。", false);
            case OTHER_GAME:
                if (!inLibrary) return new Why(game != null ? "你的游戏列表里没有 " + game : room + " 玩的游戏你没有",
                        "房间里的每个人都要有这个游戏。把游戏加进来并构建，再加入。", false);
                if (!built) return notBuilt(room, what);
                return new Why(room + " 玩的是 " + what, "打开 " + what + " 的“一起玩”加入这个房间。", false);
            case NOT_BUILT:
                return notBuilt(room, what);
            case OTHER_VERSION: {
                boolean both = theirs != null && ours != null && !theirs.equals(ours);
                return new Why(both ? room + " 玩的是版本 " + theirs : room + " 玩的是另一个版本",
                        (both ? "你的是 " + ours + "。" : "") + "同一个房间里的游戏版本要一致。两台设备导入同一个更新，然后再构建一次。", false);
            }
            case OTHER_MODS:
                return new Why(room + " 开了别的模组", "同一个房间里的模组和作弊要一致。打开和房主相同的那些，或在两台设备上都关掉。", false);
            default:
                return max > 0 && count >= max ? new Why(room + " 已满", count + " / " + max + " 人。有人离开后，房间会重新显示为空位。", false) : null;
        }
    }

    private static Why notBuilt(String room, String game) {
        return new Why("先构建 " + game, room + " 玩的是 " + game + "。在它的游戏页构建一次，再加入。", false);
    }

    /** A room the probe could not reach (P6's join failed): Try again */
    public static Why unreached(String host) { return new Why(host == null ? "连不上这个房间" : unreachable(host), REACH, true); }

    // ---- P7 and T3: a room ----

    public static final String SAME_GAME = "同一游戏", READY = "就绪", SAME_VERSION = "版本一致", SAME_MODS = "模组一致";
    public static final String REACHED = "已连上房间", JUST_NOW = "刚刚";

    public static String notOpen(String[] play, String host) {
        return host + " 还没有在" + (play == null ? "游戏的本地联机" : play[1]) + "里建房。你可以先开始：等 " + host + " 建好后，就会出现在你的游戏里。";
    }
    public static final String START_AND_JOIN = "开始游戏并加入";
    public static final String CHECKED_AT_JOIN = "加入时游戏会核对版本和模组。";
    public static final String HERE = "在这里启动游戏。";

    /** A room joined by its code, before the list knows it */
    public static String codeRoom(String code) { return "房间 " + code; }

    /** P7's second and third steps */
    public static String[] joinSteps(String[] play, String host, String me) {
        String where = play == null ? "游戏" : play[2];
        return new String[] {
            HERE,
            open(play) + "，然后找房间。",
            "选" + (host == null ? "房主" : host) + "的会话。你在" + where + "里的名字是 " + me + "。"};
    }

    /** T3: the same in one sentence beside the list */
    public static String joinNow(String[] play, String host) {
        return "游戏启动后，打开 " + mode(play) + "，选" + (host == null ? "房主" : host) + "的会话。";
    }

    // ---- The quick menu's Players tab before a room ----

    public static final String CHECKING_MODS = "正在检查这个游戏的模组（本地联机要对比）";

    public static final String READY_TITLE = "可以本地联机", READY_LINE = "在游戏自带的本地联机里建房或加入房间。";
    public static final String NO_WIFI_TITLE_SHORT = "没有 Wi-Fi";
    public static final String ROOMS_NEARBY = "附近的房间";
    public static final String CODE_SUB = "列表里没有的房间";
    public static final String SAME_WIFI = "所有人要在同一个 Wi-Fi 上。如果房间不显示，用手机热点也行。";

    public static final String MARK_OPEN = "开放", MARK_FULL = "已满", MARK_NOT_OPEN = "未开";

    public static String mark(RoomCompat k) {
        switch (k) {
            case OTHER_MODS: return "别的模组";
            case OTHER_VERSION: return "别的版本";
            case OTHER_PROTOCOL: return "旧版 Peanuts";
            case OTHER_GAME: return "别的游戏";
            case NOT_BUILT: return "要先构建";
            default: return null;
        }
    }

    /** A room typed as its code or address */
    public static String codeAdded(String code) { return "已添加" + codeRoom(code) + "。游戏找房间时会显示它。"; }

    public static final String CODE_FOR = "你的房间代码。别人在“加入房间”里输入它。";

    // ---- P10: Play without Wi-Fi ----

    public static final String NO_WIFI_TITLE = "没有 Wi-Fi 也能玩";
    public static final String NO_WIFI_INTRO = "在火车上或在朋友家：一台手机开热点，其他人连它。不消耗流量。";
    public static final String[][] NO_WIFI_STEPS = {
        {"一个人打开热点", "安卓设置 → 网络 → 热点。移动数据可以关着。"},
        {"其他人连上它", "和连普通 Wi-Fi 一样，输入名称和密码。"},
        {"谁来建房都行", "开热点的手机或任何一台都行。房间不显示就输入代码。"}};
    public static final String NO_WIFI_NOTE = "热点更费电。如果房主的手机同时开热点，长时间玩就插上电源。";
}
