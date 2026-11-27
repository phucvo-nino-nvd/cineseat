package com.example.cineseat.ui;

/**
 * Góc nhìn của sơ đồ: tỷ lệ {@code scale} và độ dịch {@code (tx, ty)}.
 * Java thuần (không phụ thuộc Android) để kiểm thử được bằng JUnit.
 *
 * <pre>
 *   bản đồ → màn hình:  sx = wx * scale + tx,   sy = wy * scale + ty
 *   màn hình → bản đồ:  wx = (sx - tx) / scale, wy = (sy - ty) / scale
 *   zoom quanh tâm (fx, fy) với hệ số f = scale' / scale:
 *                       tx' = fx - (fx - tx) * f,  ty' = fy - (fy - ty) * f
 * </pre>
 */
public final class Viewport {

    /** Giới hạn zoom, tính theo bội số của tỷ lệ "vừa khít màn hình". */
    public static final float MIN_ZOOM = 1f;
    public static final float MAX_ZOOM = 4f;

    private float contentWidth;
    private float contentHeight;
    private float viewWidth;
    private float viewHeight;

    private float fitScale = 1f;
    private float scale = 1f;
    private float tx;
    private float ty;

    /** Gọi khi dữ liệu hoặc kích thước view thay đổi; đưa góc nhìn về mặc định. */
    public void setSizes(float contentWidth, float contentHeight, float viewWidth, float viewHeight) {
        this.contentWidth = contentWidth;
        this.contentHeight = contentHeight;
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
        reset();
    }

    /** Góc nhìn mặc định: thấy trọn sơ đồ, căn giữa. */
    public void reset() {
        if (contentWidth <= 0 || contentHeight <= 0 || viewWidth <= 0 || viewHeight <= 0) {
            return;
        }
        fitScale = Math.min(viewWidth / contentWidth, viewHeight / contentHeight);
        scale = fitScale;
        tx = (viewWidth - contentWidth * scale) / 2f;
        ty = (viewHeight - contentHeight * scale) / 2f;
    }

    /** Đặt trực tiếp góc nhìn (dùng cho hiệu ứng Reset View, nội suy giữa hai góc nhìn hợp lệ). */
    public void setTransform(float scale, float tx, float ty) {
        this.scale = scale;
        this.tx = tx;
        this.ty = ty;
    }

    public float getFitScale() {
        return fitScale;
    }

    public float getFitTranslateX() {
        return (viewWidth - contentWidth * fitScale) / 2f;
    }

    public float getFitTranslateY() {
        return (viewHeight - contentHeight * fitScale) / 2f;
    }

    /**
     * Định vị: đưa điểm bản đồ (wx, wy) vào giữa màn hình ở mức zoom {@code zoomLevel}
     * (so với mặc định). Vẫn tuân theo giới hạn zoom và giới hạn pan.
     */
    public void centerOn(float wx, float wy, float zoomLevel) {
        scale = clamp(fitScale * zoomLevel, fitScale * MIN_ZOOM, fitScale * MAX_ZOOM);
        tx = viewWidth / 2f - wx * scale;
        ty = viewHeight / 2f - wy * scale;
        clampTranslation();
    }

    /** Kéo sơ đồ theo (dx, dy) pixel màn hình. */
    public void panBy(float dx, float dy) {
        tx += dx;
        ty += dy;
        clampTranslation();
    }

    /** Phóng to/thu nhỏ theo hệ số {@code factor}, giữ nguyên điểm bản đồ nằm dưới (focusX, focusY). */
    public void zoomBy(float factor, float focusX, float focusY) {
        float newScale = clamp(scale * factor, fitScale * MIN_ZOOM, fitScale * MAX_ZOOM);
        float f = newScale / scale;
        tx = focusX - (focusX - tx) * f;
        ty = focusY - (focusY - ty) * f;
        scale = newScale;
        clampTranslation();
    }

    public float toWorldX(float screenX) {
        return (screenX - tx) / scale;
    }

    public float toWorldY(float screenY) {
        return (screenY - ty) / scale;
    }

    public float getScale() {
        return scale;
    }

    public float getTranslateX() {
        return tx;
    }

    public float getTranslateY() {
        return ty;
    }

    /** Điểm bản đồ đang nằm giữa view (dùng để giữ góc nhìn khi xoay màn hình). */
    public float getCenterWorldX() {
        return toWorldX(viewWidth / 2f);
    }

    public float getCenterWorldY() {
        return toWorldY(viewHeight / 2f);
    }

    /** Mức zoom so với mặc định (1 = vừa khít màn hình). */
    public float getZoomLevel() {
        return scale / fitScale;
    }

    /**
     * Không cho kéo sơ đồ ra khỏi màn hình: sơ đồ nhỏ hơn view thì phải nằm trọn trong view,
     * lớn hơn view thì mép sơ đồ không được lọt vào trong view.
     */
    private void clampTranslation() {
        float overflowX = viewWidth - contentWidth * scale;
        float overflowY = viewHeight - contentHeight * scale;
        tx = clamp(tx, Math.min(0f, overflowX), Math.max(0f, overflowX));
        ty = clamp(ty, Math.min(0f, overflowY), Math.max(0f, overflowY));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
