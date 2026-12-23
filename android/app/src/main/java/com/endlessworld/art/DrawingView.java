package com.endlessworld.art;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

public class DrawingView extends View {
    private static final int SAVE_MAGIC = 0x45574F31;
    private static class Stroke {
        final Path path;
        final int color;
        final float width;
        Stroke(Path p, int c, float w) { path = p; color = c; width = w; }
    }

    private final List<Stroke> strokes = new ArrayList<>();
    private final Matrix transform = new Matrix();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] values = new float[9];
    private final ScaleGestureDetector scaleDetector;
    private Path activePath;
    private int paintColor = Color.BLACK;
    private float brushWidth = 4f;
    private float lastX, lastY;
    private float scale = 1f;
    private boolean dark = false;
    private boolean drawing = false;
    private boolean changed = false;

    public DrawingView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector detector) {
                float factor = detector.getScaleFactor();
                scale = Math.max(0.03f, Math.min(80f, scale * factor));
                transform.postScale(factor, factor, detector.getFocusX(), detector.getFocusY());
                invalidate();
                return true;
            }
        });
    }

    public void setDarkBackground(boolean value) { dark = value; invalidate(); }
    public void setPaintColor(int color) { paintColor = color; }
    public void zoomBy(float factor) {
        float next = Math.max(0.03f, Math.min(80f, scale * factor));
        float applied = next / scale;
        scale = next;
        transform.postScale(applied, applied, getWidth()/2f, getHeight()/2f);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(dark ? 0xff111318 : Color.WHITE);
        canvas.save();
        canvas.concat(transform);
        paint.setStrokeWidth(brushWidth);
        for (Stroke s : strokes) {
            paint.setColor(s.color);
            paint.setStrokeWidth(s.width);
            canvas.drawPath(s.path, paint);
        }
        if (activePath != null) {
            paint.setColor(paintColor);
            paint.setStrokeWidth(brushWidth);
            canvas.drawPath(activePath, paint);
        }
        canvas.restore();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN && event.getPointerCount() == 1) {
            float[] p = toWorld(event.getX(), event.getY());
            activePath = new Path();
            activePath.moveTo(p[0], p[1]);
            lastX = event.getX(); lastY = event.getY();
            drawing = true;
            invalidate();
            return true;
        }
        if (action == MotionEvent.ACTION_POINTER_DOWN) {
            drawing = false;
            activePath = null;
            lastX = event.getX(); lastY = event.getY();
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (event.getPointerCount() > 1) {
                float x = event.getX(), y = event.getY();
                transform.postTranslate(x - lastX, y - lastY);
                lastX = x; lastY = y;
                invalidate();
            } else if (drawing && activePath != null && !scaleDetector.isInProgress()) {
                float[] p = toWorld(event.getX(), event.getY());
                activePath.lineTo(p[0], p[1]);
                invalidate();
            }
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            if (drawing && activePath != null) {
                strokes.add(new Stroke(activePath, paintColor, brushWidth));
                changed = true;
            }
            activePath = null;
            drawing = false;
            invalidate();
            return true;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            activePath = null; drawing = false; invalidate(); return true;
        }
        return true;
    }

    private float[] toWorld(float x, float y) {
        Matrix inverse = new Matrix();
        transform.invert(inverse);
        float[] p = {x, y};
        inverse.mapPoints(p);
        return p;
    }

    public void undo() {
        if (!strokes.isEmpty()) {
            strokes.remove(strokes.size()-1);
            changed = true;
            invalidate();
            saveNow();
        }
    }

    public void saveNow() {
        if (!changed) return;
        File file = new File(getContext().getFilesDir(), "endless_world.bin");
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
            out.writeInt(SAVE_MAGIC);
            out.writeInt(strokes.size());
            for (Stroke s : strokes) {
                out.writeInt(s.color); out.writeFloat(s.width);
                RectF bounds = new RectF();
                s.path.computeBounds(bounds, true);
                // Sample the path with PathMeasure (available on older Android versions too).
                android.graphics.PathMeasure measure = new android.graphics.PathMeasure(s.path, false);
                float length = measure.getLength();
                int points = Math.max(1, Math.min(50000, (int)(length / 2f) + 1));
                out.writeInt(points * 3);
                float[] pos = new float[2];
                for (int k = 0; k < points; k++) {
                    float distance = points == 1 ? 0 : length * k / (points - 1f);
                    measure.getPosTan(distance, pos, null);
                    out.writeFloat(points == 1 ? 0 : k / (points - 1f));
                    out.writeFloat(pos[0]);
                    out.writeFloat(pos[1]);
                }
            }
            changed = false;
        } catch (Exception ignored) { }
    }

    public void loadIfPresent() {
        File file = new File(getContext().getFilesDir(), "endless_world.bin");
        if (!file.exists() || !strokes.isEmpty()) return;
        try (DataInputStream in = new DataInputStream(new FileInputStream(file))) {
            if (in.readInt() != SAVE_MAGIC) return;
            int count = Math.min(10000, in.readInt());
            for (int i=0; i<count; i++) {
                int color = in.readInt(); float width = in.readFloat();
                int n = Math.min(200000, in.readInt());
                Path path = new Path();
                float prevX=0, prevY=0;
                for (int j=0; j+2<n; j+=3) {
                    float fraction=in.readFloat(), x=in.readFloat(), y=in.readFloat();
                    if (j==0) path.moveTo(x,y); else path.lineTo(x,y);
                    prevX=x; prevY=y;
                }
                strokes.add(new Stroke(path,color,width));
            }
            changed = false;
            invalidate();
        } catch (Exception ignored) { }
    }
}
