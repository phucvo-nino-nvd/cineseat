package com.example.cineseat.ui;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cineseat.R;
import com.example.cineseat.model.Seat;
import com.example.cineseat.model.SeatType;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Danh sách ghế đã chọn trong bottom sheet. Chỉ hiển thị; mọi thay đổi đi qua ViewModel. */
public class SelectedSeatAdapter extends RecyclerView.Adapter<SelectedSeatAdapter.Holder> {

    public interface Listener {
        void onLocate(@NonNull Seat seat);

        void onRemove(@NonNull Seat seat);
    }

    private final Listener listener;
    private final NumberFormat money = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
    private List<Seat> seats = new ArrayList<>();

    public SelectedSeatAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    // ponytail: notifyDataSetChanged vì tối đa 8 dòng; đổi sang ListAdapter + DiffUtil nếu danh sách dài.
    public void submit(@NonNull List<Seat> seats) {
        this.seats = seats;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_selected_seat, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Seat seat = seats.get(position);
        View row = holder.itemView;
        holder.id.setText(seat.id);
        TextViewCompat.setCompoundDrawableTintList(holder.id,
                ColorStateList.valueOf(ContextCompat.getColor(row.getContext(), colorRes(seat.type))));
        holder.detail.setText(row.getContext().getString(R.string.seat_row_detail,
                seat.type.label, money.format(seat.type.price)));
        holder.remove.setContentDescription(row.getContext().getString(R.string.action_remove_seat, seat.id));
        row.setOnClickListener(v -> listener.onLocate(seat));
        holder.remove.setOnClickListener(v -> listener.onRemove(seat));
    }

    @Override
    public int getItemCount() {
        return seats.size();
    }

    private static int colorRes(SeatType type) {
        switch (type) {
            case VIP:
                return R.color.seat_vip;
            case COUPLE:
                return R.color.seat_couple;
            default:
                return R.color.seat_normal;
        }
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView id;
        final TextView detail;
        final View remove;

        Holder(@NonNull View itemView) {
            super(itemView);
            id = itemView.findViewById(R.id.seat_id);
            detail = itemView.findViewById(R.id.seat_detail);
            remove = itemView.findViewById(R.id.btn_remove);
        }
    }
}
