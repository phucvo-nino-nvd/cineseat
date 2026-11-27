package com.example.cineseat.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class ViewportTest {

    private static final float EPS = 1e-3f;
    private static final float CONTENT_W = 332f;
    private static final float CONTENT_H = 450f;
    private static final float VIEW_W = 1080f;
    private static final float VIEW_H = 1500f;

    private Viewport viewport;

    @Before
    public void setUp() {
        viewport = new Viewport();
        viewport.setSizes(CONTENT_W, CONTENT_H, VIEW_W, VIEW_H);
    }

    @Test
    public void resetFitsAndCentersContent() {
        float fit = Math.min(VIEW_W / CONTENT_W, VIEW_H / CONTENT_H);
        assertEquals(fit, viewport.getScale(), EPS);
        assertEquals(CONTENT_W / 2f, viewport.toWorldX(VIEW_W / 2f), EPS);
        assertEquals(CONTENT_H / 2f, viewport.toWorldY(VIEW_H / 2f), EPS);
    }

    @Test
    public void zoomKeepsFocusPointFixed() {
        viewport.zoomBy(2f, VIEW_W / 2f, VIEW_H / 2f);
        float fx = 400f;
        float fy = 700f;
        float worldX = viewport.toWorldX(fx);
        float worldY = viewport.toWorldY(fy);
        viewport.zoomBy(1.5f, fx, fy);
        assertEquals(worldX, viewport.toWorldX(fx), EPS);
        assertEquals(worldY, viewport.toWorldY(fy), EPS);
    }

    @Test
    public void zoomIsClampedToLimits() {
        viewport.zoomBy(100f, 500f, 500f);
        assertEquals(Viewport.MAX_ZOOM, viewport.getZoomLevel(), EPS);
        viewport.zoomBy(0.0001f, 500f, 500f);
        assertEquals(Viewport.MIN_ZOOM, viewport.getZoomLevel(), EPS);
    }

    @Test
    public void panCannotPushMapOffScreen() {
        viewport.zoomBy(3f, VIEW_W / 2f, VIEW_H / 2f);
        viewport.panBy(-100_000f, -100_000f);
        assertMapCoversView();
        viewport.panBy(100_000f, 100_000f);
        assertMapCoversView();
    }

    @Test
    public void screenWorldRoundTripAfterPanAndZoom() {
        viewport.zoomBy(2.5f, 300f, 900f);
        viewport.panBy(-120f, 80f);
        float wx = 123f;
        float wy = 234f;
        float sx = wx * viewport.getScale() + viewport.getTranslateX();
        float sy = wy * viewport.getScale() + viewport.getTranslateY();
        assertEquals(wx, viewport.toWorldX(sx), EPS);
        assertEquals(wy, viewport.toWorldY(sy), EPS);
    }

    /** Khi đã zoom lớn hơn màn hình, sơ đồ phải phủ kín view (không lộ khoảng trống ở mép). */
    private void assertMapCoversView() {
        float left = viewport.getTranslateX();
        float top = viewport.getTranslateY();
        float right = left + CONTENT_W * viewport.getScale();
        float bottom = top + CONTENT_H * viewport.getScale();
        assertTrue(left <= EPS && right >= VIEW_W - EPS);
        assertTrue(top <= EPS && bottom >= VIEW_H - EPS);
    }

    @Test
    public void resetAnimationTargetEqualsDefaultView() {
        float scale = viewport.getScale(), tx = viewport.getTranslateX(), ty = viewport.getTranslateY();
        viewport.zoomBy(3f, 100f, 200f);
        viewport.panBy(-150f, 80f);
        // Khung cuối của hiệu ứng Reset View đặt đúng góc nhìn mặc định.
        viewport.setTransform(viewport.getFitScale(), viewport.getFitTranslateX(), viewport.getFitTranslateY());
        assertEquals(scale, viewport.getScale(), 1e-4f);
        assertEquals(tx, viewport.getTranslateX(), 1e-3f);
        assertEquals(ty, viewport.getTranslateY(), 1e-3f);
    }

    @Test
    public void centerOnPutsPointInMiddleWhenNotNearEdge() {
        float wx = CONTENT_W / 2f, wy = CONTENT_H / 2f;
        viewport.centerOn(wx, wy, 2.5f);
        assertEquals(2.5f, viewport.getZoomLevel(), 1e-4f);
        assertEquals(VIEW_W / 2f, wx * viewport.getScale() + viewport.getTranslateX(), 1e-2f);
        assertEquals(VIEW_H / 2f, wy * viewport.getScale() + viewport.getTranslateY(), 1e-2f);
    }

    @Test
    public void centerOnCornerStaysInsidePanBounds() {
        viewport.centerOn(0f, 0f, 2.5f);
        // Góc trái trên không thể nằm giữa màn hình: pan bị chặn để mép sơ đồ không lọt vào trong view.
        assertEquals(0f, viewport.getTranslateX(), 1e-3f);
        assertEquals(0f, viewport.getTranslateY(), 1e-3f);
    }

    @Test
    public void rotationKeepsZoomAndCenterPoint() {
        // Zoom quanh giữa view để điểm giữa vẫn hợp lệ sau khi xoay (không bị giới hạn pan chặn).
        viewport.zoomBy(2f, VIEW_W / 2f, VIEW_H / 2f);
        float zoom = viewport.getZoomLevel();
        float cx = viewport.getCenterWorldX(), cy = viewport.getCenterWorldY();
        // Xoay: view đổi chiều, SeatMapView khôi phục bằng centerOn(điểm giữa cũ, mức zoom cũ).
        viewport.setSizes(CONTENT_W, CONTENT_H, VIEW_H, VIEW_W);
        viewport.centerOn(cx, cy, zoom);
        assertEquals(zoom, viewport.getZoomLevel(), 1e-4f);
        assertEquals(cx, viewport.getCenterWorldX(), 1e-2f);
        assertEquals(cy, viewport.getCenterWorldY(), 1e-2f);
    }
}
