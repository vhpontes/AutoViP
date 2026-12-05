package io.github.vhpontes.autovip.storage;

import java.util.UUID;

/** A player's VIP: when it ends and whether it is still active. */
public record VipRecord(UUID uuid, String name, long expiresAt, boolean active) {

    public static final long DAY_MILLIS = 86_400_000L;

    /** Whole days left, rounded up; 0 when the VIP is inactive or over. */
    public long daysLeft(long now) {
        if (!active || expiresAt <= now) {
            return 0;
        }
        return (expiresAt - now + DAY_MILLIS - 1) / DAY_MILLIS;
    }
}
