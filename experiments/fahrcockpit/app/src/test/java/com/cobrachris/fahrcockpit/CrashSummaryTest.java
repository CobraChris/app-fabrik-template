package com.cobrachris.fahrcockpit;

import org.junit.Test;
import static org.junit.Assert.*;

public class CrashSummaryTest {
    @Test public void excludesMessagesAndUnrelatedStackFrames() {
        RuntimeException failure = new RuntimeException("PRIVATE GPS/API KEY");
        failure.setStackTrace(new StackTraceElement[] {
            new StackTraceElement("com.cobrachris.fahrcockpit.Cockpit", "refresh", "Cockpit.java", 42),
            new StackTraceElement("external.Private", "secret", "Secret.java", 1)
        });
        String text = CrashSummary.format(failure);
        assertTrue(text.contains("RuntimeException"));
        assertTrue(text.contains("Cockpit.refresh:42"));
        assertFalse(text.contains("PRIVATE"));
        assertFalse(text.contains("external.Private"));
    }
    @Test public void boundsCauseAndFrameCount() {
        RuntimeException failure = new RuntimeException("private");
        StackTraceElement[] frames = new StackTraceElement[1000];
        for (int i = 0; i < frames.length; i++)
            frames[i] = new StackTraceElement("com.cobrachris.fahrcockpit.Cockpit", "refresh", "File", i);
        failure.setStackTrace(frames);
        assertTrue(CrashSummary.format(failure).split("\n").length <= 17);
    }
}
