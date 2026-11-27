package com.example.cineseat.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Dữ liệu giả lập một phòng chiếu 161 ghế: hàng A–C ghế thường, D–K VIP, L–M ghế đôi.
 * Ghế đánh số từ phải sang trái. Trạng thái "đã đặt" sinh theo công thức cố định
 * để lần chạy nào cũng ra cùng một sơ đồ.
 */
public final class MockData {
    /** Hàng 14 ghế rộng 332 + lề 8 mỗi bên. */
    public static final float WIDTH = 348f;

    private static final float SEAT = 20f;
    private static final float COUPLE_SEAT = 44f;
    private static final float GAP = 4f;
    private static final float COUPLE_GAP = 20f;
    private static final float ROW_HEIGHT = 20f;
    private static final float ZONE_HEIGHT = 16f;
    private static final float PADDING = 8f;
    private static final float SCREEN_HEIGHT = 48f;
    private static final String ROWS = "ABCDEFGHIJKLM";

    private MockData() {
    }

    public static CinemaHall build() {
        List<Seat> seats = new ArrayList<>();
        List<ZoneLabel> zones = new ArrayList<>();
        float y = PADDING + SCREEN_HEIGHT;
        SeatType previousType = null;

        for (int r = 0; r < ROWS.length(); r++) {
            char row = ROWS.charAt(r);
            SeatType type = r < 3 ? SeatType.NORMAL : (r < 11 ? SeatType.VIP : SeatType.COUPLE);

            if (type != previousType) {
                if (previousType != null) {
                    y += GAP;
                }
                zones.add(new ZoneLabel(type.zoneLabel, WIDTH / 2f, y + ZONE_HEIGHT / 2f));
                y += ZONE_HEIGHT;
                previousType = type;
            }
            y += GAP;

            boolean couple = type == SeatType.COUPLE;
            int count = seatsInRow(row);
            float seatWidth = couple ? COUPLE_SEAT : SEAT;
            float gap = couple ? COUPLE_GAP : GAP;
            float x = (WIDTH - (count * seatWidth + (count - 1) * gap)) / 2f;

            for (int i = 0; i < count; i++) {
                int number = count - i;
                String id = couple
                        ? "" + row + (2 * number) + "," + row + (2 * number - 1)
                        : "" + row + number;
                seats.add(new Seat(id, row, type, statusFor(r, i + 1, count),
                        x, y, seatWidth, ROW_HEIGHT));
                x += seatWidth + gap;
            }
            y += ROW_HEIGHT;
        }
        return new CinemaHall(seats, zones, WIDTH, y + PADDING, PADDING);
    }

    private static int seatsInRow(char row) {
        switch (row) {
            case 'A':
                return 12;
            case 'L':
                return 4;
            case 'M':
                return 5;
            default:
                return 14;
        }
    }

    /** Khu giữa phòng (hàng E–I) kín chỗ hơn, như một suất chiếu thật. */
    private static SeatStatus statusFor(int rowIndex, int column, int count) {
        int hash = (rowIndex * 37 + column * 11 + rowIndex * column * 5) % 29;
        boolean middle = rowIndex >= 4 && rowIndex <= 8 && column >= 4 && column <= count - 3;
        boolean booked = middle ? hash < 18 : hash < 2;
        return booked ? SeatStatus.BOOKED : SeatStatus.AVAILABLE;
    }
}
