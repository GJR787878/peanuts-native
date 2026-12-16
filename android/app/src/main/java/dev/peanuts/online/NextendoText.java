package dev.peanuts.online;

/**
 * Every word Peanuts shows about online play on Nextendo Network, in one place (as LocalText is Peanuts Local's): Settings › Users' Online account row, the
 * question after Add a user, Nextendo's notice, the sign-in's page and its failure. The UI text rules hold for all of it (NextendoTextJvmTest): no dash or
 * separator glyph between values, no exclamation mark, no emoji, player words only. Plain Java.
 */
public final class NextendoText {
    private NextendoText() {}

    // ---- Settings › Users: the chosen user's Online account row ----
    public static final String ROW = "Online account";
    public static final String NOT_CONNECTED = "Nextendo, not connected. For games' own online modes.";
    public static final String PEANUTS_ONLINE = "Peanuts Online", NOT_CONNECTED_SHORT = "Nextendo, not connected";   // a phone: the user's Peanuts Online button
    public static final String NO_APPLICATION = "This version of Peanuts can't sign in to Nextendo.";
    public static final String CONNECT = "Connect", DISCONNECT = "Disconnect", SIGN_IN_AGAIN = "Sign in again";
    /** While the browser has the sign-in: the player's own way out of it */
    public static final String CANCEL = "Cancel", CANCEL_SPOKEN = "Cancel the sign-in";

    /** The row's line for a connected account: its Nextendo name (blank while not known yet) */
    public static String connected(String username) { return username == null || username.isEmpty() ? "Nextendo，已连接" : "Nextendo，" + username; }

    /** The row's line when the sign-in ran out (Nextendo.expired) */
    public static String expired(String username) { return connected(username) + "。登录已过期。"; }

    /** The row's second line for a refusal Nextendo gave the account or this application (Nextendo.refused); null for none */
    /** The button that opens nextendo.network (an account matter Peanuts cannot fix) */
    public static final String NEXTENDO = "Open nextendo.network";

    /** Whether the player fixes Nextendo's refusal on nextendo.network (the account page's NEXTENDO button) */
    public static boolean fixedOnNextendo(OnlineStatus.Reason r) {
        return r == OnlineStatus.Reason.APP_BLOCKED || r == OnlineStatus.Reason.EMAIL_NOT_VERIFIED || r == OnlineStatus.Reason.DISCORD_NOT_LINKED
                || r == OnlineStatus.Reason.ACCOUNT_SUSPENDED || r == OnlineStatus.Reason.ACCOUNT_REFUSED;
    }

    public static String refused(OnlineStatus.Reason r) {
        if (r == null) return null;
        switch (r) {
            case APP_SUSPENDED: return "Nextendo 暂时拒绝了此版本的 Peanuts。";
            case APP_BLOCKED: return "此 Nextendo 账号禁止了 Peanuts。请在 nextendo.network 该账号的应用列表中重新允许。";
            case EMAIL_NOT_VERIFIED: return "Nextendo 要求确认电子邮箱，请在 nextendo.network 确认。";
            case DISCORD_NOT_LINKED: return "Nextendo 要求绑定 Discord 账号，请在 nextendo.network 绑定。";
            case ACCOUNT_SUSPENDED: return "Nextendo 已暂停此账号，详情见 nextendo.network。";
            case ACCOUNT_CLOSED: return "此 Nextendo 账号已关闭。请连接另一个账号。";
            case ACCOUNT_UNKNOWN: return "Nextendo 已无法识别此账号。请重新登录。";
            case ONLINE_ELSEWHERE: return "此 Nextendo 账号当前正在另一台设备在线游玩。该游戏结束几分钟后即可在此使用。";
            case ACCOUNT_REFUSED: return "Nextendo 目前限制此账号在线游玩，原因见 nextendo.network。";
            default: return null;
        }
    }

    /** The connected row opens the account's page */
    public static final String OPEN_ACCOUNT = "Opens the account's page";

    // ---- The account's page (Settings › Users › a connected user's Online account) ----
    public static String accountOf(String name) { return name + " 的 Nextendo 账号"; }
    public static final String READY_STATE = "Ready for online play", STATE_HELD = "Held back by Nextendo", FLAG_NONE_SHORT = "None yet";
    public static final String ACCOUNT = "Account", NEXTENDO_NAME = "Nextendo name", FRIEND_CODE = "Friend code";
    public static final String ONLINE_PLAY = "Online play", GAMES = "Games that play online", GAMES_NONE = "None in the library";
    public static final String FRIENDS_AND_ACTIVITY = "Friends and activity", FRIENDS = "Friends", SHOW_PLAYING = "Show friends what I play", PLAY_HISTORY = "Play history";
    public static final String CHANGE_FLAG = "Change flag", PHONE_OWN = "Use the phone's own";
    public static String flagHelp(String name) { return "显示在在线对战中 " + name + " 的名字旁。可选择任意国家，或保留手机自身设置。"; }
    public static String onNextendoLine(String account) { return (account == null || account.isEmpty() ? "已连接" : account) + " · Nextendo"; }
    public static String disconnectTitle(String account, String name) { return "将 " + (account == null || account.isEmpty() ? "Nextendo" : account) + " 与 " + name + " 断开连接？"; }
    public static String disconnectText(String name, boolean shared) {
        return shared ? "登录信息会从此设备移除。这里有另一个用户使用同一个 Nextendo 账号，因此在 Nextendo 上仍保持登录。"
                        + name + " 在重新连接前将离线游玩。"
                      : "登录信息会从此设备移除，并在 Nextendo 上退出登录。" + name + " 在重新连接前将离线游玩。Nextendo 账号本身保持不变。";
    }

    /** TalkBack: the row in one sentence */
    public static String rowSpoken(String line, String action) { return ROW + ". " + line + (action == null ? "" : ". " + action); }

    // ---- After Add a user, once ----
    public static String askTitle(String name) { return "以 " + name + " 的身份在线游玩？"; }
    public static String askText(String name) {
        return "连接 " + name + " 的 Nextendo 账号，即可游玩游戏自带的在线模式，例如全球比赛。登录会在浏览器中打开。";
    }
    public static final String ASK_SMALL = "Local play with friends needs no account. You can connect later under Users.";
    public static final String LATER = "Later";
    // ---- Friends (the account's page › Friends) ----
    public static final String FRIENDS_REQUESTS = "Friend requests", FRIENDS_SENT = "Waiting for an answer", FRIENDS_BLOCKED = "Blocked";
    public static final String ADD_FRIEND = "Add a friend", SEND_REQUEST = "Send request", ACCEPT = "Accept", DECLINE = "Decline", UNBLOCK = "Unblock";
    public static final String FAVORITE = "Favorite", MAKE_FAVORITE = "Make a favorite", NOT_FAVORITE = "No longer a favorite", REMOVE_FRIEND = "Remove friend", BLOCK = "Block";
    public static final String WANTS_TO_BE_FRIENDS = "Wants to be friends", WAITING_FOR_ANSWER = "Hasn't answered yet", ONLINE_NOW = "Online", OFFLINE_NOW = "Offline";
    public static String playing(String game) { return game == null || game.isEmpty() ? "正在游玩" : "正在游玩 " + game; }
    public static String yourCode(String code) { return "你的好友码：" + code; }
    public static final String NO_FRIENDS = "No friends on Nextendo yet. Add one with their friend code.";
    public static final String LIST_CUT = "Nextendo sent more than 300. These are the first 300.";
    public static final String FRIEND_CODE_HINT = "SW-1234-5678-9012";
    public static final String FRIEND_CODE_LINE = "Your friend's code is on their account page in Peanuts, or on nextendo.network.";
    public static final String CODE_FORM = "A friend code has two letters and twelve digits, like SW-1234-5678-9012.";
    public static String sendTitle(String code) { return "向 " + code + " 发送好友请求？"; }
    public static String acceptTitle(String name) { return "接受 " + name + " 为好友？"; }
    public static String declineTitle(String name) { return "拒绝 " + name + " 的请求？"; }
    public static String unblockTitle(String name) { return "解除对 " + name + " 的屏蔽？"; }
    public static String favoriteTitle(String name, boolean on) { return on ? "将 " + name + " 设为特别好友？" : "将 " + name + " 从特别好友中移除？"; }
    public static String removeTitle(String name) { return "将 " + name + " 从好友中移除？"; }
    public static String removeText(String name) { return "在所有游戏中，" + name + " 在 Nextendo 上将不再是你的好友。之后双方都可以重新发送好友请求。"; }
    public static String blockTitle(String name) { return "屏蔽 " + name + "？"; }
    public static String blockText(String name) { return "屏蔽会结束你与 " + name + " 的好友关系，并将其移入“已屏蔽”列表。你可以随时在那里解除屏蔽。"; }
    public static final String NEEDS_SIGN_IN = "This needs one more sign-in";
    public static final String SIGN_IN_RAN_OUT = "The sign-in to Nextendo ran out. Sign in again to see this.";
    public static final String NOT_KEPT = "Peanuts couldn't keep that. Try again.";
    public static final String NEEDS_SIGN_IN_TEXT = "This sign-in is from before Peanuts showed friends and play history. Sign in once more and allow them on Nextendo's page.";

    // ---- A new flag, on Nextendo's profile too (the profil scope) ----
    public static String profileFlagTitle(String country) { return "也在你的 Nextendo 资料中显示 " + country + "？"; }
    public static final String PROFILE_FLAG_LINE = "Other players see your profile's flag on nextendo.network. Not now keeps the one it shows.";
    public static final String SHOW_ON_NEXTENDO = "Show on Nextendo";
    public static String profileFlagDone(String country) { return "你的 Nextendo 资料现在显示 " + country + "。"; }

    // ---- A game's page: the friends who play it now ----
    public static final String FRIENDS_PLAYING = "Friends playing now", PLAYING_NOW = "Playing now";
    public static final String NO_FRIENDS_PLAYING = "None of your friends plays this game right now.";

    // ---- Play history (the account's page › Play history) ----
    public static final String NO_HISTORY = "Nextendo has no games in this account's play history yet.";
    /** A game's line: the hours played, then when last (lastPlayed's words, or null when Nextendo did not say) */
    public static String playedLine(long seconds, String when) {
        long h = seconds / 3600;
        String hours = h < 1 ? "不到一小时" : h == 1 ? "1 小时" : h + " 小时";
        return when == null ? hours : hours + "，最近游玩：" + when;
    }
    /** When a game was last played: days ago (0 today), and the date for a week and longer (the phone's own form of it) */
    public static String lastPlayed(long days, String date) { return days <= 0 ? "今天" : days == 1 ? "昨天" : days < 7 ? days + " 天前" : date; }

    /** trouble's kinds: a list that did not load, a change the player asked for, a friend request */
    static final int TROUBLE_LIST = 0, TROUBLE_CHANGE = 1, TROUBLE_REQUEST = 2;

    /**
     * Why a friends or profile call did not go through, in the player's words: outcome is NextendoAccount.Outcome's name (this class compiles alone for its
     * test), code the answer's HTTP status, kind one of TROUBLE_LIST, TROUBLE_CHANGE, TROUBLE_REQUEST
     */
    static String trouble(String outcome, int code, int kind) {
        switch (outcome) {
            case "NETWORK": case "UNAVAILABLE": return "Nextendo didn't answer. Check the connection and try again.";
            case "WAITING": return "Nextendo asked Peanuts to wait a moment. Try again shortly.";
            case "NOT_GRANTED": return NEEDS_SIGN_IN + ".";
            case "SIGNED_OUT": case "SIGN_IN_AGAIN": return "The sign-in to Nextendo ran out. Sign in again under Users.";
            case "APP_SUSPENDED": return "Nextendo turned this version of Peanuts away for now.";
            default:
                if (kind == TROUBLE_REQUEST && code == 404) return "Nextendo knows no player with this friend code.";
                if (kind == TROUBLE_REQUEST && code == 400) return "That's your own friend code.";
                if (kind == TROUBLE_REQUEST && code == 409) return "A friend list is full at 300 friends.";
                return kind == TROUBLE_LIST ? "Nextendo didn't send the list." : "Nextendo didn't take that change.";
        }
    }

    /** A switch's state, as TalkBack says it */
    public static final String ON = "On", OFF = "Off";

    // ---- Nextendo's notice, once on this device before the first sign-in (Nextendo.CONSENT in the text rules) ----
    public static final String NOTICE_TITLE = "Online play with Nextendo";
    public static final String NOTICE_SUBTITLE = "Shown once on this device";
    public static final String[] NOTICE = {
        "Online play connects a game to Nextendo Network (nextendo.network), an independent community service. It is not part of Peanuts Native or Nintendo.",
        "Nextendo gets your Nextendo account, the game and its version, and your internet address.",
        "In a match, the other players' consoles and phones connect to yours directly and see your name and internet address.",
        "Your friends on Nextendo see which game you play only after you turn on Show friends what I play, on your Online account in Settings › Users.",
        "Nextendo's own rules and privacy policy apply there. Only games tested for online play go online, and only without mods and cheats.",
        "You sign in on nextendo.network. Peanuts never asks for your password.",
    };
    public static final String NOT_NOW = "Not now", CONTINUE = "Continue";

    // ---- After the sign-in ----
    /** The note after a sign-in that finished, over the account page it opens */
    public static String connectedNote(String name, String username) {
        return name + " 已连接到 Nextendo" + (username == null || username.isEmpty() ? "。" : "，账号为 " + username + "。");
    }
    public static String flagTitle(String country) { return "游戏内显示的地区旗帜：" + country; }
    public static final String FLAG_NONE = "Your flag in games: none yet";
    public static final String CHANGE = "Change";
    public static final String TESTED = "Tested", NOT_TESTED = "Not tested yet";

    // ---- The flag picker ----
    public static final String FLAG_PICK = "Your flag in games";
    public static String phoneFlag(String country) { return country == null ? "沿用手机设置" : "沿用手机设置（" + country + "）"; }

    // ---- When the sign-in did not finish ----
    public static String failTitle(String name) { return name + " 尚未连接"; }
    public static final String TRY_AGAIN = "Try again", BACK = "Back";

    /**
     * The failure's line from Nextendo.signIn's answer (its own words go to the log; these are the player's): the browser's sign-in turned down or not
     * matching, no answer in time, signed in without a game pass (with Nextendo's reason when it gave one), another sign-in open, Nextendo's request to
     * wait, no application in this build, or no connection. Nothing changed in each case but the game pass one
     */
    public static String failLine(String why) {
        String w = why == null ? "" : why;
        if (w.equals("timeout")) return "浏览器在 5 分钟内没有响应。未做任何更改。";
        if (w.startsWith("no_game_token")) {
            String line = null;
            try { line = refused(OnlineStatus.Reason.valueOf(w.substring(w.indexOf(':') + 1))); } catch (IllegalArgumentException e) { /* no reason of Nextendo's */ }
            return line != null ? line : "登录成功，但 Nextendo 尚未发放在线通行证。请稍后重试。";
        }
        if (w.equals("wait")) return "Nextendo 要求 Peanuts 稍候一分钟再试。未做任何更改。";
        if (w.equals("busy")) return "另一个登录仍在进行中。请先在浏览器中完成。";
        if (w.equals("denied") || w.equals("mismatch") || w.equals("no_tokens")) return "浏览器中的登录未完成。未做任何更改。";
        if (w.equals("no_application")) return NO_APPLICATION;
        return "登录未完成。未做任何更改。请检查网络连接后重试。";
    }

    // ---- A game's page: Peanuts Online's tile and area (online play with Nextendo is one of its sections), and the quick menu's card ----
    public static final String SECTION = "Online play with Nextendo";
    public static final String SWITCH = "Online play";
    public static final String SWITCH_LINE = "The game's own online menu plays on Nextendo, with players worldwide. Off: this game stays offline.";
    /** The tile while the page reads the game's version for the first time (the area shows a ring) */
    public static final String READING_VERSION = "Checking the game's version";
    public static String playingAs(String name) { return "正在以 " + name + " 进行"; }
    public static String playingLine(String account) { return "Nextendo 账号：" + account + "。游玩者可在主页选择。"; }
    public static String noAccount(String name) { return name + " 没有在线账号。"; }
    public static String version(String required, String installed) {
        if (installed == null) return "Nextendo 使用版本 " + required + "。";
        return "Nextendo 使用版本 " + required + "。" + (required.equals(installed) ? "你的版本相同。" : "你的版本是 " + installed + "。");
    }
    public static final String VERSION = "Game version";
    public static String intro(String game) { return game + " 的在线模式运行于 Nextendo Network，可与全球玩家游玩。"; }

    // ---- The quick menu's Online card (Players tab) ----
    public static final String CARD_ON = "Online with Nextendo";
    public static final String CARD_OFF = "Online play is off for this start";
    public static String cardAccount(String account) { return account == null || account.isEmpty() ? "正在使用你的 Nextendo 账号" : "正在以 " + account + " 的身份游玩"; }
    public static String cardFlag(String country) { return country == null ? "名字旁不显示旗帜" : "名字旁显示 " + country + " 的旗帜"; }
    public static final String RESTART = "Restart online";
    public static final String RESTART_LINE = "Online works now. Restart the game to go online: progress since the last save is lost.";
    public static final String SIGN_IN_FIRST = "Sign in under Settings, Users, then come back and restart the game.";

    /** How the running game's connection to Nextendo stands: a pill's word and one line */
    public enum Connection {
        WAITING("尚未连接", "请在游戏菜单中选择“在线”进行连接。"),
        CONNECTED("已连接", "已连接到 Nextendo Network。"),
        PLAYING("在线游玩中", "正在 Nextendo Network 在线游玩。"),
        NO_ANSWER("无响应", "Nextendo 没有响应。请检查网络连接后在游戏中重试。");
        public final String pill, line;
        Connection(String pill, String line) { this.pill = pill; this.line = line; }
    }

    /**
     * The host's counters (Bridge.onlineState: "tls_ok N tls_failed N connect_failed N session 0|1"; "" without a host) as the connection: the game's online
     * play open is playing online, one finished handshake is connected
     */
    public static Connection connection(String state) {
        if (playingOnline(state)) return Connection.PLAYING;
        int ok = count(state, "tls_ok"), failed = count(state, "tls_failed") + count(state, "connect_failed");
        return ok > 0 ? Connection.CONNECTED : failed > 0 ? Connection.NO_ANSWER : Connection.WAITING;
    }

    /** Whether the game has its online play open now (the host's "session 1") */
    public static boolean playingOnline(String state) { return count(state, "session") > 0; }

    /** Whether the game is in its online play now: in its online menus (a connection to Nextendo open, "tls_open N") or in an online session */
    public static boolean onlineNow(String state) { return count(state, "tls_open") > 0 || playingOnline(state); }

    /**
     * The players the game met online (Bridge.onlinePlayers: a name a line) as plain names: control and format marks out, line breaks out, blank-looking
     * spaces as spaces, trimmed, at most 32 characters; empty and repeated ones left out, at most 12
     */
    public static java.util.List<String> players(String lines) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (lines == null) return out;
        for (String l : lines.split("\n")) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < l.length(); ) {
                int cp = l.codePointAt(i), t = Character.getType(cp);
                i += Character.charCount(cp);
                if (t == Character.CONTROL || t == Character.FORMAT || t == Character.UNASSIGNED || t == Character.PRIVATE_USE || t == Character.SURROGATE
                        || t == Character.LINE_SEPARATOR || t == Character.PARAGRAPH_SEPARATOR) continue;
                if (t == Character.SPACE_SEPARATOR || cp == 0x115F || cp == 0x1160 || cp == 0x2800 || cp == 0x3164 || cp == 0xFFA0) b.append(' ');
                else b.appendCodePoint(cp);
            }
            String n = b.toString().trim();
            if (n.codePointCount(0, n.length()) > 32) n = n.substring(0, n.offsetByCodePoints(0, 32)).trim();
            if (!n.isEmpty() && !out.contains(n) && out.size() < 12) out.add(n);
        }
        return out;
    }
    private static int count(String state, String key) {
        if (state == null) return 0;
        String[] w = state.trim().split("\\s+");
        for (int i = 0; i + 1 < w.length; i++) if (w[i].equals(key)) try { return Math.max(0, Integer.parseInt(w[i + 1])); } catch (NumberFormatException e) { return 0; }
        return 0;
    }

    /** Whether online play can reach Nextendo now: the words for a ready state when it cannot (the Online account page, a game's page, the Players tab) */
    public enum Reach {
        OK(READY_STATE, null),
        NO_NETWORK("No internet connection", "Online play needs an internet connection. Playing offline works."),
        NO_ANSWER("Nextendo isn't reachable", "Nextendo isn't reachable right now. Playing offline works.");
        public final String pill, line;
        Reach(String pill, String line) { this.pill = pill; this.line = line; }
    }

    /** How long a request without an answer keeps "not reachable": a page laid again meanwhile still says it (its own request renews it), and it never sticks */
    public static final long NO_ANSWER_MS = 5 * 60_000;

    /** network: the device has one (ConnectivityManager); unansweredAt: when the last Nextendo request got no answer (0: it got one); now: the same clock */
    public static Reach reach(boolean network, long unansweredAt, long now) {
        if (!network) return Reach.NO_NETWORK;
        return unansweredAt > 0 && now >= unansweredAt && now - unansweredAt < NO_ANSWER_MS ? Reach.NO_ANSWER : Reach.OK;
    }

    /** say's mods when some are on and how many is not known (a start's own mods value) */
    public static final int SOME = Integer.MAX_VALUE;

    /** The way out of a reason: what its button does */
    public enum Way { NONE, CONNECT, SIGN_IN_AGAIN, BUILD, MODS, NEXTENDO, TURN_ON }

    /** What a game's online state says: the tile's short line, the page's one calm sentence, and its way out (a button's words, or null) */
    public static final class Say {
        public final String tile, sentence, action;
        public final Way way;
        Say(String tile, String sentence, Way way, String action) { this.tile = tile; this.sentence = sentence; this.way = way; this.action = action; }
    }

    /**
     * The state in the player's words, in the order a player fixes things (OnlineRun's): turned off for the game, Nextendo's reason (null: available), then
     * the mods. user: who plays (Settings › Users' name); account: their Nextendo name (null or blank: not known); expired: their sign-in ran out; mods: how
     * many mods and cheats are on (0: none, below 0: not known yet); required and installed: the versions (null: not known). reach: whether Nextendo can be
     * reached now; it changes only the ready state (every other reason holds without a network too)
     */
    public static Say say(Reach reach, boolean turnedOff, OnlineStatus.Reason reason, int mods, boolean expired, String user, String account, String required, String installed) {
        if (turnedOff) return new Say("此游戏已关闭在线", "此游戏的在线游玩已关闭。", Way.TURN_ON, "开启");
        if (reason != null && reason != OnlineStatus.Reason.AVAILABLE) switch (reason) {
            case NO_APPLICATION: return new Say("Not in this version of Peanuts", NO_APPLICATION, Way.NONE, null);
            case SIGNED_OUT:
                return expired ? new Say("请重新登录", user + " 的 Nextendo 登录已过期。", Way.SIGN_IN_AGAIN, SIGN_IN_AGAIN)
                               : new Say("连接在线账号", noAccount(user), Way.CONNECT, CONNECT);
            case NOT_VERIFIED: return new Say("Nextendo 暂未开放", "Nextendo 目前不为此游戏提供在线游玩。", Way.NONE, null);
            case CATALOG_UNKNOWN: return new Say("正在检查 Nextendo 游戏列表", "Peanuts 尚未读取 Nextendo 的游戏和版本列表，联网后会读取。", Way.NONE, null);
            case NEEDS_UPDATE:
                return new Say(required == null ? "需要其他版本" : "需要版本 " + required,
                        (required == null ? "Nextendo 使用此游戏的另一个版本。" : version(required, installed)) + " 请导入更新，然后重新构建游戏。",
                        Way.BUILD, "构建");
            case BUILD_UNKNOWN: return new Say("请先构建游戏", "Peanuts 尚不知道此游戏的构建版本。构建一次后即可在线游玩。", Way.BUILD, "构建");
            case APP_SUSPENDED: return new Say("已被 Nextendo 拒绝", refused(reason), Way.NONE, null);
            case APP_BLOCKED: return new Say("Peanuts 在 Nextendo 上被禁止", user + " 的 Nextendo 账号禁止了 Peanuts。请在账号的应用列表中重新允许。", Way.NEXTENDO, NEXTENDO);
            case EMAIL_NOT_VERIFIED: return new Say("请在 Nextendo 确认邮箱", "在线游玩前需要在 Nextendo 确认电子邮箱。", Way.NEXTENDO, NEXTENDO);
            case DISCORD_NOT_LINKED: return new Say("Nextendo 要求绑定 Discord", "在线游玩前需要绑定 Discord 账号。", Way.NEXTENDO, NEXTENDO);
            case ACCOUNT_SUSPENDED: return new Say("账号已被 Nextendo 暂停", "Nextendo 已暂停 " + user + " 的账号，详情见 nextendo.network。", Way.NEXTENDO, NEXTENDO);
            case ACCOUNT_CLOSED: return new Say("Nextendo 账号已关闭", user + " 的 Nextendo 账号已关闭。请在 设置 › 用户 中连接另一个账号。", Way.NONE, null);
            case ACCOUNT_UNKNOWN: return new Say("请重新登录", "Nextendo 已无法识别 " + user + " 的账号。", Way.SIGN_IN_AGAIN, SIGN_IN_AGAIN);
            case ONLINE_ELSEWHERE: return new Say("正在其他设备在线", user + " 的 Nextendo 账号当前正在别处在线游玩。该游戏结束几分钟后即可在此使用。", Way.NONE, null);
            case ACCOUNT_REFUSED: return new Say("被 Nextendo 限制", "Nextendo 目前限制 " + user + " 的账号在线游玩，原因见 nextendo.network。", Way.NEXTENDO, NEXTENDO);
            case NO_GAME_TOKEN: return new Say("正在续期在线通行证", user + " 的在线通行证需要续期。Peanuts 会在联网时自动续期，之后游戏即可在线游玩。", Way.NONE, null);
            default: break;
        }
        if (mods > 0) return new Say("开启 Mod 或金手指时关闭",
                "在线游玩需要未启用 Mod 和金手指的游戏。" + (mods == SOME ? "" : mods == 1 ? "当前有 1 项开启。" : "当前有 " + mods + " 项开启。"), Way.MODS, "Mod 与金手指");
        if (reach != Reach.OK) return new Say(reach.pill, reach.line, Way.NONE, null);
        boolean named = account != null && !account.isEmpty();
        return new Say(named ? "以 " + account + " 在线游玩" : "在线游玩", "已可在线游玩" + (named ? "（" + account + "）" : "") + "。", Way.NONE, null);
    }
}
