package com.example.jetblack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ClientState {
    private static final Map<UUID, Network.Sync> STATES = new HashMap<>();

    static void set(Network.Sync s) { STATES.put(s.id(), s); }
    static void clear() { STATES.clear(); }

    static boolean wearing(UUID id) {
        Network.Sync s = STATES.get(id);
        return s != null && s.wearing();
    }

    static boolean transformed(UUID id) {
        Network.Sync s = STATES.get(id);
        return s != null && s.transformed();
    }
}
