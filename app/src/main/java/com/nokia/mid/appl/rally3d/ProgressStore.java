package com.nokia.mid.appl.rally3d;

import android.content.Context;

public final class ProgressStore {
    private static final String PREF = "rally_progress";
    private ProgressStore() {}
    public static int completed(Context c) { return c.getSharedPreferences(PREF, 0).getInt("completed_stage", 0); }
    public static void complete(Context c, int stage) {
        int old = completed(c);
        if (stage > old) c.getSharedPreferences(PREF, 0).edit().putInt("completed_stage", Math.min(stage, 12)).apply();
    }
    public static boolean stageUnlocked(Context c, int stage) { return stage >= 1 && stage <= completed(c) + 1; }
    public static int carRequiredStage(int car) { return new int[]{0, 3, 6, 9}[Math.max(0, Math.min(3, car - 1))]; }
    public static boolean carUnlocked(Context c, int car) { return completed(c) >= carRequiredStage(car); }
}
