package io.github.vhpontes.autovip.storage;

/** A VIP code and, once used, who redeemed it. */
public record VipCode(String code, int days, long createdAt,
                      String redeemedBy, String redeemedName, Long redeemedAt) {

    public boolean redeemed() {
        return redeemedBy != null;
    }
}
