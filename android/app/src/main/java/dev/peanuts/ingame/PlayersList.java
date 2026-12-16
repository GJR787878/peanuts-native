package dev.peanuts.ingame;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.peanuts.local.RoomState;

/**
 * Peanuts Local: what the quick menu's Players tab (PlayersTab) shows of the room (dev.peanuts.local.RoomState): the rows in order, the line in the
 * list's place while there is no room, the tab's sentences, when each player was first seen ("Joined 4 min ago"), and the game's notification while
 * this device hosts (dev.peanuts.GameHold). Plain Java (no Android classes): PlayersListJvmTest runs it on the JVM.
 */
public final class PlayersList {
    private PlayersList() {}

    public static final String KEEP_ON = "Keep this screen on, or everyone leaves the room.";

    /** The module's disconnect reasons after phase=left (Peanuts Co-op coop.h COOP_DR_*, the values of nn::ldn::DisconnectReason); 0 is none */
    static final int BY_USER = 1, BY_SYSTEM = 2, DESTROYED_BY_USER = 3, DESTROYED_BY_SYSTEM = 4, REJECTED = 5, SIGNAL_LOST = 6;

    /** One player's row: the node, whether it is this device, whether the viewer (the host) may remove it */
    public static final class Row {
        public final RoomState.Node node;
        public final boolean self, removable;

        Row(RoomState.Node node, boolean self, boolean removable) { this.node = node; this.self = self; this.removable = removable; }

        /** The name as the game set it; a quiet stand-in when the game set none */
        public String name() { return node.name.isEmpty() ? "No name" : node.name; }
    }

    /** The rows while there is a room: the host first (node 0), then the others by node index; for the host Remove on every other row */
    public static List<Row> rows(RoomState r) {
        if (!r.inRoom()) return Collections.emptyList();
        List<Row> out = new ArrayList<>();
        RoomState.Node host = r.node(0);
        if (host != null) out.add(row(r, host));
        for (RoomState.Node n : r.nodes) if (n.index != 0) out.add(row(r, n));
        return out;
    }

    private static Row row(RoomState r, RoomState.Node n) {
        boolean self = n.index == r.self;
        return new Row(n, self, r.host && RoomState.OPEN.equals(r.phase) && n.index != 0 && !self);   // Bridge.localKick takes nodes 1..7
    }

    /** The line in the list's place, null while there is a room to list: why the room was left, else waiting for the game's local play */
    public static String state(RoomState r) {
        if (r.inRoom()) return null;
        if (RoomState.LEFT.equals(r.phase)) return reason(r.reason, r.host);
        return "Open the game's local play to see players here.";
    }

    /** Why the room was left, by the module's disconnect reason; host: this device hosted it */
    static String reason(int reason, boolean host) {
        switch (reason) {
            case BY_USER: return "You left the room.";
            case BY_SYSTEM: return "The connection to the room ended.";
            case DESTROYED_BY_USER: return host ? "You closed the room." : "The host closed the room.";
            case DESTROYED_BY_SYSTEM: return "The room closed.";
            case REJECTED: return "Removed by the host.";
            case SIGNAL_LOST: return "Lost the connection to the room. Is the host's screen on and on the same Wi-Fi?";
            default: return "Local play ended.";
        }
    }

    /** The list's heading: the host's own room, else the host's room by name */
    public static String heading(RoomState r) {
        if (r.host) return "In your room";
        RoomState.Node h = r.node(0);
        return h == null || h.name.isEmpty() ? "In the room" : h.name + "'s room";
    }

    /** "3 of 8" beside the heading, null while the room's size is not known */
    public static String count(RoomState r) { return r.max > 0 ? r.nodes.size() + " of " + r.max : null; }

    /** The sentence under the list */
    public static String note(RoomState r) {
        return r.host ? "移除玩家会将其踢出游戏会话，如同连接中断；对方可以重新加入。"
                : "离开房间请使用游戏自己的菜单。若房主游戏停止，房间会对所有人关闭。";
    }

    public static String ask(Row w) { return "将" + (w.node.name.isEmpty() ? "此玩家" : w.node.name) + "移出房间？"; }
    public static String removed(Row w) { return (w.node.name.isEmpty() ? "该玩家" : w.node.name) + " 已被移出房间。"; }
    public static String gone(Row w) { return (w.node.name.isEmpty() ? "该玩家" : w.node.name) + " 已离开房间。"; }
    public static String notRemoved(Row w) { return "无法移除" + (w.node.name.isEmpty() ? "此玩家" : w.node.name) + "，对方仍在房间中，请重试。"; }

    /** The same player: one node index can go to someone else once its player left */
    public static boolean same(RoomState.Node a, RoomState.Node b) { return a != null && b != null && a.index == b.index && a.address.equals(b.address) && a.name.equals(b.name); }

    // ---- When each player was first seen (T1): noted by the tab and by the game's notification (GameHold), so it is known before the tab opens ----

    private static final Map<String, Long> SEEN = new HashMap<>();   // a player (index, address, name) to when it was first seen (elapsedRealtime ms)

    /** Notes the room's players at now; a player who left is forgotten (a return, or another player on its node index, is a new join); no room: none */
    public static synchronized void seen(RoomState r, long now) {
        if (!r.inRoom()) { SEEN.clear(); return; }
        Set<String> here = new HashSet<>();
        for (RoomState.Node n : r.nodes) {
            here.add(id(n));
            SEEN.putIfAbsent(id(n), now);
        }
        SEEN.keySet().retainAll(here);
    }

    private static String id(RoomState.Node n) { return n.index + "\t" + n.address + "\t" + n.name; }

    /** "Joined 4 min ago" under another player's row on the host (T1); null for this device's own row, on a station (P5), and before the player was seen */
    public static synchronized String joined(RoomState r, Row w, long now) {
        Long at = r.host && !w.self ? SEEN.get(id(w.node)) : null;
        if (at == null) return null;
        long min = Math.max(0, now - at) / 60000;
        if (min < 1) return "刚刚加入";
        if (min < 60) return min + " 分钟前加入";
        return min < 120 ? "1 小时前加入" : min / 60 + " 小时前加入";
    }

    /** The game's notification while this device hosts an open room (P8): "2 of 8 players. Room code C1CH2" (no code: no LAN address); null: the normal text */
    public static String hosting(RoomState r, String code) {
        if (!r.host || !r.inRoom() || r.max < 1) return null;
        return count(r) + " 名玩家。" + (code != null ? "房间码 " + code : "");
    }

    /** Everything the tab shows of r, so the tab is built again only when it changed (a rebuild moves the controller's focus) */
    public static String key(RoomState r) {
        StringBuilder b = new StringBuilder().append(r.present).append(' ').append(r.host).append(' ').append(r.phase).append(' ').append(r.reason)
                .append(' ').append(r.port).append(' ').append(r.max).append(' ').append(r.self);
        for (RoomState.Node n : r.nodes) b.append('\n').append(n.index).append('\t').append(n.address).append('\t').append(n.name);
        return b.toString();
    }
}
