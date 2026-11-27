package com.example.cineseat;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.cineseat.model.CinemaHall;
import com.example.cineseat.model.MockData;
import com.example.cineseat.model.Seat;
import com.example.cineseat.model.SeatStatus;
import com.example.cineseat.model.SeatType;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Nguồn trạng thái duy nhất cho Canvas, bộ lọc và bottom sheet.
 * Danh sách ghế đã chọn nằm trong {@link SavedStateHandle} nên không mất khi xoay màn hình
 * (kể cả khi hệ thống huỷ tiến trình rồi khôi phục).
 */
public class SeatViewModel extends ViewModel {

    public enum ToggleResult { SELECTED, DESELECTED, BOOKED, HIDDEN, LIMIT_REACHED }

    public static final int MAX_SEATS = 8;
    private static final String KEY_SELECTED = "selected_ids";
    private static final String KEY_HIDDEN_TYPES = "hidden_types";

    public final CinemaHall hall = MockData.build();

    /** Mã ghế đã chọn, theo thứ tự chọn, không trùng lặp. */
    private final MutableLiveData<ArrayList<String>> selectedIds;
    /** Tên các {@link SeatType} đang bị ẩn bởi bộ lọc. */
    private final MutableLiveData<ArrayList<String>> hiddenTypes;

    public SeatViewModel(@NonNull SavedStateHandle state) {
        selectedIds = state.getLiveData(KEY_SELECTED, new ArrayList<>());
        hiddenTypes = state.getLiveData(KEY_HIDDEN_TYPES, new ArrayList<>());
    }

    public LiveData<ArrayList<String>> getSelectedIds() {
        return selectedIds;
    }

    public LiveData<ArrayList<String>> getHiddenTypes() {
        return hiddenTypes;
    }

    /** Xoá một ghế khỏi danh sách đã chọn (nút xoá ở bottom sheet). */
    public void removeSeat(@NonNull String id) {
        ArrayList<String> next = new ArrayList<>(valueOf(selectedIds));
        if (next.remove(id)) {
            selectedIds.setValue(next);
        }
    }

    /** Tổng tiền các ghế đã chọn (VND). */
    static int totalPrice(CinemaHall hall, List<String> ids) {
        int total = 0;
        for (String id : ids) {
            Seat seat = hall.findById(id);
            if (seat != null) {
                total += seat.type.price;
            }
        }
        return total;
    }

    public int totalPrice(List<String> ids) {
        return totalPrice(hall, ids);
    }

    /** Bộ lọc: ẩn loại ghế đang hiện, hoặc hiện lại loại ghế đang ẩn. Ghế đã chọn được giữ nguyên. */
    public void toggleTypeVisibility(@NonNull SeatType type) {
        ArrayList<String> next = new ArrayList<>(valueOf(hiddenTypes));
        if (!next.remove(type.name())) {
            next.add(type.name());
        }
        hiddenTypes.setValue(next);
    }

    /** Xóa điều kiện lọc, hiện lại toàn bộ sơ đồ. */
    public void showAllTypes() {
        hiddenTypes.setValue(new ArrayList<>());
    }

    public Set<SeatType> getVisibleTypes() {
        Set<SeatType> visible = EnumSet.allOf(SeatType.class);
        for (String name : valueOf(hiddenTypes)) {
            visible.remove(SeatType.valueOf(name));
        }
        return visible;
    }

    /** Chọn hoặc bỏ chọn một ghế. Trả về kết quả để giao diện báo cho người dùng khi không chọn được. */
    public ToggleResult toggleSeat(@NonNull Seat seat) {
        ArrayList<String> current = valueOf(selectedIds);
        ToggleResult result = evaluate(current, seat, getVisibleTypes());
        if (result == ToggleResult.SELECTED || result == ToggleResult.DESELECTED) {
            ArrayList<String> next = new ArrayList<>(current);
            if (result == ToggleResult.SELECTED) {
                next.add(seat.id);
            } else {
                next.remove(seat.id);
            }
            selectedIds.setValue(next);
        }
        return result;
    }

    /**
     * Quy tắc chọn ghế (hàm thuần, có unit test). Ghế đang chọn luôn bỏ chọn được,
     * kể cả khi loại ghế của nó vừa bị ẩn bởi bộ lọc.
     */
    static ToggleResult evaluate(List<String> selected, Seat seat, Set<SeatType> visibleTypes) {
        if (selected.contains(seat.id)) {
            return ToggleResult.DESELECTED;
        }
        if (seat.status == SeatStatus.BOOKED) {
            return ToggleResult.BOOKED;
        }
        if (!visibleTypes.contains(seat.type)) {
            return ToggleResult.HIDDEN;
        }
        if (selected.size() >= MAX_SEATS) {
            return ToggleResult.LIMIT_REACHED;
        }
        return ToggleResult.SELECTED;
    }

    private static ArrayList<String> valueOf(LiveData<ArrayList<String>> data) {
        ArrayList<String> value = data.getValue();
        return value != null ? value : new ArrayList<>();
    }
}
