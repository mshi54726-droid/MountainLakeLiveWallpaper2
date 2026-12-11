package com.mountainlake.livewallpaper;

import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Path;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import java.util.Calendar;

public class MountainLakeWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine() { return new LakeEngine(); }

    private class LakeEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean visible;
        private final Runnable drawTask = new Runnable() {
            @Override public void run() {
                if (visible) {
                    drawFrame();
                    handler.postDelayed(this, 30000L);
                }
            }
        };

        @Override public void onVisibilityChanged(boolean isVisible) {
            visible = isVisible;
            handler.removeCallbacks(drawTask);
            if (visible) drawTask.run();
        }
        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            if (visible) drawFrame();
        }
        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            visible = false;
            handler.removeCallbacks(drawTask);
            super.onSurfaceDestroyed(holder);
        }
        @Override public void onDestroy() {
            visible = false;
            handler.removeCallbacks(drawTask);
            super.onDestroy();
        }

        private int blend(int a, int b, float t) {
            t = Math.max(0f, Math.min(1f, t));
            return Color.rgb(
                (int)(Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int)(Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int)(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
        }

        private float smooth(float value) {
            float x = Math.max(0f, Math.min(1f, value));
            return x * x * (3f - 2f * x);
        }

        private void polygon(Canvas canvas, float[] points, int color) {
            Path path = new Path();
            path.moveTo(points[0], points[1]);
            for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
            path.close();
            paint.setShader(null);
            paint.setColor(color);
            canvas.drawPath(path, paint);
        }

        private void drawStars(Canvas canvas, float width, float height, float alpha) {
            paint.setShader(null);
            for (int i = 0; i < 48; i++) {
                // Deterministic positions keep stars still between redraws.
                float x = ((i * 73 + 19) % 997) / 997f * width;
                float y = ((i * 47 + 11) % 503) / 503f * height * .55f;
                int a = (int)(alpha * (90 + (i % 4) * 35));
                paint.setColor(Color.argb(a, 235, 239, 248));
                canvas.drawCircle(x, y, (i % 7 == 0) ? 2.0f : 1.1f, paint);
            }
        }

        private void drawFrame() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas == null) return;

                float w = canvas.getWidth();
                float h = canvas.getHeight();
                Calendar now = Calendar.getInstance();
                float hour = now.get(Calendar.HOUR_OF_DAY)
                    + now.get(Calendar.MINUTE) / 60f
                    + now.get(Calendar.SECOND) / 3600f;

                // Daylight and dawn/dusk blend continuously over the 24-hour cycle.
                float daylight = smooth((float)Math.sin((hour - 6f) * Math.PI / 12f) * .5f + .5f);
                float night = 1f - daylight;
                float dawn = (float)Math.max(0f, 1f - Math.abs(hour - 6f) / 1.8f);
                float dusk = (float)Math.max(0f, 1f - Math.abs(hour - 18f) / 1.8f);
                float twilight = Math.max(dawn, dusk);

                int nightTop = Color.rgb(7, 13, 34);
                int dayTop = Color.rgb(116, 177, 211);
                int horizon = Color.rgb(218, 184, 158);
                int top = blend(nightTop, dayTop, daylight);
                top = blend(top, Color.rgb(198, 111, 105), twilight * .72f);
                int lowerSky = blend(Color.rgb(24, 31, 57), Color.rgb(220, 222, 207), daylight);
                lowerSky = blend(lowerSky, horizon, twilight * .42f);

                paint.setShader(new LinearGradient(0, 0, 0, h, top, lowerSky, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, paint);
                paint.setShader(null);
                drawStars(canvas, w, h, night * (1f - twilight * .8f));

                // The sun travels from east to west by day; the moon follows the night arc.
                boolean sunUp = hour >= 5.5f && hour < 18.5f;
                float progress = sunUp
                    ? (hour - 5.5f) / 13f
                    : (hour >= 18.5f ? (hour - 18.5f) / 11f : (hour + 5.5f) / 11f);
                progress = Math.max(0f, Math.min(1f, progress));
                float cx = w * (.08f + .84f * progress);
                float arc = (float)Math.sin(Math.PI * progress);
                float cy = h * (.48f - .30f * arc);
                int orb = sunUp ? Color.rgb(255, 224, 166) : Color.rgb(226, 233, 244);
                float radius = Math.min(w, h) * (sunUp ? .047f : .039f);
                paint.setShader(new RadialGradient(cx, cy, radius * 2.8f,
                    new int[]{orb, blend(orb, top, .32f), Color.TRANSPARENT},
                    null, Shader.TileMode.CLAMP));
                canvas.drawCircle(cx, cy, radius * 2.8f, paint);
                paint.setShader(null);
                paint.setColor(orb);
                canvas.drawCircle(cx, cy, radius, paint);

                // Distant mountain ridge.
                polygon(canvas, new float[]{
                    0,h*.57f, w*.16f,h*.39f, w*.30f,h*.53f,
                    w*.49f,h*.31f, w*.69f,h*.53f, w*.84f,h*.40f,
                    w,h*.55f, w,h*.78f, 0,h*.78f
                }, blend(Color.rgb(30, 48, 69), Color.rgb(91, 119, 126), daylight * .55f));

                // Foreground mountain slopes.
                polygon(canvas, new float[]{
                    0,h*.68f, w*.18f,h*.49f, w*.36f,h*.68f,
                    w*.62f,h*.45f, w*.83f,h*.67f, w,h*.52f,
                    w,h, 0,h
                }, blend(Color.rgb(17, 34, 51), Color.rgb(57, 91, 96), daylight * .52f));

                // Calm lake with a restrained vertical reflection.
                int waterTop = blend(Color.rgb(17, 31, 52), Color.rgb(103, 146, 151), daylight * .55f);
                int waterBottom = blend(Color.rgb(7, 18, 35), Color.rgb(37, 75, 87), daylight * .55f);
                paint.setShader(new LinearGradient(0, h*.68f, 0, h, waterTop, waterBottom, Shader.TileMode.CLAMP));
                canvas.drawRect(0, h*.68f, w, h, paint);
                paint.setShader(null);

                paint.setStrokeWidth(Math.max(1f, w * .0022f));
                for (int i = 0; i < 22; i++) {
                    float y = h * (.715f + i * .012f);
                    float spread = w * (.012f + .105f * (i / 22f));
                    float fade = 1f - i / 25f;
                    int alpha = (int)(38f * fade);
                    paint.setColor(Color.argb(alpha, 239, 224, 190));
                    canvas.drawLine(cx - spread, y, cx + spread, y, paint);
                }

                // A quiet dark shoreline anchors the bottom edge.
                paint.setColor(Color.argb(70, 5, 13, 24));
                canvas.drawRect(0, h*.965f, w, h, paint);
            } finally {
                if (canvas != null) holder.unlockCanvasAndPost(canvas);
            }
        }
    }
}
