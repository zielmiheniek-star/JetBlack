package com.example.jetblack;

import java.util.*;

/** Dane efektow po stronie klienta (bez klas renderowania). */
public class TechState {
    static class Shot {
        final double x, y, z, vx, vy, vz;
        int age;
        Shot(Network.Shot s) {
            x = s.x(); y = s.y(); z = s.z(); vx = s.vx(); vy = s.vy(); vz = s.vz();
        }
    }

    static class Blast {
        final double x, y, z;
        int age;
        Blast(Network.Nova n) { x = n.x(); y = n.y(); z = n.z(); }
    }

    static final Map<Integer, Shot> SHOTS = new HashMap<>();
    static final Map<UUID, Integer> BEAMS = new HashMap<>();
    static final List<Blast> BLASTS = new ArrayList<>();

    static void beam(Network.BeamState s) {
        if (s.ticks() > 0) BEAMS.put(s.id(), s.ticks());
        else BEAMS.remove(s.id());
    }

    static void tick() {
        SHOTS.values().removeIf(s -> ++s.age > 32);
        BEAMS.replaceAll((id, t) -> t - 1);
        BEAMS.values().removeIf(t -> t <= 0);
        BLASTS.removeIf(b -> ++b.age > 16);
    }

    static void clear() {
        SHOTS.clear();
        BEAMS.clear();
        BLASTS.clear();
    }
}
