package com.example.jetblack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ClientState {
    private static final Map<UUID, Network.Sync> STATES = new HashMap<>();

    static void set(Network.Sync s) { STATES.put(s.id(), s); }
    private static final int[][] COOLDOWNS = new int[Forms.COUNT][3];

    static void clear() {
        STATES.clear();
        Lasers.clear();
        TechState.clear();
        for (int[] row : COOLDOWNS) java.util.Arrays.fill(row, 0);
    }

    static void cooldown(Network.Cooldown c) { COOLDOWNS[c.form()][c.slot()] = c.ticks(); }
    static int remaining(int form, int slot) { return COOLDOWNS[form][slot]; }

    static void tick() {
        for (int[] row : COOLDOWNS) {
            for (int i = 0; i < row.length; i++) if (row[i] > 0) row[i]--;
        }
    }

    static boolean wearing(UUID id) {
        Network.Sync s = STATES.get(id);
        return s != null && s.wearing();
    }

    static int form(UUID id) {
        Network.Sync s = STATES.get(id);
        return s == null ? Forms.HUMAN : s.form();
    }
}
