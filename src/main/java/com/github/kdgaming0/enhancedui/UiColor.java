package com.github.kdgaming0.enhancedui;

import java.util.HexFormat;
import java.util.Locale;

/** Color math and hex codes for {@code UiColorPicker}. Does not use Minecraft code. */
public final class UiColor {

    private UiColor() {}

    /** Hue, saturation and brightness, each from 0 to 1. */
    public record Hsv(float hue, float saturation, float brightness) {

        /** Returns {@code 0xRRGGBB}. */
        public int toRgb() {
            return hsvToRgb(hue, saturation, brightness);
        }

        /**
         * Takes over the color of {@code rgb}. Greys have no hue and black has no saturation either, so
         * those are kept, and a color can be dragged through them without losing its hue.
         */
        public Hsv withRgb(int rgb) {
            float red = ((rgb >> 16) & 0xFF) / 255f;
            float green = ((rgb >> 8) & 0xFF) / 255f;
            float blue = (rgb & 0xFF) / 255f;
            float max = Math.max(red, Math.max(green, blue));
            float range = max - Math.min(red, Math.min(green, blue));
            if (max == 0) {
                return new Hsv(hue, saturation, 0);
            }
            if (range == 0) {
                return new Hsv(hue, 0, max);
            }
            float sector;
            if (max == red) {
                sector = (green - blue) / range + (green < blue ? 6 : 0);
            } else if (max == green) {
                sector = (blue - red) / range + 2;
            } else {
                sector = (red - green) / range + 4;
            }
            return new Hsv(sector / 6, range / max, max);
        }
    }

    /** Converts HSV (each in {@code [0, 1]}) to {@code 0xRRGGBB} without allocating an {@link Hsv}. */
    public static int hsvToRgb(float hue, float saturation, float brightness) {
        float sector = hue * 6 % 6;
        float chroma = brightness * saturation;
        float second = chroma * (1 - Math.abs(sector % 2 - 1));
        float low = brightness - chroma;
        return switch ((int) sector) {
            case 0 -> pack(chroma, second, 0, low);
            case 1 -> pack(second, chroma, 0, low);
            case 2 -> pack(0, chroma, second, low);
            case 3 -> pack(0, second, chroma, low);
            case 4 -> pack(second, 0, chroma, low);
            default -> pack(chroma, 0, second, low);
        };
    }

    private static int pack(float red, float green, float blue, float low) {
        return Math.round((red + low) * 255) << 16
                | Math.round((green + low) * 255) << 8
                | Math.round((blue + low) * 255);
    }

    /** Moves red, green and blue towards {@code other} by {@code amount}, from 0 to 1. Keeps the opacity. */
    public static int mix(int argb, int other, float amount) {
        return (argb & 0xFF000000)
                | mixPart(argb >> 16, other >> 16, amount) << 16
                | mixPart(argb >> 8, other >> 8, amount) << 8
                | mixPart(argb, other, amount);
    }

    private static int mixPart(int from, int to, float amount) {
        return Math.round((from & 0xFF) * (1 - amount) + (to & 0xFF) * amount);
    }

    /** {@code #RRGGBB}, or {@code #AARRGGBB} with opacity. */
    public static String toHex(int color, boolean withOpacity) {
        return withOpacity
                ? String.format(Locale.ROOT, "#%08X", color)
                : String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF);
    }

    /**
     * Reads 6 hex digits, or also 8 with opacity, with or without {@code #}. Returns an opaque color
     * for 6 digits, and null for anything else.
     */
    public static Integer parseHex(String text, boolean withOpacity) {
        String digits = text.trim();
        if (digits.startsWith("#")) {
            digits = digits.substring(1);
        }
        int count = digits.length();
        if ((count != 6 && !(withOpacity && count == 8)) || !digits.chars().allMatch(HexFormat::isHexDigit)) {
            return null;
        }
        int color = HexFormat.fromHexDigits(digits);
        return count == 6 ? 0xFF000000 | color : color;
    }
}
