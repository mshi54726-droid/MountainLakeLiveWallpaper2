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
                drawFrame();
                if (visible) handler.postDelayed(this, 60000L);
            }
        };

        @Override public void onVisibilityChanged(boolean v) {
            visible = v;
            if (v) drawFrame(); else handler.removeCallbacks(drawTask);
        }
        @Override public void onSurfaceChanged(SurfaceHolder h, int f, int w, int he) {
            super.onSurfaceChanged(h,f,w,he); drawFrame();
        }
        @Override public void onSurfaceDestroyed(SurfaceHolder h) {
            visible=false; handler.removeCallbacks(drawTask); super.onSurfaceDestroyed(h);
        }
        @Override public void onDestroy() {
            visible=false; handler.removeCallbacks(drawTask); super.onDestroy();
        }

        private int blend(int a, int b, float t) {
            t=Math.max(0f,Math.min(1f,t));
            return Color.rgb((int)(Color.red(a)+(Color.red(b)-Color.red(a))*t),
                (int)(Color.green(a)+(Color.green(b)-Color.green(a))*t),
                (int)(Color.blue(a)+(Color.blue(b)-Color.blue(a))*t));
        }
        private void polygon(Canvas c, float[] pts, int color) {
            Path p=new Path(); p.moveTo(pts[0],pts[1]);
            for(int i=2;i<pts.length;i+=2) p.lineTo(pts[i],pts[i+1]);
            p.close(); paint.setShader(null); paint.setColor(color); c.drawPath(p,paint);
        }
        private void drawFrame() {
            SurfaceHolder holder=getSurfaceHolder();
            Canvas c=null;
            try {
                c=holder.lockCanvas();
                if(c==null) return;
                float w=c.getWidth(), h=c.getHeight();
                Calendar now=Calendar.getInstance();
                float hour=now.get(Calendar.HOUR_OF_DAY)+now.get(Calendar.MINUTE)/60f;
                float daylight=(float)Math.max(0,Math.sin((hour-6)*Math.PI/12));
                float twilight=(float)Math.max(0,1-Math.abs(hour-6)/2.2);
                twilight=Math.max(twilight,(float)Math.max(0,1-Math.abs(hour-18)/2.2));
                int top=blend(Color.rgb(9,18,48),Color.rgb(104,174,211),daylight);
                top=blend(top,Color.rgb(211,117,104),twilight*.62f);
                int bottom=blend(Color.rgb(24,35,65),Color.rgb(210,224,216),daylight*.8f);
                bottom=blend(bottom,Color.rgb(90,66,91),twilight*.5f);
                paint.setShader(new LinearGradient(0,0,0,h,top,bottom,Shader.TileMode.CLAMP));
                c.drawRect(0,0,w,h,paint); paint.setShader(null);

                boolean sun=hour>=5.5f && hour<18.5f;
                float phase=(hour-6f)/12f;
                float cx=w*(.12f+.76f*Math.max(0,Math.min(1,phase)));
                float cy=h*(.43f-.25f*(float)Math.sin(Math.PI*Math.max(0,Math.min(1,phase))));
                int orb=sun?Color.rgb(255,224,165):Color.rgb(230,236,244);
                paint.setColor(orb); paint.setShader(new RadialGradient(cx,cy,Math.min(w,h)*.09f,
                    new int[]{orb,blend(orb,top,.25f),Color.TRANSPARENT},null,Shader.TileMode.CLAMP));
                c.drawCircle(cx,cy,Math.min(w,h)*.09f,paint); paint.setShader(null);

                polygon(c,new float[]{0,h*.55f,w*.18f,h*.34f,w*.34f,h*.53f,w*.53f,h*.29f,w*.76f,h*.55f,w,h*.38f,w,h*.78f,0,h*.78f},blend(Color.rgb(40,61,78),Color.rgb(80,111,121),daylight*.55f));
                polygon(c,new float[]{0,h*.67f,w*.2f,h*.46f,w*.39f,h*.68f,w*.64f,h*.43f,w*.86f,h*.66f,w,h*.51f,w,h,0,h},blend(Color.rgb(22,43,61),Color.rgb(55,91,99),daylight*.55f));

                paint.setShader(new LinearGradient(0,h*.68f,0,h,blend(Color.rgb(19,39,59),Color.rgb(93,143,151),daylight*.5f),blend(Color.rgb(8,22,39),Color.rgb(35,77,91),daylight*.55f),Shader.TileMode.CLAMP));
                c.drawRect(0,h*.68f,w,h,paint); paint.setShader(null);
                paint.setStrokeWidth(2f); paint.setColor(Color.argb(45,235,230,210));
                for(int i=0;i<18;i++) {
                    float yy=h*(.72f+i*.015f);
                    float half=w*(.015f+.12f*(i/18f));
                    c.drawLine(cx-half,yy,cx+half,yy,paint);
                }
            } finally { if(c!=null) holder.unlockCanvasAndPost(c); }
        }
    }
}
