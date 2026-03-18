package com.example.recognizeforlicenseplate;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.Paint;
import android.graphics.YuvImage;
import android.hardware.Camera;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.PixelCopy;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.common.util.concurrent.ListenableFuture;
import com.hyperai.hyperlpr3.HyperLPR3;
import com.hyperai.hyperlpr3.bean.HyperLPRParameter;
import com.hyperai.hyperlpr3.bean.Plate;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity implements SurfaceHolder.Callback {
    private Camera mCamera;
    private SurfaceView mPreview;
    private SurfaceHolder mHolder;
    private Bitmap mBitmap;
    private Bitmap cutBitmap;
    private Handler handler = new Handler();
    private TextView textView;
    private DBOpenHelper dbOpenHelper;
    private ImageView imageView;
    private ImageProcessing processing;
    private YoloV5Ncnn yolov5ncnn = new YoloV5Ncnn();
    private Time time = new Time();
    private Button enter_btn, out_btn;
    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;
    private boolean flag=true;
    private TextView status_news, time_news; // 文本展示框

    //     声明一个存放 Bitmap 的 List
    private List<Bitmap> bitmapList = new ArrayList<>();

    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        imageView = findViewById(R.id.image);
        textView = findViewById(R.id.text_view);
        enter_btn = findViewById(R.id.auto1_button);
        out_btn = findViewById(R.id.auto2_button);
        status_news = findViewById(R.id.status_news);
        time_news = findViewById(R.id.time_news);

        //监听
        enter_btn.setOnClickListener(new onClickListener2());
        out_btn.setOnClickListener(new onClickListener2());

        dbOpenHelper = new DBOpenHelper(this);
        processing = new ImageProcessing();

        //清空License_plate表
        SQLiteDatabase db = dbOpenHelper.getWritableDatabase();
        db.delete("License_plate", null, null);

        //摄像头权限开启询问。
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
        } else {
            initializeCamera();
        }


        // 车牌识别算法配置参数
        HyperLPRParameter parameter = new HyperLPRParameter()
                .setDetLevel(HyperLPR3.DETECT_LEVEL_LOW)
                .setMaxNum(1)
                .setRecConfidenceThreshold(0.85f);
        // 初始化(仅执行一次生效)
        HyperLPR3.getInstance().init(this, parameter);

        boolean ret_init = yolov5ncnn.Init(getAssets());
        if (!ret_init)
        {
            Log.e("MainActivity", "yolov5ncnn Init failed");
        }

        mPreview = findViewById(R.id.surfaceView);
        mHolder = mPreview.getHolder();
        mHolder.addCallback(this);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);


        handler.postDelayed(task,5000);//延迟调用
    }

    // 添加 Bitmap 到 List
    private void addBitmapToArrayList(Bitmap bitmap) {
        bitmapList.add(bitmap);
    }

    // 获取 List 中的 Bitmap
    private Bitmap getBitmapFromArrayList(int index) {
        if (index >= 0 && index < bitmapList.size()) {
            return bitmapList.get(index);
        }
        return null;
    }

    private Bitmap captureSurfaceView() {
        // 获取 SurfaceView 的宽度和高度
        int width = mPreview.getWidth();
        int height = mPreview.getHeight();

        // 创建一个与 SurfaceView 相同尺寸的 Bitmap
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

        // 创建 PixelCopy.OnPixelCopyFinishedListener 以在复制完成时接收回调
        PixelCopy.OnPixelCopyFinishedListener listener = new PixelCopy.OnPixelCopyFinishedListener() {
            @Override
            public void onPixelCopyFinished(int copyResult) {
                if (copyResult == PixelCopy.SUCCESS) {
                } else {
                    Log.e("Capture", "Failed to copy pixels");
                }
            }
        };

        // 使用 PixelCopy 将 SurfaceView 的内容复制到 Bitmap
        PixelCopy.request(mPreview, bitmap, listener, new Handler());
        return bitmap;
    }

    // 回调，用于处理对权限请求的响应
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initializeCamera();
            } else {
                Log.e("MainActivity", "Camera permission denied");
            }
        }
    }

    // 初始化相机
    private void initializeCamera() {
        if (mCamera == null) {
            try {
                mCamera = Camera.open();
                // 获取相机参数
                Camera.Parameters parameters = mCamera.getParameters();
                // 设置预览帧率，这里设置为30帧/秒，具体值可以根据需求调整
                parameters.setPreviewFrameRate(30);
                // 应用相机参数
                mCamera.setParameters(parameters);
                mCamera.setPreviewDisplay(mHolder);
                // 使用单独的线程处理相机预览回调
                mCamera.setPreviewCallbackWithBuffer(new Camera.PreviewCallback() {
                    @Override
                    public void onPreviewFrame(byte[] data, Camera camera) {
                        // 将预览帧数据传递到单独的线程处理
                        processPreviewFrame(data, camera);
                        // 继续使用相机缓冲区
                        camera.addCallbackBuffer(data);
                    }
                });

                mCamera.startPreview();
            } catch (IOException e) {
                Log.d("MainActivity", "Error setting camera preview: " + e.getMessage());
            }
        }
    }

    // 单独的线程处理相机预览帧
    private void processPreviewFrame(final byte[] data, final Camera camera) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                // 在这里处理相机预览帧，将 byte[] 转换为 Bitmap
                Camera.Size previewSize = camera.getParameters().getPreviewSize();
                mBitmap = decodeYUV420SP(data, previewSize.width, previewSize.height);

                // 不在这里设置预览显示，而是在 drawBitmapToSurfaceView() 方法中执行
                drawBitmapToSurfaceView();
            }
        }).start();
    }

    // 绘制 Bitmap 到 SurfaceView
    private void drawBitmapToSurfaceView() {
        Log.d("MainActivity", "drawBitmapToSurfaceView: Drawing bitmap to SurfaceView");

        if (mBitmap != null && mHolder.getSurface().isValid()) {
            Canvas canvas = mHolder.lockCanvas();
            if (canvas != null) {
                // 绘制 Bitmap 到 SurfaceView
                canvas.drawBitmap(mBitmap, 0, 0, null);
                mHolder.unlockCanvasAndPost(canvas);
            }
        }
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        // Surface 已经创建，此处可以进行一些初始化操作
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            initializeCamera();

            // 取消相机预览回调
            if (mCamera != null) {
                mCamera.setPreviewCallback(null);
            }
        }
    }

    // 设置相机画面方向
    private void setCameraDisplayOrientation() {
        Camera.CameraInfo info = new Camera.CameraInfo();
        Camera.getCameraInfo(Camera.CameraInfo.CAMERA_FACING_BACK, info);

        int rotation = getWindowManager().getDefaultDisplay().getRotation();
        int degrees = 0;

        switch (rotation) {
            case Surface.ROTATION_0:
                degrees = 0;
                break;
            case Surface.ROTATION_90:
                degrees = 90;
                break;
            case Surface.ROTATION_180:
                degrees = 180;
                break;
            case Surface.ROTATION_270:
                degrees = 270;
                break;
        }

        int result;
        if (info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT) {
            result = (info.orientation + degrees) % 360;
            result = (360 - result) % 360;
        } else {
            result = (info.orientation - degrees + 360) % 360;
        }

        mCamera.setDisplayOrientation(result);
    }

    // 用于释放资源
    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        if (mCamera != null) {
            mCamera.stopPreview();
            mCamera.release();
            mCamera = null;
        }
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        if (mHolder.getSurface() == null || mCamera == null) {
            // 如果预览 surface 不存在，或者相机对象为空，直接返回
            return;
        }

        try {
            mCamera.stopPreview();
            setCameraDisplayOrientation(); // 设置相机预览方向
            mCamera.setPreviewDisplay(mHolder);
            mCamera.startPreview();
        } catch (Exception e) {
            Log.e("MainActivity", "Error restarting camera preview: " + e.getMessage());
        }
    }

    // 解析相机预览帧数据为 Bitmap
    private Bitmap decodeYUV420SP(byte[] data, int width, int height) {
        // 根据相机返回的预览帧数据创建 Bitmap
        YuvImage yuvImage = new YuvImage(data, ImageFormat.NV21, width, height, null);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        yuvImage.compressToJpeg(new Rect(0, 0, width, height), 50, out);
        byte[] jpegArray = out.toByteArray();
        return BitmapFactory.decodeByteArray(jpegArray, 0, jpegArray.length);
    }

    //循环使用的代码
    private Runnable task = new Runnable() {
        public void run() {
            // TODO Auto-generated method stub
            handler.postDelayed(this,5*100);//设置循环时间，此处是5秒
            Bitmap bit = captureSurfaceView();
            YoloV5Ncnn.Obj[] objects = yolov5ncnn.Detect(bit, true);//使用模型，gpu

            Bitmap getBitmap = processing.showObjects(objects, bit);//对原图画框
            cutBitmap = processing.cutpicture(objects, bit);//剪裁成可处理图片
            String getStr = OCR(cutBitmap);
            textView.setText(getStr);

            if (flag){
                handleSTR(getStr);
            }else{
                out(getStr);
            }

            imageView.setImageBitmap(getBitmap);
        }
    };

    //处理车牌字符
    public void handleSTR(String str){
        //如果不全就结束
        if (str == null || str.length()!=7){
            return;
        }

        Boolean exist = dbOpenHelper.search_licensePlate(str);
        ContentValues values = new ContentValues();

        // 获取可写数据库实例
        SQLiteDatabase db = dbOpenHelper.getWritableDatabase();
        String nowTime = time.getCurrentTime();

        if (exist){
            showToastAndAutoDismiss("车辆已存在！");
            return;
        }else {
            values.put("licensePlate", str);
            values.put("time", nowTime);

            // 使用数据库对象插入数据
            db.insert("License_plate", null, values);
            showToastAndAutoDismiss("车牌为： " + str + "已入库！");
        }
    }

    public void out(String str){
        //如果不全就结束
        if (str == null || str.length()!=7){
            return;
        }

        Boolean exist = dbOpenHelper.search_licensePlate(str);

        // 获取可写数据库实例
        SQLiteDatabase db = dbOpenHelper.getWritableDatabase();
        String nowTime = time.getCurrentTime();

        if (exist){
            String lastTime = dbOpenHelper.getTimeForLicensePlate(str);

            if (lastTime.equals("")){
                return;
            }

            String subtractTime = time.getDuration(lastTime, nowTime);
            showToastAndAutoDismiss("车牌为：" + str + " 已出库！时长为：" + subtractTime +"!");
            dbOpenHelper.deleteEntryForLicensePlate(str);
        }else {
            showToastAndAutoDismiss("车辆不存在！");
        }
    }

    //进行OCR识别，输入图像，输出字符串。
    public String OCR(Bitmap bitmap){
        String getStr = null;
        String text =textView.getText().toString();
        // 使用Bitmap作为图片参数进行车牌识别
        Plate[] plates =  HyperLPR3.getInstance().plateRecognition(bitmap, HyperLPR3.CAMERA_ROTATION_0, HyperLPR3.STREAM_BGRA);

        for (Plate plate: plates) {
            // 打印检测到的车牌号
            Log.i("MainActivity", "车牌为：" + plate.getCode());
        }

        if (plates.length != 0){
            getStr = plates[0].getCode();
        }else if (!text.equals("")) {
            return getStr;
        }else{
            return "无";
        }

        return getStr;
    }

    // 消息弹窗
    private void showToastAndAutoDismiss(String message) {
        // 显示Toast消息
        Toast toast = Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT);
        toast.show();

        // 使用Handler来延迟3秒后关闭Toast
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                toast.cancel();  // 取消Toast的显示
            }
        }, 3000);  // 3000毫秒 = 3秒
    }

    // 按钮点击监听
    private class onClickListener2 implements View.OnClickListener {
        @RequiresApi(api = Build.VERSION_CODES.KITKAT)
        @Override
        public void onClick(View v) {
            switch (v.getId()) {
                case R.id.auto1_button:
                    flag = true;
                    status_news.setText("进入");
                    break;

                case R.id.auto2_button:
                    flag = false;
                    status_news.setText("出去");
                    break;
            }
        }
    }
}
