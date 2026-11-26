package com.example.cineseat.model;

/**
 * Một ghế trong phòng chiếu. (x, y, w, h) là tọa độ bản đồ (world coordinates),
 * độc lập với kích thước màn hình, mức zoom hay độ dịch chuyển.
 */
public final class Seat {
    public final String id;
    public final char row;
    public final SeatType type;
    public final SeatStatus status;
    public final float x;
    public final float y;
    public final float w;
    public final float h;

    public Seat(String id, char row, SeatType type, SeatStatus status,
                float x, float y, float w, float h) {
        this.id = id;
        this.row = row;
        this.type = type;
        this.status = status;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public float centerX() {
        return x + w / 2f;
    }

    public float centerY() {
        return y + h / 2f;
    }

    /** Khoảng cách từ điểm (wx, wy) tới mép ghế; bằng 0 nếu điểm nằm trong ghế. */
    public float distanceTo(float wx, float wy) {
        float dx = Math.max(Math.max(x - wx, 0f), wx - (x + w));
        float dy = Math.max(Math.max(y - wy, 0f), wy - (y + h));
        return (float) Math.hypot(dx, dy);
    }
}
