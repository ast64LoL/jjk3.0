package com.jjk;

/** Данные, которые сервер присылает клиенту для отрисовки интерфейса. */
public final class ClientState {
    private ClientState() {}

    public static Technique technique;
    public static float energy;
    public static float costMult = 1f;
    public static boolean infinity;
    public static boolean sixEyes;
    public static int[] cooldowns = new int[0];

    // вспышка/затемнение экрана
    public static int flashColor;
    public static int flashTicks;
    public static int flashMax = 1;
}
