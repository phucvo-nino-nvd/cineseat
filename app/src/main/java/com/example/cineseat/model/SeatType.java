package com.example.cineseat.model;

/** Loại ghế: tên hiển thị, nhãn phân khu trên sơ đồ và giá vé (VND). */
public enum SeatType {
    NORMAL("Thường", "THƯỜNG", 75_000),
    VIP("VIP", "VIP", 95_000),
    COUPLE("Ghế đôi", "GHẾ ĐÔI", 190_000);

    public final String label;
    public final String zoneLabel;
    public final int price;

    SeatType(String label, String zoneLabel, int price) {
        this.label = label;
        this.zoneLabel = zoneLabel;
        this.price = price;
    }
}
