package com.cobrachris.fahrcockpit;

/** Pure, bounded crash summary. Never record exception messages or arguments. */
final class CrashSummary {
    private static final String APP_PREFIX = "com.cobrachris.fahrcockpit.";
    private CrashSummary() {}

    static String format(Throwable failure) {
        StringBuilder text = new StringBuilder();
        Throwable current = failure;
        for (int cause = 0; current != null && cause < 4; cause++) {
            text.append(current.getClass().getName()).append('\n');
            int count = 0;
            for (StackTraceElement frame : current.getStackTrace()) {
                String cls = frame.getClassName();
                if (cls.startsWith(APP_PREFIX)
                        || cls.startsWith("com.google.android.libraries.navigation.")
                        || cls.startsWith("com.google.android.gms.maps.")) {
                    text.append(cls).append('.').append(frame.getMethodName())
                        .append(':').append(frame.getLineNumber()).append('\n');
                    if (++count == 16) break;
                }
            }
            Throwable next = current.getCause();
            if (next == current) break;
            current = next;
        }
        return text.length() <= 8192 ? text.toString() : text.substring(0, 8192);
    }
}
