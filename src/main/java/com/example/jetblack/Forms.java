package com.example.jetblack;

public class Forms {
    public static final int HUMAN = 0;
    public static final int KWARCOR = 1;
    public static final int FURKOT = 2;
    public static final int KAMILOUS = 3;
    public static final int CRIOSISIAN = 4;
    public static final int GOO = 5;
    public static final int GIGA = 6;
    public static final int COUNT = 7;
    public static final String[] NAMES = {"human", "kwarcor", "furkot", "kamilous", "criosisian", "goolocesapien", "gigantamax"};
    /** Czas odnowienia atakow Z, X, C w tickach (20 = 1 sekunda). */
    public static final int[][] COOLDOWNS = {
            {0, 0, 0}, {40, 160, 400}, {40, 160, 400}, {120, 120, 200}, {10, 300, 400}, {40, 20, 40}, {60, 200, 300}};
}
