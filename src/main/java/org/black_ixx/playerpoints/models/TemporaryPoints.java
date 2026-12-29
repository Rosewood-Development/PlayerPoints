package org.black_ixx.playerpoints.models;

public class TemporaryPoints {

    private final int amount;
    private final long expiresAt;

    public TemporaryPoints(int amount, long expiresAt) {
        this.amount = amount;
        this.expiresAt = expiresAt;
    }

    public int getAmount() {
        return this.amount;
    }

    public long getExpiresAt() {
        return this.expiresAt;
    }

}
