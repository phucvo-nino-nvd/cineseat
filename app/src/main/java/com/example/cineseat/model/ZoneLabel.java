package com.example.cineseat.model;

/** Nhãn phân khu (THƯỜNG / VIP / GHẾ ĐÔI), đặt theo tọa độ bản đồ. */
public final class ZoneLabel {
    public final String text;
    public final float centerX;
    public final float centerY;

    public ZoneLabel(String text, float centerX, float centerY) {
        this.text = text;
        this.centerX = centerX;
        this.centerY = centerY;
    }
}
