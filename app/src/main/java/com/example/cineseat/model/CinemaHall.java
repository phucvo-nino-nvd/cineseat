package com.example.cineseat.model;

import java.util.Collections;
import java.util.List;

/** Toàn bộ dữ liệu một phòng chiếu theo tọa độ bản đồ. Lớp vẽ chỉ đọc từ đây. */
public final class CinemaHall {
    public final List<Seat> seats;
    public final List<ZoneLabel> zones;
    public final float width;
    public final float height;
    /** Mép trên của dải màn hình chiếu. */
    public final float screenTop;

    CinemaHall(List<Seat> seats, List<ZoneLabel> zones, float width, float height, float screenTop) {
        this.seats = Collections.unmodifiableList(seats);
        this.zones = Collections.unmodifiableList(zones);
        this.width = width;
        this.height = height;
        this.screenTop = screenTop;
    }

    /**
     * Hit-test theo tọa độ bản đồ. Điểm nằm trong ghế thì trả ngay ghế đó; nếu không,
     * trả ghế gần nhất trong phạm vi {@code slop} (chạm gần mép vẫn trúng), không có thì null.
     */
    public Seat findSeatAt(float wx, float wy, float slop) {
        Seat best = null;
        float bestDistance = slop;
        for (int i = 0; i < seats.size(); i++) {
            Seat seat = seats.get(i);
            float d = seat.distanceTo(wx, wy);
            if (d == 0f) {
                return seat;
            }
            if (d <= bestDistance) {
                best = seat;
                bestDistance = d;
            }
        }
        return best;
    }

    public Seat findById(String id) {
        for (int i = 0; i < seats.size(); i++) {
            if (seats.get(i).id.equals(id)) {
                return seats.get(i);
            }
        }
        return null;
    }
}
