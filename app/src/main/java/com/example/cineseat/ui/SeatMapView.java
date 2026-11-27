package com.example.cineseat.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Bundle;
import android.os.Parcelable;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.os.BundleCompat;

import com.example.cineseat.R;

import com.example.cineseat.model.CinemaHall;
import com.example.cineseat.model.Seat;
import com.example.cineseat.model.SeatStatus;
import com.example.cineseat.model.SeatType;
import com.example.cineseat.model.ZoneLabel;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Vẽ toàn bộ sơ đồ phòng chiếu trên một Canvas duy nhất.
 * Mọi hình được vẽ theo tọa độ bản đồ; {@link Viewport} đổi tọa độ bản đồ sang tọa độ màn hình.
 * Kéo một ngón để di chuyển, chụm hai ngón để phóng to/thu nhỏ quanh tâm hai ngón.
 */
public class SeatMapView extends View {

    private final int colorNormal;
    private final int colorVip;
    private final int colorCouple;
    private final int colorSelected;
    private final int colorBookedText;
    private final int colorBooked;
    private final int colorZoneText;
    private final int colorScreen;

    private static final int ALPHA_DIMMED = 38;
    private static final int ALPHA_DIMMED_SELECTED = 115;
    private static final float SEAT_RADIUS = 5f;
    private static final float SCREEN_HALF_WIDTH = 144f;

    private final Paint seatPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint seatTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint zonePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint screenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path screenPath = new Path();
    private final RectF glowRect = new RectF();
    private final Viewport viewport = new Viewport();
    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;
    private float lastFocusX;
    private float lastFocusY;
    /** Một animator cho cả Reset View lẫn định vị ghế: nội suy góc nhìn từ "from" tới "to". */
    private final ValueAnimator viewAnimator = ValueAnimator.ofFloat(0f, 1f);
    private final float[] animFrom = new float[3];
    private final float[] animTo = new float[3];
    private final Paint focusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Ghế vừa được định vị từ danh sách (vẽ viền nổi bật), -1 nếu không có. */
    private int focusedIndex = -1;
    private final RectF focusRect = new RectF();
    /** Góc nhìn cần giữ lại (mức zoom + điểm bản đồ ở giữa view) khi view đổi kích thước hoặc xoay. */
    private boolean viewportReady;
    private boolean hasKeptView;
    private float keptZoom;
    private float keptCenterX;
    private float keptCenterY;

    private final float seatTextBaseline;
    private final float zoneTextBaseline;

    private CinemaHall hall;
    private RectF[] seatRects = new RectF[0];
    private Set<String> selectedIds = Collections.emptySet();
    private Set<SeatType> visibleTypes = EnumSet.allOf(SeatType.class);
    private OnSeatTapListener seatTapListener;
    /** Độ nới quanh mép ghế khi chạm, tính bằng pixel màn hình (8dp). */
    private final float touchSlopPx;

    /** Báo ghế vừa được chạm; quyết định chọn/bỏ chọn thuộc về ViewModel, không nằm trong lớp vẽ. */
    public interface OnSeatTapListener {
        void onSeatTap(@NonNull Seat seat);
    }

    public SeatMapView(Context context) {
        this(context, null);
    }

    public SeatMapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        colorNormal = ContextCompat.getColor(context, R.color.seat_normal);
        colorVip = ContextCompat.getColor(context, R.color.seat_vip);
        colorCouple = ContextCompat.getColor(context, R.color.seat_couple);
        colorSelected = ContextCompat.getColor(context, R.color.seat_selected);
        colorBookedText = ContextCompat.getColor(context, R.color.seat_booked_text);
        colorBooked = ContextCompat.getColor(context, R.color.seat_booked);
        colorZoneText = ContextCompat.getColor(context, R.color.zone_text);
        colorScreen = ContextCompat.getColor(context, R.color.screen);

        seatTextPaint.setTextSize(7f);
        seatTextPaint.setTextAlign(Paint.Align.CENTER);
        seatTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
        Paint.FontMetrics seatMetrics = seatTextPaint.getFontMetrics();
        seatTextBaseline = -(seatMetrics.ascent + seatMetrics.descent) / 2f;

        zonePaint.setTextSize(9f);
        zonePaint.setTextAlign(Paint.Align.CENTER);
        zonePaint.setTypeface(Typeface.DEFAULT_BOLD);
        zonePaint.setLetterSpacing(0.14f);
        zonePaint.setColor(colorZoneText);
        Paint.FontMetrics zoneMetrics = zonePaint.getFontMetrics();
        zoneTextBaseline = -(zoneMetrics.ascent + zoneMetrics.descent) / 2f;

        screenPaint.setStyle(Paint.Style.STROKE);
        screenPaint.setStrokeWidth(3.5f);
        screenPaint.setStrokeCap(Paint.Cap.ROUND);
        screenPaint.setColor(colorScreen);

        touchSlopPx = 8f * getResources().getDisplayMetrics().density;
        focusPaint.setStyle(Paint.Style.STROKE);
        focusPaint.setStrokeWidth(2f);
        focusPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));

        viewAnimator.setDuration(320);
        viewAnimator.setInterpolator(new DecelerateInterpolator());
        viewAnimator.addUpdateListener(animation -> {
            float t = animation.getAnimatedFraction();
            viewport.setTransform(lerp(animFrom[0], animTo[0], t),
                    lerp(animFrom[1], animTo[1], t), lerp(animFrom[2], animTo[2], t));
            invalidate();
        });

        scaleDetector = new ScaleGestureDetector(context, new ScaleListener());
        gestureDetector = new GestureDetector(context, new PanListener());
    }

    /** Gán dữ liệu phòng chiếu. Hình học (RectF, Path, shader) chỉ dựng lại ở đây, không dựng trong onDraw. */
    public void setHall(@NonNull CinemaHall hall) {
        this.hall = hall;

        List<Seat> seats = hall.seats;
        seatRects = new RectF[seats.size()];
        for (int i = 0; i < seats.size(); i++) {
            Seat s = seats.get(i);
            seatRects[i] = new RectF(s.x, s.y, s.x + s.w, s.y + s.h);
        }

        float cx = hall.width / 2f;
        float top = hall.screenTop;
        screenPath.reset();
        screenPath.moveTo(cx - SCREEN_HALF_WIDTH, top + 32f);
        screenPath.quadTo(cx, top + 2f, cx + SCREEN_HALF_WIDTH, top + 32f);

        float glowY = top + 18f;
        glowRect.set(cx - 150f, glowY, cx + 150f, glowY + 30f);
        RadialGradient glow = new RadialGradient(cx, glowY, 150f,
                0x596096FF, 0x006096FF, Shader.TileMode.CLAMP);
        Matrix squash = new Matrix();
        squash.setScale(1f, 0.2f, cx, glowY);
        glow.setLocalMatrix(squash);
        glowPaint.setShader(glow);

        syncViewport();
        invalidate();
    }

    public void setSelectedIds(@NonNull Set<String> ids) {
        selectedIds = ids;
        if (focusedIndex >= 0 && !ids.contains(hall.seats.get(focusedIndex).id)) {
            focusedIndex = -1; // ghế đang được định vị vừa bị xoá khỏi danh sách
        }
        invalidate();
    }

    public void setVisibleTypes(@NonNull Set<SeatType> types) {
        visibleTypes = types;
        invalidate();
    }

    public void setOnSeatTapListener(@Nullable OnSeatTapListener listener) {
        seatTapListener = listener;
    }

    /**
     * Reset View: đưa sơ đồ về vị trí và tỷ lệ mặc định bằng chuyển động mượt.
     * Chỉ đổi góc nhìn, không đụng tới bộ lọc hay danh sách ghế đang chọn.
     */
    public void animateResetView() {
        if (hall == null) {
            return;
        }
        animateTo(viewport.getFitScale(), viewport.getFitTranslateX(), viewport.getFitTranslateY());
    }

    /** Định vị ghế: phóng to (ít nhất 2.5×) và đưa ghế vào giữa sơ đồ, kèm viền nổi bật. */
    public void animateFocusOn(@NonNull Seat seat) {
        if (hall == null) {
            return;
        }
        focusedIndex = hall.seats.indexOf(seat);
        focusRect.set(seatRects[focusedIndex]);
        focusRect.inset(-3f, -3f);
        viewAnimator.cancel();
        float fromScale = viewport.getScale();
        float fromX = viewport.getTranslateX();
        float fromY = viewport.getTranslateY();
        viewport.centerOn(seat.centerX(), seat.centerY(), Math.max(2.5f, viewport.getZoomLevel()));
        float toScale = viewport.getScale();
        float toX = viewport.getTranslateX();
        float toY = viewport.getTranslateY();
        viewport.setTransform(fromScale, fromX, fromY);
        animateTo(toScale, toX, toY);
    }

    private void animateTo(float scale, float tx, float ty) {
        viewAnimator.cancel();
        animFrom[0] = viewport.getScale();
        animFrom[1] = viewport.getTranslateX();
        animFrom[2] = viewport.getTranslateY();
        animTo[0] = scale;
        animTo[1] = tx;
        animTo[2] = ty;
        viewAnimator.start();
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        syncViewport();
    }

    /**
     * Báo kích thước sơ đồ và view cho Viewport. Lần đầu: góc nhìn mặc định (thấy trọn sơ đồ).
     * Các lần sau (xoay màn hình, bottom sheet đổi chiều cao): giữ mức zoom và điểm đang ở giữa.
     */
    private void syncViewport() {
        if (hall == null || getWidth() == 0 || getHeight() == 0) {
            return;
        }
        viewAnimator.cancel();
        if (viewportReady) {
            keepCurrentView();
        }
        viewport.setSizes(hall.width, hall.height, getWidth(), getHeight());
        if (hasKeptView) {
            viewport.centerOn(keptCenterX, keptCenterY, keptZoom);
            hasKeptView = false;
        }
        viewportReady = true;
    }

    private void keepCurrentView() {
        keptZoom = viewport.getZoomLevel();
        keptCenterX = viewport.getCenterWorldX();
        keptCenterY = viewport.getCenterWorldY();
        hasKeptView = true;
    }

    /** Xoay màn hình: lưu mức zoom và điểm đang ở giữa sơ đồ; khôi phục ở lần đo kích thước tiếp theo. */
    @Override
    protected Parcelable onSaveInstanceState() {
        Bundle state = new Bundle();
        state.putParcelable("super", super.onSaveInstanceState());
        if (viewportReady) {
            state.putFloat("zoom", viewport.getZoomLevel());
            state.putFloat("cx", viewport.getCenterWorldX());
            state.putFloat("cy", viewport.getCenterWorldY());
        }
        return state;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable state) {
        Bundle bundle = (Bundle) state;
        super.onRestoreInstanceState(BundleCompat.getParcelable(bundle, "super", Parcelable.class));
        if (bundle.containsKey("zoom")) {
            keptZoom = bundle.getFloat("zoom");
            keptCenterX = bundle.getFloat("cx");
            keptCenterY = bundle.getFloat("cy");
            hasKeptView = true;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (hall == null) {
            return false;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            viewAnimator.cancel();
        }
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN && getParent() != null) {
            // Không để view cha (bottom sheet, scroll) giành mất cử chỉ kéo/zoom.
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** Hai ngón: zoom quanh tâm hai ngón, đồng thời di chuyển theo tâm đó. */
    private final class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScaleBegin(@NonNull ScaleGestureDetector detector) {
            lastFocusX = detector.getFocusX();
            lastFocusY = detector.getFocusY();
            return true;
        }

        @Override
        public boolean onScale(@NonNull ScaleGestureDetector detector) {
            float fx = detector.getFocusX();
            float fy = detector.getFocusY();
            viewport.panBy(fx - lastFocusX, fy - lastFocusY);
            viewport.zoomBy(detector.getScaleFactor(), fx, fy);
            lastFocusX = fx;
            lastFocusY = fy;
            invalidate();
            return true;
        }
    }

    /** Một ngón: kéo sơ đồ. Bỏ qua khi đang zoom để không bị dịch hai lần. */
    private final class PanListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDown(@NonNull MotionEvent e) {
            return true;
        }

        @Override
        public boolean onScroll(@Nullable MotionEvent e1, @NonNull MotionEvent e2,
                                float distanceX, float distanceY) {
            if (scaleDetector.isInProgress()) {
                return false;
            }
            viewport.panBy(-distanceX, -distanceY);
            invalidate();
            return true;
        }

        /**
         * Hit-testing: đổi điểm chạm (tọa độ màn hình) sang tọa độ bản đồ bằng phép nghịch đảo
         * của Viewport, rồi tìm ghế tại đó. Vì luôn đi qua Viewport nên vẫn đúng sau khi pan/zoom.
         */
        @Override
        public boolean onSingleTapUp(@NonNull MotionEvent e) {
            float wx = viewport.toWorldX(e.getX());
            float wy = viewport.toWorldY(e.getY());
            Seat seat = hall.findSeatAt(wx, wy, touchSlopPx / viewport.getScale());
            if (seat != null && seatTapListener != null) {
                seatTapListener.onSeatTap(seat);
            }
            performClick();
            return true;
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (hall == null) {
            return;
        }
        canvas.save();
        canvas.translate(viewport.getTranslateX(), viewport.getTranslateY());
        canvas.scale(viewport.getScale(), viewport.getScale());

        canvas.drawRect(glowRect, glowPaint);
        canvas.drawPath(screenPath, screenPaint);

        List<ZoneLabel> zones = hall.zones;
        for (int i = 0; i < zones.size(); i++) {
            ZoneLabel z = zones.get(i);
            canvas.drawText(z.text, z.centerX, z.centerY + zoneTextBaseline, zonePaint);
        }

        List<Seat> seats = hall.seats;
        for (int i = 0; i < seats.size(); i++) {
            Seat seat = seats.get(i);
            boolean selected = selectedIds.contains(seat.id);
            boolean booked = seat.status == SeatStatus.BOOKED;
            int alpha = visibleTypes.contains(seat.type) ? 255
                    : (selected ? ALPHA_DIMMED_SELECTED : ALPHA_DIMMED);

            seatPaint.setColor(selected ? colorSelected : (booked ? colorBooked : colorFor(seat.type)));
            seatPaint.setAlpha(alpha);
            canvas.drawRoundRect(seatRects[i], SEAT_RADIUS, SEAT_RADIUS, seatPaint);

            seatTextPaint.setColor(booked && !selected ? colorBookedText : Color.WHITE);
            seatTextPaint.setAlpha(alpha);
            canvas.drawText(seat.id, seat.centerX(), seat.centerY() + seatTextBaseline, seatTextPaint);
        }

        if (focusedIndex >= 0) {
            canvas.drawRoundRect(focusRect, SEAT_RADIUS + 3f, SEAT_RADIUS + 3f, focusPaint);
        }

        canvas.restore();
    }

    private int colorFor(SeatType type) {
        switch (type) {
            case VIP:
                return colorVip;
            case COUPLE:
                return colorCouple;
            default:
                return colorNormal;
        }
    }
}
