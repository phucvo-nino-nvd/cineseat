package com.example.cineseat;

import static org.junit.Assert.assertEquals;

import com.example.cineseat.SeatViewModel.ToggleResult;
import com.example.cineseat.model.CinemaHall;
import com.example.cineseat.model.MockData;
import com.example.cineseat.model.Seat;
import com.example.cineseat.model.SeatStatus;
import com.example.cineseat.model.SeatType;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class SeatViewModelTest {

    private final CinemaHall hall = MockData.build();
    private final Set<SeatType> all = EnumSet.allOf(SeatType.class);

    @Test
    public void freeSeatIsSelectedAndSelectedSeatIsDeselected() {
        Seat seat = firstWith(SeatStatus.AVAILABLE, SeatType.VIP);
        assertEquals(ToggleResult.SELECTED, SeatViewModel.evaluate(new ArrayList<>(), seat, all));
        assertEquals(ToggleResult.DESELECTED, SeatViewModel.evaluate(List.of(seat.id), seat, all));
    }

    @Test
    public void bookedSeatCannotBeSelected() {
        Seat seat = firstWith(SeatStatus.BOOKED, SeatType.VIP);
        assertEquals(ToggleResult.BOOKED, SeatViewModel.evaluate(new ArrayList<>(), seat, all));
    }

    @Test
    public void hiddenTypeCannotBeSelectedButCanStillBeDeselected() {
        Seat seat = firstWith(SeatStatus.AVAILABLE, SeatType.VIP);
        Set<SeatType> vipHidden = EnumSet.of(SeatType.NORMAL, SeatType.COUPLE);
        assertEquals(ToggleResult.HIDDEN, SeatViewModel.evaluate(new ArrayList<>(), seat, vipHidden));
        assertEquals(ToggleResult.DESELECTED, SeatViewModel.evaluate(List.of(seat.id), seat, vipHidden));
    }

    @Test
    public void ninthSeatHitsLimit() {
        List<String> eight = Arrays.asList("A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8");
        Seat seat = firstWith(SeatStatus.AVAILABLE, SeatType.VIP);
        assertEquals(ToggleResult.LIMIT_REACHED, SeatViewModel.evaluate(eight, seat, all));
    }

    @Test
    public void totalPriceSumsSeatTypes() {
        // G7 là VIP (95.000), A1 là ghế thường (75.000), M4,M3 là ghế đôi (190.000).
        assertEquals(360_000, SeatViewModel.totalPrice(hall, Arrays.asList("G7", "A1", "M4,M3")));
        assertEquals(0, SeatViewModel.totalPrice(hall, new ArrayList<>()));
    }

    private Seat firstWith(SeatStatus status, SeatType type) {
        for (Seat seat : hall.seats) {
            if (seat.status == status && seat.type == type) {
                return seat;
            }
        }
        throw new AssertionError("no seat " + status + " " + type);
    }
}
