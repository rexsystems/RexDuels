package me.rexsystems.rexDuels.util;

public final class TimeFormat {

    private TimeFormat() {
    }

    /**
     * 75 seconds becomes "1:15", 3725 becomes "1:02:05".
     */
    public static String clock(long seconds) {
        long value = Math.max(0, seconds);
        long hours = value / 3600;
        long minutes = (value % 3600) / 60;
        long secs = value % 60;
        if (hours > 0) {
            return String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, secs);
        }
        return String.format(java.util.Locale.ROOT, "%d:%02d", minutes, secs);
    }
}
