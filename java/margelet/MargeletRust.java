package org.telegram.margelet;

import androidx.annotation.Keep;

@Keep
public final class MargeletRust {
    private static final String PLUGIN_EXTENSION = ".sba";
    private static final boolean LOADED = load();

    private MargeletRust() {
    }

    private static boolean load() {
        try {
            System.loadLibrary("margygram_core");
            return true;
        } catch (UnsatisfiedLinkError error) {
            return false;
        }
    }

    static String mask(String value) {
        if (LOADED) {
            try {
                String masked = maskNative(value);
                if (masked != null) {
                    return masked;
                }
            } catch (UnsatisfiedLinkError ignored) {
                // Older native libraries may lack this entry point.
            }
        }
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length();) {
            int codePoint = value.codePointAt(i);
            out.appendCodePoint(Character.isLetterOrDigit(codePoint) ? '•' : codePoint);
            i += Character.charCount(codePoint);
        }
        return out.toString();
    }

    public static String pluginName(String filename) {
        if (filename == null) {
            return null;
        }
        if (LOADED) {
            try {
                return pluginNameNative(filename);
            } catch (UnsatisfiedLinkError ignored) {
            }
        }
        int end = filename.length() - PLUGIN_EXTENSION.length();
        return end >= 0 && filename.regionMatches(true, end, PLUGIN_EXTENSION, 0, PLUGIN_EXTENSION.length())
                ? filename.substring(0, end) : null;
    }

    static int lineLimit(int lines) {
        if (LOADED) {
            try {
                return lineLimitNative(lines);
            } catch (UnsatisfiedLinkError ignored) {
            }
        }
        return lines <= 0 ? Integer.MAX_VALUE : lines;
    }

    private static native String maskNative(String value);
    private static native String pluginNameNative(String filename);
    private static native int lineLimitNative(int lines);
}
