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

    static String[] route(String url) {
        if (LOADED) {
            try {
                return routeNative(url);
            } catch (UnsatisfiedLinkError ignored) {
            }
        }
        return null;
    }

    /** One instance per phone input view. Calls are serialized on the UI thread. */
    public static final class LoginAttempt {
        private int state;

        public int start() {
            if (LOADED) {
                try {
                    return state = startLoginNative(state);
                } catch (UnsatisfiedLinkError ignored) {
                }
            }
            return state = (state + 1) | Integer.MIN_VALUE;
        }

        public boolean finish(int attempt) {
            int finished = state;
            if (LOADED) {
                try {
                    finished = finishLoginNative(state, attempt);
                    return commit(finished);
                } catch (UnsatisfiedLinkError ignored) {
                }
            }
            return commit(state == attempt && state < 0 ? state & Integer.MAX_VALUE : state);
        }

        private boolean commit(int finished) {
            if (finished == state) {
                return false;
            }
            state = finished;
            return true;
        }

        public void cancel() {
            finish(state);
        }

        public long timeoutMillis() {
            if (LOADED) {
                try {
                    return loginTimeoutNative();
                } catch (UnsatisfiedLinkError ignored) {
                }
            }
            return 30_000;
        }
    }

    static String[] clipboard(String text, int[] spans, String[] links, int enabledStyles) {
        if (LOADED) {
            try {
                return clipboardNative(text, spans, links, enabledStyles);
            } catch (UnsatisfiedLinkError ignored) {
            }
        }
        return null;
    }

    private static native String[] clipboardNative(String text, int[] spans, String[] links, int enabledStyles);
    public static int firstFreeAccount(boolean[] activated) {
        if (LOADED) {
            try {
                return firstFreeAccountNative(activated);
            } catch (UnsatisfiedLinkError ignored) {
            }
        }
        for (int account = 0; account < activated.length; account++) {
            if (!activated[account]) {
                return account;
            }
        }
        return -1;
    }

    private static native int firstFreeAccountNative(boolean[] activated);
    private static native String[] routeNative(String url);
    private static native int startLoginNative(int previous);
    private static native int finishLoginNative(int state, int attempt);
    private static native int loginTimeoutNative();
    private static native String maskNative(String value);
    private static native String pluginNameNative(String filename);
    private static native int lineLimitNative(int lines);
}
