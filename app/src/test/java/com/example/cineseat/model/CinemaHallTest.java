package com.example.cineseat.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class CinemaHallTest {

    private final CinemaHall hall = MockData.build();

    @Test
    public void seatCountIsWithinExamRange() {
        int count = hall.seats.size();
        assertTrue("seat count " + count, count >= 150 && count <= 250);
    }

    @Test
    public void seatIdsAreUnique() {
        Set<String> ids = new HashSet<>();
        for (Seat seat : hall.seats) {
            assertTrue("duplicate " + seat.id, ids.add(seat.id));
        }
    }

    @Test
    public void hasThreeZoneLabels() {
        assertEquals(3, hall.zones.size());
    }

    @Test
    public void hitTestFindsSeatAtCenterAndNearEdge() {
        Seat g7 = hall.findById("G7");
        assertSame(g7, hall.findSeatAt(g7.centerX(), g7.centerY(), 2f));
        // 1.5 đơn vị bên trái G7, nằm trong khe giữa G7 và G8: G7 gần hơn nên vẫn trúng G7.
        assertSame(g7, hall.findSeatAt(g7.x - 1.5f, g7.centerY(), 2f));
    }

    @Test
    public void hitTestMissesOutsideMap() {
        assertNull(hall.findSeatAt(-50f, -50f, 2f));
    }
}
