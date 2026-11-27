package com.example.cineseat;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.cineseat.model.Seat;
import com.example.cineseat.ui.SeatMapView;

import java.util.HashSet;

public class MainActivity extends AppCompatActivity {

    private SeatViewModel viewModel;
    private Toast toast;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewModel = new ViewModelProvider(this).get(SeatViewModel.class);

        SeatMapView seatMap = findViewById(R.id.seat_map);
        seatMap.setHall(viewModel.hall);
        seatMap.setVisibleTypes(viewModel.getVisibleTypes());
        seatMap.setOnSeatTapListener(this::onSeatTapped);

        viewModel.getSelectedIds().observe(this, ids -> seatMap.setSelectedIds(new HashSet<>(ids)));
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
