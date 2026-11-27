package com.example.cineseat.ui;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.example.cineseat.model.CinemaHall;
import com.example.cineseat.model.MockData;
import com.example.cineseat.model.Seat;

import org.junit.Test;

/** Hit-testing phải đúng sau Pan/Zoom: chạm vào vị trí ghế trên màn hình → đúng ghế đó. */
public class HitTestAfterTransformTest {

    private static final float SLOP_PX = 8f * 2.75f; // 8dp trên màn hình mật độ 2.75

    @Test
    public void tapHitsSameSeatAfterPanAndZoom() {
        CinemaHall hall = MockData.build();
        Viewport viewport = new Viewport();
        viewport.setSizes(hall.width, hall.height, 1080f, 1400f);
        viewport.zoomBy(3f, 200f, 900f);
        viewport.panBy(-260f, 140f);

        Seat g7 = hall.findById("G7");
        float sx = g7.centerX() * viewport.getScale() + viewport.getTranslateX();
        float sy = g7.centerY() * viewport.getScale() + viewport.getTranslateY();
        assertSame(g7, tap(hall, viewport, sx, sy));

        // Chạm lệch sát mép trái của G7 (nằm trong khe giữa G7 và G8) vẫn phải trúng G7.
        float edgeX = g7.x * viewport.getScale() + viewport.getTranslateX() - 3f;
        assertSame(g7, tap(hall, viewport, edgeX, sy));
    }

    @Test
    public void tapOnEmptyAreaHitsNothing() {
        CinemaHall hall = MockData.build();
        Viewport viewport = new Viewport();
        viewport.setSizes(hall.width, hall.height, 1080f, 1400f);
        assertNull(tap(hall, viewport, 5f, 5f));
    }

    /** Cùng phép tính như SeatMapView.onSingleTapUp. */
    private static Seat tap(CinemaHall hall, Viewport viewport, float sx, float sy) {
        return hall.findSeatAt(viewport.toWorldX(sx), viewport.toWorldY(sy), SLOP_PX / viewport.getScale());
    }
}
