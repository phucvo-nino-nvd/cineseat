package com.example.cineseat.ui;

import android.content.Context;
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
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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
 * Mọi hình được vẽ theo tọa độ bản đồ; {@link #viewMatrix} đổi tọa độ bản đồ sang tọa độ màn hình.
 */
public class SeatMapView extends View {

    private static final int COLOR_NORMAL = 0xFF14B87E;
    private static final int COLOR_VIP = 0xFFF2B13A;
    private static final int COLOR_COUPLE = 0xFFEE3D5B;
    private static final int COLOR_SELECTED = 0xFF4338CA;
    private static final int COLOR_BOOKED = 0xFFE4E4E7;
    private static final int COLOR_BOOKED_TEXT = 0xFFB4B4BB;
    private static final int COLOR_ZONE_TEXT = 0xFF71717A;
    private static final int COLOR_SCREEN = 0xFF27272A;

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
    private final Matrix viewMatrix = new Matrix();

    private final float seatTextBaseline;
    private final float zoneTextBaseline;

    private CinemaHall hall;
    private RectF[] seatRects = new RectF[0];
    private Set<String> selectedIds = Collections.emptySet();
    private Set<SeatType> visibleTypes = EnumSet.allOf(SeatType.class);

    public SeatMapView(Context context) {
        this(context, null);
    }

    public SeatMapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        seatTextPaint.setTextSize(7f);
        seatTextPaint.setTextAlign(Paint.Align.CENTER);
        seatTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
        Paint.FontMetrics seatMetrics = seatTextPaint.getFontMetrics();
        seatTextBaseline = -(seatMetrics.ascent + seatMetrics.descent) / 2f;

        zonePaint.setTextSize(9f);
        zonePaint.setTextAlign(Paint.Align.CENTER);
        zonePaint.setTypeface(Typeface.DEFAULT_BOLD);
        zonePaint.setLetterSpacing(0.14f);
        zonePaint.setColor(COLOR_ZONE_TEXT);
        Paint.FontMetrics zoneMetrics = zonePaint.getFontMetrics();
        zoneTextBaseline = -(zoneMetrics.ascent + zoneMetrics.descent) / 2f;

        screenPaint.setStyle(Paint.Style.STROKE);
        screenPaint.setStrokeWidth(3.5f);
        screenPaint.setStrokeCap(Paint.Cap.ROUND);
        screenPaint.setColor(COLOR_SCREEN);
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

        fitToView();
        invalidate();
    }

    public void setSelectedIds(@NonNull Set<String> ids) {
        selectedIds = ids;
        invalidate();
    }

    public void setVisibleTypes(@NonNull Set<SeatType> types) {
        visibleTypes = types;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        fitToView();
    }

    /** Góc nhìn mặc định: thấy trọn sơ đồ, căn giữa view. */
    private void fitToView() {
        if (hall == null || getWidth() == 0 || getHeight() == 0) {
            return;
        }
        float scale = Math.min(getWidth() / hall.width, getHeight() / hall.height);
        viewMatrix.setScale(scale, scale);
        viewMatrix.postTranslate((getWidth() - hall.width * scale) / 2f,
                (getHeight() - hall.height * scale) / 2f);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (hall == null) {
            return;
        }
        canvas.save();
        canvas.concat(viewMatrix);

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

            seatPaint.setColor(selected ? COLOR_SELECTED : (booked ? COLOR_BOOKED : colorFor(seat.type)));
            seatPaint.setAlpha(alpha);
            canvas.drawRoundRect(seatRects[i], SEAT_RADIUS, SEAT_RADIUS, seatPaint);

            seatTextPaint.setColor(booked && !selected ? COLOR_BOOKED_TEXT : Color.WHITE);
            seatTextPaint.setAlpha(alpha);
            canvas.drawText(seat.id, seat.centerX(), seat.centerY() + seatTextBaseline, seatTextPaint);
        }

        canvas.restore();
    }

    private static int colorFor(SeatType type) {
        switch (type) {
            case VIP:
                return COLOR_VIP;
            case COUPLE:
                return COLOR_COUPLE;
            default:
                return COLOR_NORMAL;
        }
    }
}
