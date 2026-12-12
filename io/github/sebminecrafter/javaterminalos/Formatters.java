package io.github.sebminecrafter.javaterminalos;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class Formatters {
    private Formatters() {
        throw new Error("Utility class");
    }

    private static final ZoneId DEFAULT_ZONE = ZoneId.systemDefault();

    /**
     * Formats an instant using a pattern similar to {@link java.text.SimpleDateFormat}.
     *
     * <p>Supported pattern symbols include:
     * <ul>
     *     <li>y : Year</li>
     *     <li>M : Month</li>
     *     <li>d : Day of month</li>
     *     <li>H : Hour (0-23)</li>
     *     <li>h : Hour (1-12)</li>
     *     <li>m : Minute</li>
     *     <li>s : Second</li>
     *     <li>S : Fraction of second</li>
     *     <li>a : AM/PM</li>
     *     <li>E : Day of week</li>
     *     <li>D : Day of year</li>
     *     <li>w : Week of year</li>
     *     <li>W : Week of month</li>
     *     <li>z : Time zone</li>
     *     <li>Z : Time zone offset</li>
     *     <li>X : ISO 8601 time zone offset</li>
     * </ul>
     *
     * <p>Uses the system default time zone and {@link Locale#US}.
     *
     * @param instant the instant to format
     * @param format the formatting pattern
     * @return the formatted instant
     * @throws NullPointerException if instant or format is null
     * @throws IllegalArgumentException if the pattern is invalid
     */
    public static String formatInstant(Instant instant, String format) {
        DateTimeFormatter formatter = DateTimeFormatter
                .ofPattern(format, Locale.US)
                .withZone(DEFAULT_ZONE);

        return formatter.format(instant);
    }

    /**
     * Formats a duration using a custom pattern.
     *
     * <p>Supported pattern symbols:
     * <ul>
     *     <li>D : Total days</li>
     *     <li>H : Total hours</li>
     *     <li>h : Hours component (0-23)</li>
     *     <li>m : Minutes component (0-59)</li>
     *     <li>s : Seconds component (0-59)</li>
     *     <li>S : Milliseconds component (0-999)</li>
     *     <li>n : Nanoseconds component (0-999999999)</li>
     * </ul>
     *
     * <p>Repeated symbols determine minimum padding width. For example,
     * {@code HH:mm:ss} produces {@code 01:02:03}.
     *
     * <p>Unlike date formatting, duration fields are elapsed-time based.
     * Negative durations are supported.
     *
     * @param duration the duration to format
     * @param format the formatting pattern
     * @return the formatted duration
     * @throws NullPointerException if duration or format is null
     * @throws IllegalArgumentException if the pattern contains unsupported symbols
     */
    public static String formatDuration(Duration duration, String format) {
        // Convert to an absolute duration for component calculations.
        long totalNanos = duration.toNanos();
        boolean negative = totalNanos < 0;

        long absNanos = Math.abs(totalNanos);

        long totalSeconds = absNanos / 1_000_000_000L;
        long totalMinutes = totalSeconds / 60;
        long totalHours = totalMinutes / 60;
        long totalDays = totalHours / 24;

        long hours = totalHours % 24;
        long minutes = totalMinutes % 60;
        long remainingSeconds = totalSeconds % 60;

        long milliseconds = (absNanos / 1_000_000L) % 1000;
        long nanoseconds = absNanos % 1_000_000_000L;

        StringBuilder result = new StringBuilder();

        if (negative) {
            result.append("-");
        }


        for (int i = 0; i < format.length();) {
            char c = format.charAt(i);

            // Handle quoted literals.
            if (c == '\'') {
                // Two consecutive quotes represent one literal apostrophe.
                if (i + 1 < format.length() && format.charAt(i + 1) == '\'') {
                    result.append('\'');
                    i += 2;
                    continue;
                }

                i++;

                boolean closed = false;

                while (i < format.length()) {
                    c = format.charAt(i);

                    if (c == '\'') {
                        // Two consecutive quotes inside a literal represent one apostrophe.
                        if (i + 1 < format.length() && format.charAt(i + 1) == '\'') {
                            result.append('\'');
                            i += 2;
                            continue;
                        }

                        i++;
                        closed = true;
                        break;
                    }

                    result.append(c);
                    i++;
                }

                if (!closed) {
                    throw new IllegalArgumentException("Unclosed quote in format");
                }

                continue;
            }

            // Non-letter characters are literal.
            if (!Character.isLetter(c)) {
                result.append(c);
                i++;
                continue;
            }

            int start = i;

            while (i < format.length() && format.charAt(i) == c) {
                i++;
            }

            int width = i - start;

            long value = switch (c) {
                case 'D' -> totalDays;
                case 'H' -> totalHours;
                case 'h' -> hours;
                case 'm' -> minutes;
                case 's' -> remainingSeconds;
                case 'S' -> milliseconds;
                case 'n' -> nanoseconds;
                default -> throw new IllegalArgumentException(
                        "Unsupported duration format character: " + c
                );
            };

            String formatStr = "%0" + width + "d";
            result.append(String.format(Locale.US, formatStr, value));
        }


        return result.toString();
    }
}
