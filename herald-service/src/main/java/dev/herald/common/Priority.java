package dev.herald.common;

public enum Priority {
    /** Bypasses quiet hours and digests. OTPs, fraud alerts, failed payments. */
    CRITICAL,
    NORMAL,
    LOW
}
