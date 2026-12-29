package org.black_ixx.playerpoints.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeUtils {

    private static final Pattern DURATION_PART = Pattern.compile("(\\d+)([smhdw])", Pattern.CASE_INSENSITIVE);

    private TimeUtils() { }

    public static long parseDurationMillis(String input) {
        if (input == null || input.isEmpty())
            return -1;

        Matcher matcher = DURATION_PART.matcher(input);
        long total = 0;
        int end = 0;
        while (matcher.find()) {
            if (matcher.start() != end)
                return -1;

            long value;
            try {
                value = Long.parseLong(matcher.group(1));
            } catch (NumberFormatException e) {
                return -1;
            }

            long multiplier;
            switch (Character.toLowerCase(matcher.group(2).charAt(0))) {
                case 's': multiplier = 1000L; break;
                case 'm': multiplier = 60_000L; break;
                case 'h': multiplier = 3_600_000L; break;
                case 'd': multiplier = 86_400_000L; break;
                case 'w': multiplier = 604_800_000L; break;
                default: return -1;
            }

            try {
                total = Math.addExact(total, Math.multiplyExact(value, multiplier));
            } catch (ArithmeticException e) {
                return -1;
            }
            end = matcher.end();
        }

        return end == input.length() && total > 0 ? total : -1;
    }

    public static String formatTimestamp(long timestamp) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.ROOT);
        formatter.setTimeZone(TimeZone.getDefault());
        return formatter.format(new Date(timestamp));
    }

}
