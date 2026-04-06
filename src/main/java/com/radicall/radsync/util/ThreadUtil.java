package com.radicall.radsync.util;

/**
 *
 * @author Mark
 */
public class ThreadUtil {

    /**
     * Pause the Thread Execution by the number of milliseconds provided in the
     * parameter.
     *
     * @param milliseconds
     */
    public static void pause(int milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
