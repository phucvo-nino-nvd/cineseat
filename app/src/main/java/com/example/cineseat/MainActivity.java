package com.example.cineseat;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.lifecycle.ViewModelProvider;

import com.example.cineseat.model.Seat;
import com.example.cineseat.model.SeatType;
import com.example.cineseat.ui.SeatMapView;
import com.example.cineseat.ui.SelectedSeatAdapter;
import com.google.android.material.bottomsheet.BottomSheetBehavior;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private SeatViewModel viewModel;
    private Toast toast;
    private SeatMapView seatMap;
    private View filterBar;
    private TextView filterText;
    private View emptyView;
    /** Ô chú thích theo thứ tự {@link SeatType#values()}. */
    private BottomSheetBehavior<View> sheetBehavior;
    private SelectedSeatAdapter seatAdapter;
    private TextView sheetSeats;
    private TextView sheetTotal;
    private TextView sheetListTitle;
    private View sheetHandle;
    private View continueButton;
    private final NumberFormat money = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
    private final View[] legendItems = new View[SeatType.values().length];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewModel = new ViewModelProvider(this).get(SeatViewModel.class);

        seatMap = findViewById(R.id.seat_map);
        filterBar = findViewById(R.id.filter_bar);
        filterText = findViewById(R.id.filter_text);
        emptyView = findViewById(R.id.empty_view);

        seatMap.setHall(viewModel.hall);
        seatMap.setOnSeatTapListener(this::onSeatTapped);
        setUpLegend();
        setUpBottomSheet();

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_show_all).setOnClickListener(v -> viewModel.showAllTypes());
        findViewById(R.id.btn_reset_view).setOnClickListener(v -> seatMap.animateResetView());

        viewModel.getSelectedIds().observe(this, ids -> {
            seatMap.setSelectedIds(new HashSet<>(ids));
            renderSelection(ids);
        });
        viewModel.getHiddenTypes().observe(this, hidden -> renderFilter());
    }

    /** Bottom sheet: phần thu gọn luôn thấy (tóm tắt + Tiếp tục), kéo lên để xem/xoá/định vị từng ghế. */
    private void setUpBottomSheet() {
        View sheet = findViewById(R.id.bottom_sheet);
        View summary = findViewById(R.id.sheet_summary);
        View content = findViewById(R.id.content);
        sheetBehavior = BottomSheetBehavior.from(sheet);
        sheetSeats = findViewById(R.id.sheet_seats);
        sheetTotal = findViewById(R.id.sheet_total);
        sheetListTitle = findViewById(R.id.sheet_list_title);
        sheetHandle = findViewById(R.id.sheet_handle);
        continueButton = findViewById(R.id.btn_continue);

        // Chiều cao khi thu gọn = đúng phần tóm tắt; nội dung chính chừa chỗ để sơ đồ không bị che.
        summary.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int peek = v.getHeight();
            if (peek != sheetBehavior.getPeekHeight() || content.getPaddingBottom() != peek) {
                sheetBehavior.setPeekHeight(peek);
                content.post(() -> content.setPadding(0, 0, 0, peek));
            }
        });
        summary.setOnClickListener(v -> {
            if (sheetBehavior.isDraggable()) {
                sheetBehavior.setState(sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED
                        ? BottomSheetBehavior.STATE_COLLAPSED : BottomSheetBehavior.STATE_EXPANDED);
            }
        });

        seatAdapter = new SelectedSeatAdapter(new SelectedSeatAdapter.Listener() {
            @Override
            public void onLocate(@NonNull Seat seat) {
                sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
                seatMap.animateFocusOn(seat);
            }

            @Override
            public void onRemove(@NonNull Seat seat) {
                viewModel.removeSeat(seat.id);
            }
        });
        RecyclerView list = findViewById(R.id.selected_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(seatAdapter);

        continueButton.setOnClickListener(v -> {
            List<String> ids = viewModel.getSelectedIds().getValue();
            if (ids != null) {
                showMessage(getString(R.string.msg_continue, ids.size(),
                        money.format(viewModel.totalPrice(ids))));
            }
        });
    }

    /** Đồng bộ danh sách ghế đã chọn ra bottom sheet (chiều Canvas → danh sách). */
    private void renderSelection(List<String> ids) {
        List<Seat> seats = new ArrayList<>();
        for (String id : ids) {
            Seat seat = viewModel.hall.findById(id);
            if (seat != null) {
                seats.add(seat);
            }
        }
        seatAdapter.submit(seats);

        boolean empty = seats.isEmpty();
        sheetSeats.setText(empty ? getString(R.string.sheet_hint)
                : getString(R.string.sheet_seats, String.join(", ", ids)));
        sheetTotal.setVisibility(empty ? View.GONE : View.VISIBLE);
        sheetTotal.setText(money.format(viewModel.totalPrice(ids)) + "đ");
        sheetListTitle.setText(getString(R.string.sheet_list_title, seats.size(), SeatViewModel.MAX_SEATS));
        continueButton.setEnabled(!empty);
        sheetHandle.setVisibility(empty ? View.INVISIBLE : View.VISIBLE);
        sheetBehavior.setDraggable(!empty);
        if (empty) {
            sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        }
    }

    /** Bảng chú thích: mỗi loại ghế có màu, tên, giá; chạm vào để ẩn/hiện loại đó trên sơ đồ. */
    private void setUpLegend() {
        int[] ids = {R.id.legend_normal, R.id.legend_vip, R.id.legend_couple};
        int[] colors = {R.color.seat_normal, R.color.seat_vip, R.color.seat_couple};
        for (SeatType type : SeatType.values()) {
            View item = findViewById(ids[type.ordinal()]);
            TextView label = item.findViewById(R.id.legend_label);
            label.setText(type.label);
            TextViewCompat.setCompoundDrawableTintList(label,
                    ColorStateList.valueOf(ContextCompat.getColor(this, colors[type.ordinal()])));
            ((TextView) item.findViewById(R.id.legend_price)).setText(money.format(type.price) + "đ");
            item.setOnClickListener(v -> viewModel.toggleTypeVisibility(type));
            legendItems[type.ordinal()] = item;
        }
    }

    /** Đồng bộ bộ lọc ra sơ đồ, bảng chú thích, dòng "Đang ẩn" và thông báo khi không còn gì để hiện. */
    private void renderFilter() {
        Set<SeatType> visible = viewModel.getVisibleTypes();
        seatMap.setVisibleTypes(visible);

        List<String> hiddenLabels = new ArrayList<>();
        for (SeatType type : SeatType.values()) {
            boolean shown = visible.contains(type);
            View item = legendItems[type.ordinal()];
            item.setAlpha(shown ? 1f : 0.4f);
            item.setContentDescription(getString(R.string.legend_type_description, type.label,
                    money.format(type.price),
                    getString(shown ? R.string.legend_state_shown : R.string.legend_state_hidden)));
            if (!shown) {
                hiddenLabels.add(type.label);
            }
        }

        filterBar.setVisibility(hiddenLabels.isEmpty() ? View.GONE : View.VISIBLE);
        filterText.setText(getString(R.string.filter_hidden, String.join(", ", hiddenLabels)));
        emptyView.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void onSeatTapped(Seat seat) {
        switch (viewModel.toggleSeat(seat)) {
            case BOOKED:
                showMessage(getString(R.string.msg_seat_booked, seat.id));
                break;
            case HIDDEN:
                showMessage(getString(R.string.msg_type_hidden));
                break;
            case LIMIT_REACHED:
                showMessage(getString(R.string.msg_seat_limit, SeatViewModel.MAX_SEATS));
                break;
            default:
                break;
        }
    }

    /** Một Toast duy nhất: chạm liên tục không làm thông báo xếp hàng dài. */
    private void showMessage(String message) {
        if (toast != null) {
            toast.cancel();
        }
        toast = Toast.makeText(this, message, Toast.LENGTH_SHORT);
        toast.show();
    }
}
