package com.route.lms.progress.service;

/** completed / total x 100, rounded to a whole number. */
public final class ProgressCalculator {

    private ProgressCalculator() {
    }

    public static int percent(long completed, long total) {
        return total == 0 ? 0 : (int) Math.round(completed * 100.0 / total);
    }
}
