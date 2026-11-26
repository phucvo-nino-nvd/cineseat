package com.example.cineseat.model;

/**
 * Trạng thái cố định của ghế lấy từ dữ liệu. "Đang chọn" không nằm ở đây:
 * nó là trạng thái giao diện, được giữ riêng trong danh sách ghế đã chọn,
 * nên bỏ chọn luôn trả ghế về đúng trạng thái gốc.
 */
public enum SeatStatus {
    AVAILABLE,
    BOOKED
}
