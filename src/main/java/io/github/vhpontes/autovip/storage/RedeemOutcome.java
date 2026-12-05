package io.github.vhpontes.autovip.storage;

/** Result of trying to redeem a code. */
public record RedeemOutcome(Status status, int days, long expiresAt, String usedBy) {

    public enum Status {
        /** New VIP. */
        REDEEMED,
        /** The player was already VIP; the days were added to the end date. */
        EXTENDED,
        /** The code does not exist. */
        INVALID,
        /** The code was already redeemed. */
        USED
    }

    static RedeemOutcome invalid() {
        return new RedeemOutcome(Status.INVALID, 0, 0, null);
    }

    static RedeemOutcome used(String usedBy) {
        return new RedeemOutcome(Status.USED, 0, 0, usedBy);
    }

    static RedeemOutcome granted(boolean extended, int days, long expiresAt) {
        return new RedeemOutcome(extended ? Status.EXTENDED : Status.REDEEMED, days, expiresAt, null);
    }

    public boolean granted() {
        return status == Status.REDEEMED || status == Status.EXTENDED;
    }
}
