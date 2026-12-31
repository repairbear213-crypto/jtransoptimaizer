package com.repair.jtransoptimizer.core;

public final class Log {
    public static void info(String message) {
        System.out.println("[JTransOptimizer] " + message);
    }

    public static void warn(String message, Throwable cause) {
        System.out.println("[JTransOptimizer] " + message + ": " + cause);
    }

    private Log() {
    }
}
