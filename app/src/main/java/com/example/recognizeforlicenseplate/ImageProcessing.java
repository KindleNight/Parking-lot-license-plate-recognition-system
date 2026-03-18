package com.example.recognizeforlicenseplate;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.Log;

public class ImageProcessing {
    public Bitmap showObjects(YoloV5Ncnn.Obj[] objects, Bitmap bit) {
        if (objects.length == 0)
        {
            // 如果没有检测到对象，显示原始图像
            return bit;
        }

        // 在位图上绘制对象
        Bitmap rgba = bit.copy(Bitmap.Config.ARGB_8888, true);

        final int color = Color.rgb( 54,  67, 244);



        Canvas canvas = new Canvas(rgba);

        Paint paint = new Paint();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4);

        Paint textbgpaint = new Paint();
        textbgpaint.setColor(Color.WHITE);
        textbgpaint.setStyle(Paint.Style.FILL);

        Paint textpaint = new Paint();
        textpaint.setColor(Color.BLACK);
        textpaint.setTextSize(26);
        textpaint.setTextAlign(Paint.Align.LEFT);

        for (int i = 0; i < objects.length; i++)
        {
            // 设置绘制矩形框的颜色
            paint.setColor(color);

            // 在画布上绘制矩形框
            canvas.drawRect(objects[i].x, objects[i].y, objects[i].x + objects[i].w, objects[i].y + objects[i].h, paint);

            // 在矩形框内绘制标签和置信度
            {
                String text = objects[i].label + " = " + String.format("%.1f", objects[i].prob * 100) + "%";

                // 计算文本宽度和高度
                float text_width = textpaint.measureText(text);
                float text_height = - textpaint.ascent() + textpaint.descent();

                float x = objects[i].x;
                float y = objects[i].y - text_height;
                if (y < 0)
                    y = 0;
                if (x + text_width > rgba.getWidth())
                    x = rgba.getWidth() - text_width;

                // 在画布上绘制文本背景
                canvas.drawRect(x, y, x + text_width, y + text_height, textbgpaint);

                // 在画布上绘制文本
                canvas.drawText(text, x, y - textpaint.ascent(), textpaint);
            }
        }
        Log.d("ImageProcessing", "绘制成功");

        return rgba;
    }

    //剪出目标部分
    public Bitmap cutpicture(YoloV5Ncnn.Obj[] objects, Bitmap bit) {
        if (objects.length == 0) {
            // 如果没有检测到对象，显示原始图像
            return bit;
        }

        int x = (int) objects[0].x;
        int y = (int) objects[0].y;
        int w = (int) objects[0].w;
        int h = (int) objects[0].h;

        // 在位图上创建目标区域的副本
        Bitmap croppedBitmap = Bitmap.createBitmap(bit, x, y, w, h);

        return croppedBitmap;
    }
}
