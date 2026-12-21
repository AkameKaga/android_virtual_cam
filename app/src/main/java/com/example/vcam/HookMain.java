package com.example.vcam;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureFailure;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.InputConfiguration;
import android.hardware.camera2.params.OutputConfiguration;
import android.hardware.camera2.params.SessionConfiguration;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.widget.Toast;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

public class HookMain implements IXposedHookLoadPackage {
    public static final int FACING_UNKNOWN = 0;
    public static final int FACING_FRONT = 1;
    public static final int FACING_BACK = 2;

    public static final String FLAG_DISABLE_ALL = "disable.jpg";
    public static final String FLAG_DISABLE_FRONT = "disable_front.jpg";
    public static final String FLAG_DISABLE_BACK = "disable_back.jpg";
    public static final String FLAG_DISABLE_COMMON = "disable_common.jpg";
    public static final String FLAG_NO_SILENT = "no-silent.jpg";
    public static final String FLAG_NO_TOAST = "no_toast.jpg";
    public static final String FLAG_PRIVATE_DIR = "private_dir.jpg";
    public static final String FLAG_FORCE_SHOW = "force_show.jpg";

    public static Surface c1_fake_surface;
    public static SurfaceTexture c1_fake_texture;
    public static CaptureRequest.Builder c2_builder;
    public static VideoToFrames c2_hw_decode_obj;
    public static VideoToFrames c2_hw_decode_obj_1;
    public static MediaPlayer c2_player;
    public static MediaPlayer c2_player_1;
    public static Surface c2_preview_Surfcae;
    public static Surface c2_preview_Surfcae_1;
    public static Surface c2_reader_Surfcae;
    public static Surface c2_reader_Surfcae_1;
    public static Class c2_state_callback;
    public static CameraDevice.StateCallback c2_state_cb;
    public static Surface c2_virtual_surface;
    public static SurfaceTexture c2_virtual_surfaceTexture;
    public static Class camera_callback_calss;
    public static Camera camera_onPreviewFrame;
    public static SurfaceTexture fake_SurfaceTexture;
    public static SessionConfiguration fake_sessionConfiguration;
    public static VideoToFrames hw_decode_obj;
    public static byte[] input;
    public static boolean is_hooked;
    public static boolean is_someone_playing;
    public static MediaPlayer mMediaPlayer;
    public static Surface mSurface;
    public static SurfaceTexture mSurfacetexture;
    public static Camera mcamera1;
    public static int mhight;
    public static MediaPlayer mplayer1;
    public static int mwidth;
    public static int onemhight;
    public static int onemwidth;
    public static SurfaceHolder ori_holder;
    public static Camera origin_preview_camera;
    public static OutputConfiguration outputConfiguration;
    public static SessionConfiguration sessionConfiguration;
    public static Camera start_preview_camera;

    public boolean need_recreate;
    public Context toast_content;
    public static volatile byte[] data_buffer = {0};
    public static boolean is_first_hook_build = true;
    public static String base_video_dir = "/storage/emulated/0/DCIM/Camera1/";
    public static String video_path = "/storage/emulated/0/DCIM/Camera1/";
    public static volatile int current_camera_facing = FACING_UNKNOWN;
    public static volatile boolean current_camera_active = false;
    public static volatile boolean current_camera_blocked_by_switch = false;

    public int imageReaderFormat = 0;
    public boolean need_to_show_toast = true;
    public int c2_ori_width = 1280;
    public int c2_ori_height = 720;

    private static final Set<Class<?>> hookedStateCallbackClasses = Collections.synchronizedSet(new HashSet<Class<?>>());
    private static final Set<Class<?>> hookedCameraDeviceClasses = Collections.synchronizedSet(new HashSet<Class<?>>());
    private static final Set<Class<?>> hookedSessionCallbackClasses = Collections.synchronizedSet(new HashSet<Class<?>>());
    private static final Set<Class<?>> hookedPreviewCallbackClasses = Collections.synchronizedSet(new HashSet<Class<?>>());
    private static final Set<Class<?>> hookedJpegCallbackClasses = Collections.synchronizedSet(new HashSet<Class<?>>());
    private static final Set<Class<?>> hookedYuvCallbackClasses = Collections.synchronizedSet(new HashSet<Class<?>>());

    public static String configDir() {
        return Environment.getExternalStorageDirectory().getPath() + "/DCIM/Camera1/";
    }

    public static boolean isModuleDisabled() {
        return new File(configDir() + FLAG_DISABLE_ALL).exists();
    }

    public static boolean isFrontAssetsEnabled() {
        return !new File(configDir() + FLAG_DISABLE_FRONT).exists();
    }

    public static boolean isBackAssetsEnabled() {
        return !new File(configDir() + FLAG_DISABLE_BACK).exists();
    }

    public static boolean isCommonAssetsEnabled() {
        return !new File(configDir() + FLAG_DISABLE_COMMON).exists();
    }

    public static boolean isToastEnabled() {
        return !new File(configDir() + FLAG_NO_TOAST).exists();
    }

    public static boolean isSoundEnabled() {
        return new File(configDir() + FLAG_NO_SILENT).exists();
    }

    private static String normalizedBaseDir() {
        String base = (base_video_dir != null && !base_video_dir.isEmpty()) ? base_video_dir : configDir();
        return base.endsWith("/") ? base : (base + "/");
    }

    private static boolean isUsingUniversalPath(String path) {
        if (path == null) return false;
        return !path.endsWith("/front/") && !path.endsWith("/back/");
    }

    public static File findStillImage() {
        if (video_path == null) return null;
        String[] exts = {"virtual.jpg", "virtual.jpeg", "virtual.png", "virtual.webp", "virtual.bmp"};
        for (String name : exts) {
            File file = new File(video_path + name);
            if (file.exists() && file.length() > 0) {
                return file;
            }
        }
        return null;
    }

    public static boolean hasSource() {
        if (video_path == null) return false;
        return new File(video_path + "virtual.mp4").exists() || findStillImage() != null;
    }

    public static boolean hasSourceIn(String dir) {
        if (dir == null) return false;
        if (new File(dir + "virtual.mp4").exists()) {
            return true;
        }
        String[] exts = {"jpg", "jpeg", "png", "webp", "bmp"};
        for (String ext : exts) {
            File file = new File(dir + "virtual." + ext);
            if (file.exists() && file.length() > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Kept for backward compatibility with original VCAM API.
     */
    public static String videosDir(boolean isFront) {
        String resolved = resolveVideoDir(isFront ? FACING_FRONT : FACING_BACK);
        return resolved != null ? resolved : normalizedBaseDir();
    }

    /**
     * Resolves the active asset directory for the given camera facing according to the
     * three independent asset switches (Front, Rear, Universal) and global disable switch.
     * Returns null when the camera direction should NOT be intercepted.
     */
    public static String resolveVideoDir(int facing) {
        if (isModuleDisabled()) {
            current_camera_blocked_by_switch = true;
            return null;
        }
        boolean forcePrivate = new File(configDir() + FLAG_PRIVATE_DIR).exists();
        String publicBase = configDir();
        String privateBase = normalizedBaseDir();
        boolean hasSeparatePrivate = !privateBase.equals(publicBase);

        if (facing == FACING_FRONT) {
            if (!isFrontAssetsEnabled()) {
                current_camera_blocked_by_switch = true;
                return null;
            }
            current_camera_blocked_by_switch = false;
            return pickSourceDirForFacing("front/", publicBase, privateBase, hasSeparatePrivate, forcePrivate);
        } else if (facing == FACING_BACK) {
            if (!isBackAssetsEnabled()) {
                current_camera_blocked_by_switch = true;
                return null;
            }
            current_camera_blocked_by_switch = false;
            return pickSourceDirForFacing("back/", publicBase, privateBase, hasSeparatePrivate, forcePrivate);
        } else {
            if (!isCommonAssetsEnabled()) {
                current_camera_blocked_by_switch = true;
                return null;
            }
            current_camera_blocked_by_switch = false;
            return pickUniversalDir(publicBase, privateBase, hasSeparatePrivate, forcePrivate);
        }
    }

    private static String pickSourceDirForFacing(String subDir, String publicBase, String privateBase, boolean hasSeparatePrivate, boolean forcePrivate) {
        String primaryBase = (forcePrivate && hasSeparatePrivate) ? privateBase : publicBase;
        String secondaryBase = (forcePrivate && hasSeparatePrivate) ? publicBase : (hasSeparatePrivate ? privateBase : null);

        if (hasSourceIn(primaryBase + subDir)) {
            return primaryBase + subDir;
        }
        if (secondaryBase != null && hasSourceIn(secondaryBase + subDir)) {
            return secondaryBase + subDir;
        }
        if (isCommonAssetsEnabled()) {
            if (hasSourceIn(primaryBase)) {
                return primaryBase;
            }
            if (secondaryBase != null && hasSourceIn(secondaryBase)) {
                return secondaryBase;
            }
        }
        return null;
    }

    private static String pickUniversalDir(String publicBase, String privateBase, boolean hasSeparatePrivate, boolean forcePrivate) {
        String primaryBase = (forcePrivate && hasSeparatePrivate) ? privateBase : publicBase;
        String secondaryBase = (forcePrivate && hasSeparatePrivate) ? publicBase : (hasSeparatePrivate ? privateBase : null);
        if (hasSourceIn(primaryBase)) {
            return primaryBase;
        }
        if (secondaryBase != null && hasSourceIn(secondaryBase)) {
            return secondaryBase;
        }
        return null;
    }

    public static boolean activateCameraFacing(int facing, boolean isCamera2) {
        current_camera_facing = facing;
        String resolved = resolveVideoDir(facing);
        if (resolved == null) {
            current_camera_active = false;
            if (isCamera2) {
                releaseCamera2Resources();
            } else {
                releaseCamera1Resources();
            }
            XposedBridge.log("【VCAM】facing=" + facing + " 未启用替换 (blockedBySwitch=" + current_camera_blocked_by_switch + ")，保持原生直通并释放虚拟资源");
            return false;
        }
        video_path = resolved;
        current_camera_active = true;
        XposedBridge.log("【VCAM】facing=" + facing + " 已启用素材路径 -> " + video_path);
        return true;
    }

    /**
     * Dynamically validates whether VCAM should currently intercept the active camera.
     * Re-evaluates switch files live so turning off a category immediately halts injection
     * and releases media/surface resources.
     */
    public static boolean isCurrentCameraActive() {
        if (isModuleDisabled()) {
            if (current_camera_active) {
                current_camera_active = false;
                current_camera_blocked_by_switch = true;
                releaseAllResources();
            }
            return false;
        }
        int facing = current_camera_facing;
        if (facing == FACING_FRONT && !isFrontAssetsEnabled()) {
            if (current_camera_active) {
                current_camera_active = false;
                current_camera_blocked_by_switch = true;
                releaseAllResources();
            }
            return false;
        }
        if (facing == FACING_BACK && !isBackAssetsEnabled()) {
            if (current_camera_active) {
                current_camera_active = false;
                current_camera_blocked_by_switch = true;
                releaseAllResources();
            }
            return false;
        }
        if (facing == FACING_UNKNOWN && !isCommonAssetsEnabled()) {
            if (current_camera_active) {
                current_camera_active = false;
                current_camera_blocked_by_switch = true;
                releaseAllResources();
            }
            return false;
        }
        if (!current_camera_active) {
            if (!current_camera_blocked_by_switch && facing == FACING_UNKNOWN) {
                String fallback = resolveVideoDir(FACING_UNKNOWN);
                if (fallback != null) {
                    video_path = fallback;
                    current_camera_active = true;
                    return true;
                }
            }
            return false;
        }
        if (isUsingUniversalPath(video_path) && !isCommonAssetsEnabled()) {
            current_camera_active = false;
            current_camera_blocked_by_switch = true;
            releaseAllResources();
            return false;
        }
        return hasSource();
    }

    public static void releaseCamera1Resources() {
        try {
            if (mMediaPlayer != null) {
                try { mMediaPlayer.stop(); } catch (Throwable ignored) {}
                try { mMediaPlayer.reset(); } catch (Throwable ignored) {}
                try { mMediaPlayer.release(); } catch (Throwable ignored) {}
                mMediaPlayer = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (mplayer1 != null) {
                try { mplayer1.stop(); } catch (Throwable ignored) {}
                try { mplayer1.reset(); } catch (Throwable ignored) {}
                try { mplayer1.release(); } catch (Throwable ignored) {}
                mplayer1 = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (hw_decode_obj != null) {
                hw_decode_obj.stopDecode();
                hw_decode_obj = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (mSurface != null) {
                mSurface.release();
                mSurface = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (c1_fake_surface != null) {
                c1_fake_surface.release();
                c1_fake_surface = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (c1_fake_texture != null) {
                c1_fake_texture.release();
                c1_fake_texture = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (fake_SurfaceTexture != null) {
                fake_SurfaceTexture.release();
                fake_SurfaceTexture = null;
            }
        } catch (Throwable ignored) {}
        origin_preview_camera = null;
        start_preview_camera = null;
        mcamera1 = null;
        camera_onPreviewFrame = null;
        ori_holder = null;
        mSurfacetexture = null;
        is_hooked = false;
        is_someone_playing = false;
    }

    public static void releaseCamera2Resources() {
        try {
            if (c2_player != null) {
                try { c2_player.stop(); } catch (Throwable ignored) {}
                try { c2_player.reset(); } catch (Throwable ignored) {}
                try { c2_player.release(); } catch (Throwable ignored) {}
                c2_player = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (c2_player_1 != null) {
                try { c2_player_1.stop(); } catch (Throwable ignored) {}
                try { c2_player_1.reset(); } catch (Throwable ignored) {}
                try { c2_player_1.release(); } catch (Throwable ignored) {}
                c2_player_1 = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (c2_hw_decode_obj != null) {
                c2_hw_decode_obj.stopDecode();
                c2_hw_decode_obj = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (c2_hw_decode_obj_1 != null) {
                c2_hw_decode_obj_1.stopDecode();
                c2_hw_decode_obj_1 = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (c2_virtual_surface != null) {
                c2_virtual_surface.release();
                c2_virtual_surface = null;
            }
        } catch (Throwable ignored) {}
        try {
            if (c2_virtual_surfaceTexture != null) {
                c2_virtual_surfaceTexture.release();
                c2_virtual_surfaceTexture = null;
            }
        } catch (Throwable ignored) {}
        c2_preview_Surfcae = null;
        c2_preview_Surfcae_1 = null;
        c2_reader_Surfcae = null;
        c2_reader_Surfcae_1 = null;
        c2_builder = null;
        c2_state_cb = null;
        is_first_hook_build = true;
    }

    public static void releaseAllResources() {
        releaseCamera1Resources();
        releaseCamera2Resources();
    }

    private void showMissingSourceToastIfNeeded(String packageName) {
        if (current_camera_blocked_by_switch || isModuleDisabled()) {
            return;
        }
        need_to_show_toast = isToastEnabled();
        if (toast_content != null && need_to_show_toast) {
            try {
                Toast.makeText(toast_content, "不存在替换视频\n" + packageName + "当前路径：" + video_path, Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                XposedBridge.log("【VCAM】[toast]" + e.toString());
            }
        }
    }

    private static Rect centerCropRect(Bitmap bitmap, int dstW, int dstH) {
        float scale = Math.max((float) dstW / bitmap.getWidth(), (float) dstH / bitmap.getHeight());
        int w = Math.max(1, Math.round(bitmap.getWidth() * scale));
        int h = Math.max(1, Math.round(bitmap.getHeight() * scale));
        int left = (dstW - w) / 2;
        int top = (dstH - h) / 2;
        return new Rect(left, top, left + w, top + h);
    }

    public static void drawStillToSurface(Surface surface, File file) {
        try {
            Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
            if (bmp == null) {
                XposedBridge.log("【VCAM】图片解码失败: " + file.getAbsolutePath());
                return;
            }
            Canvas canvas = surface.lockCanvas(null);
            if (canvas == null) {
                XposedBridge.log("【VCAM】图片模式：Surface 不支持 lockCanvas");
                return;
            }
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
            canvas.drawColor(0xFF000000);
            canvas.drawBitmap(bmp, null, centerCropRect(bmp, canvas.getWidth(), canvas.getHeight()), paint);
            surface.unlockCanvasAndPost(canvas);
            XposedBridge.log("【VCAM】图片模式：已画到 Surface " + canvas.getWidth() + "x" + canvas.getHeight() + " 源图 " + bmp.getWidth() + "x" + bmp.getHeight());
        } catch (Throwable th) {
            XposedBridge.log("【VCAM】图片画到 Surface 失败: " + th);
        }
    }

    public static void drawStillToTexture(SurfaceTexture surfaceTexture, File file, int width, int height) {
        Surface surface = null;
        try {
            surfaceTexture.setDefaultBufferSize(width, height);
            surface = new Surface(surfaceTexture);
            Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
            if (bmp == null) {
                XposedBridge.log("【VCAM】图片解码失败: " + file.getAbsolutePath());
            } else {
                Canvas canvas = surface.lockCanvas(null);
                if (canvas == null) {
                    XposedBridge.log("【VCAM】图片模式：SurfaceTexture 不支持 lockCanvas");
                } else {
                    Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
                    canvas.drawColor(0xFF000000);
                    canvas.drawBitmap(bmp, null, centerCropRect(bmp, canvas.getWidth(), canvas.getHeight()), paint);
                    surface.unlockCanvasAndPost(canvas);
                    XposedBridge.log("【VCAM】图片模式：已画到 SurfaceTexture " + canvas.getWidth() + "x" + canvas.getHeight() + " 源图 " + bmp.getWidth() + "x" + bmp.getHeight());
                }
            }
        } catch (Throwable th) {
            XposedBridge.log("【VCAM】图片画到 SurfaceTexture 失败: " + th);
        } finally {
            if (surface != null) {
                try {
                    surface.release();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    @Override
    public void handleLoadPackage(final XC_LoadPackage.LoadPackageParam lpparam) throws Exception {
        try {
            XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "open", int.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        int cameraId = (Integer) param.args[0];
                        Camera.CameraInfo info = new Camera.CameraInfo();
                        Camera.getCameraInfo(cameraId, info);
                        int facing = (info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT) ? FACING_FRONT : FACING_BACK;
                        activateCameraFacing(facing, false);
                    } catch (Throwable th) {
                        XposedBridge.log("【VCAM】camera1 facing 判断失败: " + th);
                        activateCameraFacing(FACING_UNKNOWN, false);
                    }
                }
            });

            XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "open", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        activateCameraFacing(FACING_BACK, false);
                        XposedBridge.log("【VCAM】camera1 open() 无参，按后置处理 -> active=" + current_camera_active);
                    } catch (Throwable th) {
                        XposedBridge.log("【VCAM】camera1 open() 失败: " + th);
                    }
                }
            });

            XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "release", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.thisObject != null && (param.thisObject.equals(origin_preview_camera)
                            || param.thisObject.equals(start_preview_camera)
                            || param.thisObject.equals(mcamera1)
                            || param.thisObject.equals(camera_onPreviewFrame))) {
                        releaseCamera1Resources();
                    }
                }
            });
        } catch (Throwable th) {
            XposedBridge.log("【VCAM】camera1 open/release hook 注册失败: " + th);
        }

        XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "setPreviewTexture", SurfaceTexture.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!isCurrentCameraActive()) {
                    showMissingSourceToastIfNeeded(lpparam.packageName);
                    return;
                }
                if (is_hooked) {
                    is_hooked = false;
                    return;
                }
                if (param.args[0] == null || param.args[0].equals(c1_fake_texture)) {
                    return;
                }
                if (origin_preview_camera != null && origin_preview_camera.equals(param.thisObject)) {
                    param.args[0] = fake_SurfaceTexture;
                    XposedBridge.log("【VCAM】发现重复" + origin_preview_camera.toString());
                    return;
                }
                XposedBridge.log("【VCAM】创建预览");
                origin_preview_camera = (Camera) param.thisObject;
                mSurfacetexture = (SurfaceTexture) param.args[0];
                if (fake_SurfaceTexture == null) {
                    fake_SurfaceTexture = new SurfaceTexture(10);
                } else {
                    fake_SurfaceTexture.release();
                    fake_SurfaceTexture = new SurfaceTexture(10);
                }
                param.args[0] = fake_SurfaceTexture;
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.camera2.CameraManager", lpparam.classLoader, "openCamera", String.class, CameraDevice.StateCallback.class, Handler.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                int facing = FACING_UNKNOWN;
                try {
                    String cameraId = (String) param.args[0];
                    Integer lensFacing = ((CameraManager) param.thisObject).getCameraCharacteristics(cameraId).get(CameraCharacteristics.LENS_FACING);
                    if (lensFacing != null) {
                        if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
                            facing = FACING_FRONT;
                        } else if (lensFacing == CameraCharacteristics.LENS_FACING_BACK) {
                            facing = FACING_BACK;
                        }
                    }
                    XposedBridge.log("【VCAM】camera2 open id=" + cameraId + " lensFacing=" + lensFacing);
                } catch (Throwable th) {
                    XposedBridge.log("【VCAM】camera2 facing 判断失败: " + th);
                }

                if (!activateCameraFacing(facing, true)) {
                    showMissingSourceToastIfNeeded(lpparam.packageName);
                    return;
                }
                if (param.args[1] == null) {
                    return;
                }
                c2_state_cb = (CameraDevice.StateCallback) param.args[1];
                c2_state_callback = param.args[1].getClass();
                XposedBridge.log("【VCAM】1位参数初始化相机，类：" + c2_state_callback.toString());
                is_first_hook_build = true;
                process_camera2_init(c2_state_callback);
            }
        });

        if (Build.VERSION.SDK_INT >= 28) {
            XposedHelpers.findAndHookMethod("android.hardware.camera2.CameraManager", lpparam.classLoader, "openCamera", String.class, Executor.class, CameraDevice.StateCallback.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    int facing = FACING_UNKNOWN;
                    try {
                        String cameraId = (String) param.args[0];
                        Integer lensFacing = ((CameraManager) param.thisObject).getCameraCharacteristics(cameraId).get(CameraCharacteristics.LENS_FACING);
                        if (lensFacing != null) {
                            if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
                                facing = FACING_FRONT;
                            } else if (lensFacing == CameraCharacteristics.LENS_FACING_BACK) {
                                facing = FACING_BACK;
                            }
                        }
                        XposedBridge.log("【VCAM】camera2 open(executor) id=" + cameraId + " lensFacing=" + lensFacing);
                    } catch (Throwable th) {
                        XposedBridge.log("【VCAM】camera2(executor) facing 判断失败: " + th);
                    }

                    if (!activateCameraFacing(facing, true)) {
                        showMissingSourceToastIfNeeded(lpparam.packageName);
                        return;
                    }
                    if (param.args[2] == null) {
                        return;
                    }
                    c2_state_cb = (CameraDevice.StateCallback) param.args[2];
                    c2_state_callback = param.args[2].getClass();
                    XposedBridge.log("【VCAM】2位参数初始化相机，类：" + c2_state_callback.toString());
                    is_first_hook_build = true;
                    process_camera2_init(c2_state_callback);
                }
            });
        }

        XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "setPreviewCallbackWithBuffer", Camera.PreviewCallback.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (param.args[0] != null) {
                    process_callback(param);
                }
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "addCallbackBuffer", byte[].class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!isCurrentCameraActive()) {
                    return;
                }
                if (param.args[0] != null) {
                    param.args[0] = new byte[((byte[]) param.args[0]).length];
                }
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "setPreviewCallback", Camera.PreviewCallback.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (param.args[0] != null) {
                    process_callback(param);
                }
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "setOneShotPreviewCallback", Camera.PreviewCallback.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (param.args[0] != null) {
                    process_callback(param);
                }
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "takePicture", Camera.ShutterCallback.class, Camera.PictureCallback.class, Camera.PictureCallback.class, Camera.PictureCallback.class, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!isCurrentCameraActive()) {
                    return;
                }
                XposedBridge.log("【VCAM】4参数拍照");
                if (param.args[1] != null) {
                    process_a_shot_YUV(param);
                }
                if (param.args[3] != null) {
                    process_a_shot_jpeg(param, 3);
                }
            }
        });

        XposedHelpers.findAndHookMethod("android.media.MediaRecorder", lpparam.classLoader, "setCamera", Camera.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                super.beforeHookedMethod(param);
                if (!isCurrentCameraActive()) {
                    return;
                }
                need_to_show_toast = isToastEnabled();
                XposedBridge.log("【VCAM】[record]" + lpparam.packageName);
                if (toast_content != null && need_to_show_toast) {
                    try {
                        Toast.makeText(toast_content, "应用：" + lpparam.appInfo.name + "(" + lpparam.packageName + ")触发了录像，但目前无法拦截", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        XposedBridge.log("【VCAM】[toast]" + Arrays.toString(e.getStackTrace()));
                    }
                }
            }
        });

        XposedHelpers.findAndHookMethod("android.app.Instrumentation", lpparam.classLoader, "callApplicationOnCreate", Application.class, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                super.afterHookedMethod(param);
                if (param.args[0] instanceof Application) {
                    try {
                        toast_content = ((Application) param.args[0]).getApplicationContext();
                    } catch (Exception e) {
                        XposedBridge.log("【VCAM】" + e.toString());
                    }
                    File forcePrivate = new File(configDir() + FLAG_PRIVATE_DIR);
                    if (toast_content != null) {
                        int auth = 0;
                        if (Build.VERSION.SDK_INT >= 23) {
                            try {
                                auth = toast_content.checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") + 1;
                            } catch (Exception e) {
                                XposedBridge.log("【VCAM】[permission-check]" + e.toString());
                            }
                            try {
                                if (Build.VERSION.SDK_INT >= 30) {
                                    auth += toast_content.checkSelfPermission("android.permission.MANAGE_EXTERNAL_STORAGE") + 1;
                                }
                                if (Build.VERSION.SDK_INT >= 33) {
                                    auth += toast_content.checkSelfPermission("android.permission.READ_MEDIA_VIDEO") + 1;
                                    auth += toast_content.checkSelfPermission("android.permission.READ_MEDIA_IMAGES") + 1;
                                }
                            } catch (Exception e) {
                                XposedBridge.log("【VCAM】[permission-check]" + e.toString());
                            }
                        } else {
                            auth = toast_content.checkCallingPermission("android.permission.READ_EXTERNAL_STORAGE") == 0 ? 2 : 0;
                        }
                        if (auth < 1 || forcePrivate.exists()) {
                            File extDir = toast_content.getExternalFilesDir(null);
                            if (extDir != null) {
                                File shownDir = new File(extDir.getAbsolutePath() + "/Camera1/");
                                if (!shownDir.isDirectory() && shownDir.exists()) {
                                    shownDir.delete();
                                }
                                if (!shownDir.exists()) {
                                    shownDir.mkdir();
                                }
                                File hasShown = new File(extDir.getAbsolutePath() + "/Camera1/has_shown");
                                File forceShow = new File(configDir() + FLAG_FORCE_SHOW);
                                if (!lpparam.packageName.equals(BuildConfig.APPLICATION_ID) && (!hasShown.exists() || forceShow.exists())) {
                                    try {
                                        Toast.makeText(toast_content, lpparam.packageName + "未授予读取本地目录权限，请检查权限\nCamera1目前重定向为 " + extDir.getAbsolutePath() + "/Camera1/", Toast.LENGTH_SHORT).show();
                                        FileOutputStream fos = new FileOutputStream(extDir.getAbsolutePath() + "/Camera1/has_shown");
                                        fos.write("shown".getBytes());
                                        fos.flush();
                                        fos.close();
                                    } catch (Exception e) {
                                        XposedBridge.log("【VCAM】[switch-dir]" + e.toString());
                                    }
                                }
                                base_video_dir = extDir.getAbsolutePath() + "/Camera1/";
                                video_path = base_video_dir;
                                return;
                            }
                        }
                        base_video_dir = configDir();
                        video_path = base_video_dir;
                        return;
                    }
                    base_video_dir = configDir();
                    video_path = base_video_dir;
                    if (new File(configDir()).canWrite()) {
                        File f = new File(base_video_dir);
                        if (!f.exists()) {
                            f.mkdir();
                        }
                    }
                }
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "startPreview", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                if (!isCurrentCameraActive()) {
                    showMissingSourceToastIfNeeded(lpparam.packageName);
                    return;
                }
                is_someone_playing = false;
                XposedBridge.log("【VCAM】开始预览");
                start_preview_camera = (Camera) param.thisObject;
                File stillImage = findStillImage();
                if (stillImage != null) {
                    try {
                        Camera.Size previewSize = start_preview_camera.getParameters().getPreviewSize();
                        if (ori_holder != null) {
                            drawStillToSurface(ori_holder.getSurface(), stillImage);
                        }
                        if (mSurfacetexture != null) {
                            drawStillToTexture(mSurfacetexture, stillImage, previewSize.width, previewSize.height);
                        }
                        XposedBridge.log("【VCAM】图片模式：预览已绘制 " + previewSize.width + "x" + previewSize.height);
                        return;
                    } catch (Throwable th) {
                        XposedBridge.log("【VCAM】图片模式绘制预览失败: " + th);
                        return;
                    }
                }
                if (ori_holder != null) {
                    if (mplayer1 == null) {
                        mplayer1 = new MediaPlayer();
                    } else {
                        mplayer1.release();
                        mplayer1 = new MediaPlayer();
                    }
                    if (!ori_holder.getSurface().isValid() || ori_holder == null) {
                        return;
                    }
                    mplayer1.setSurface(ori_holder.getSurface());
                    if (!isSoundEnabled() || is_someone_playing) {
                        mplayer1.setVolume(0.0f, 0.0f);
                        is_someone_playing = false;
                    } else {
                        is_someone_playing = true;
                    }
                    mplayer1.setLooping(true);
                    mplayer1.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                        @Override
                        public void onPrepared(MediaPlayer mp) {
                            if (mplayer1 != null) {
                                mplayer1.start();
                            }
                        }
                    });
                    try {
                        mplayer1.setDataSource(video_path + "virtual.mp4");
                        mplayer1.prepare();
                    } catch (IOException e) {
                        XposedBridge.log("【VCAM】" + e.toString());
                    }
                }
                if (mSurfacetexture != null) {
                    if (mSurface == null) {
                        mSurface = new Surface(mSurfacetexture);
                    } else {
                        mSurface.release();
                        mSurface = new Surface(mSurfacetexture);
                    }
                    if (mMediaPlayer == null) {
                        mMediaPlayer = new MediaPlayer();
                    } else {
                        mMediaPlayer.release();
                        mMediaPlayer = new MediaPlayer();
                    }
                    mMediaPlayer.setSurface(mSurface);
                    if (!isSoundEnabled() || is_someone_playing) {
                        mMediaPlayer.setVolume(0.0f, 0.0f);
                        is_someone_playing = false;
                    } else {
                        is_someone_playing = true;
                    }
                    mMediaPlayer.setLooping(true);
                    mMediaPlayer.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                        @Override
                        public void onPrepared(MediaPlayer mp) {
                            if (mMediaPlayer != null) {
                                mMediaPlayer.start();
                            }
                        }
                    });
                    try {
                        mMediaPlayer.setDataSource(video_path + "virtual.mp4");
                        mMediaPlayer.prepare();
                    } catch (IOException e) {
                        XposedBridge.log("【VCAM】" + e.toString());
                    }
                }
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.Camera", lpparam.classLoader, "setPreviewDisplay", SurfaceHolder.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                if (!isCurrentCameraActive()) {
                    showMissingSourceToastIfNeeded(lpparam.packageName);
                    return;
                }
                XposedBridge.log("【VCAM】添加Surfaceview预览");
                mcamera1 = (Camera) param.thisObject;
                ori_holder = (SurfaceHolder) param.args[0];
                if (c1_fake_texture == null) {
                    c1_fake_texture = new SurfaceTexture(11);
                } else {
                    c1_fake_texture.release();
                    c1_fake_texture = new SurfaceTexture(11);
                }
                if (c1_fake_surface == null) {
                    c1_fake_surface = new Surface(c1_fake_texture);
                } else {
                    c1_fake_surface.release();
                    c1_fake_surface = new Surface(c1_fake_texture);
                }
                is_hooked = true;
                mcamera1.setPreviewTexture(c1_fake_texture);
                param.setResult(null);
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.camera2.CaptureRequest.Builder", lpparam.classLoader, "addTarget", Surface.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (param.args[0] == null || param.thisObject == null) {
                    return;
                }
                if (!isCurrentCameraActive()) {
                    showMissingSourceToastIfNeeded(lpparam.packageName);
                    return;
                }
                if (c2_virtual_surface == null || param.args[0].equals(c2_virtual_surface)) {
                    return;
                }
                if (param.args[0].toString().contains("Surface(name=null)")) {
                    if (c2_reader_Surfcae == null) {
                        c2_reader_Surfcae = (Surface) param.args[0];
                    } else if (!c2_reader_Surfcae.equals(param.args[0]) && c2_reader_Surfcae_1 == null) {
                        c2_reader_Surfcae_1 = (Surface) param.args[0];
                    }
                } else if (c2_preview_Surfcae == null) {
                    c2_preview_Surfcae = (Surface) param.args[0];
                } else if (!c2_preview_Surfcae.equals(param.args[0]) && c2_preview_Surfcae_1 == null) {
                    c2_preview_Surfcae_1 = (Surface) param.args[0];
                }
                XposedBridge.log("【VCAM】添加目标：" + param.args[0].toString());
                param.args[0] = c2_virtual_surface;
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.camera2.CaptureRequest.Builder", lpparam.classLoader, "removeTarget", Surface.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (param.args[0] == null || param.thisObject == null) {
                    return;
                }
                if (!isCurrentCameraActive()) {
                    return;
                }
                Surface surface = (Surface) param.args[0];
                if (surface.equals(c2_preview_Surfcae)) {
                    c2_preview_Surfcae = null;
                }
                if (surface.equals(c2_preview_Surfcae_1)) {
                    c2_preview_Surfcae_1 = null;
                }
                if (surface.equals(c2_reader_Surfcae_1)) {
                    c2_reader_Surfcae_1 = null;
                }
                if (surface.equals(c2_reader_Surfcae)) {
                    c2_reader_Surfcae = null;
                }
                XposedBridge.log("【VCAM】移除目标：" + param.args[0].toString());
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.camera2.CaptureRequest.Builder", lpparam.classLoader, "build", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                if (param.thisObject == null || param.thisObject.equals(c2_builder)) {
                    return;
                }
                if (!isCurrentCameraActive()) {
                    showMissingSourceToastIfNeeded(lpparam.packageName);
                    return;
                }
                c2_builder = (CaptureRequest.Builder) param.thisObject;
                XposedBridge.log("【VCAM】开始build请求");
                process_camera2_play();
            }
        });

        XposedHelpers.findAndHookMethod("android.media.ImageReader", lpparam.classLoader, "newInstance", int.class, int.class, int.class, int.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                c2_ori_width = (Integer) param.args[0];
                c2_ori_height = (Integer) param.args[1];
                imageReaderFormat = (Integer) param.args[2];
                if (!isCurrentCameraActive()) {
                    return;
                }
                XposedBridge.log("【VCAM】应用创建了渲染器：宽：" + param.args[0] + " 高：" + param.args[1] + "格式" + param.args[2]);
                need_to_show_toast = isToastEnabled();
                if (toast_content != null && need_to_show_toast) {
                    try {
                        Toast.makeText(toast_content, "应用创建了渲染器：\n宽：" + param.args[0] + "\n高：" + param.args[1] + "\n一般只需要宽高比与视频相同", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        XposedBridge.log("【VCAM】[toast]" + e.toString());
                    }
                }
            }
        });

        XposedHelpers.findAndHookMethod("android.hardware.camera2.CameraCaptureSession.CaptureCallback", lpparam.classLoader, "onCaptureFailed", CameraCaptureSession.class, CaptureRequest.class, CaptureFailure.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!isCurrentCameraActive()) {
                    return;
                }
                XposedBridge.log("【VCAM】onCaptureFailed原因：" + ((CaptureFailure) param.args[2]).getReason());
            }
        });
    }

    private void process_camera2_play() {
        if (!isCurrentCameraActive()) {
            return;
        }
        File stillImage = findStillImage();
        boolean hasVideo = new File(video_path + "virtual.mp4").exists();
        if (stillImage != null) {
            XposedBridge.log("【VCAM】检测到静态图片 " + stillImage.getName() + "，Camera2 通道尝试绘制静态帧");
            if (c2_reader_Surfcae != null) {
                drawStillToSurface(c2_reader_Surfcae, stillImage);
            }
            if (c2_preview_Surfcae != null) {
                drawStillToSurface(c2_preview_Surfcae, stillImage);
            }
            if (!hasVideo) {
                return;
            }
        }
        if (c2_reader_Surfcae != null) {
            if (c2_hw_decode_obj != null) {
                c2_hw_decode_obj.stopDecode();
                c2_hw_decode_obj = null;
            }
            c2_hw_decode_obj = new VideoToFrames();
            try {
                if (imageReaderFormat == 256) {
                    c2_hw_decode_obj.setSaveFrames("null", OutputImageFormat.JPEG);
                } else {
                    c2_hw_decode_obj.setSaveFrames("null", OutputImageFormat.NV21);
                }
                c2_hw_decode_obj.set_surfcae(c2_reader_Surfcae);
                c2_hw_decode_obj.decode(video_path + "virtual.mp4");
            } catch (Throwable th) {
                XposedBridge.log("【VCAM】" + th);
            }
        }
        if (c2_reader_Surfcae_1 != null) {
            if (c2_hw_decode_obj_1 != null) {
                c2_hw_decode_obj_1.stopDecode();
                c2_hw_decode_obj_1 = null;
            }
            c2_hw_decode_obj_1 = new VideoToFrames();
            try {
                if (imageReaderFormat == 256) {
                    c2_hw_decode_obj_1.setSaveFrames("null", OutputImageFormat.JPEG);
                } else {
                    c2_hw_decode_obj_1.setSaveFrames("null", OutputImageFormat.NV21);
                }
                c2_hw_decode_obj_1.set_surfcae(c2_reader_Surfcae_1);
                c2_hw_decode_obj_1.decode(video_path + "virtual.mp4");
            } catch (Throwable th) {
                XposedBridge.log("【VCAM】" + th);
            }
        }
        if (c2_preview_Surfcae != null) {
            if (c2_player == null) {
                c2_player = new MediaPlayer();
            } else {
                c2_player.release();
                c2_player = new MediaPlayer();
            }
            c2_player.setSurface(c2_preview_Surfcae);
            if (!isSoundEnabled()) {
                c2_player.setVolume(0.0f, 0.0f);
            }
            c2_player.setLooping(true);
            try {
                c2_player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                    @Override
                    public void onPrepared(MediaPlayer mp) {
                        if (c2_player != null) {
                            c2_player.start();
                        }
                    }
                });
                c2_player.setDataSource(video_path + "virtual.mp4");
                c2_player.prepare();
            } catch (Exception e) {
                XposedBridge.log("【VCAM】[c2player][" + c2_preview_Surfcae.toString() + "]" + e);
            }
        }
        if (c2_preview_Surfcae_1 != null) {
            if (c2_player_1 == null) {
                c2_player_1 = new MediaPlayer();
            } else {
                c2_player_1.release();
                c2_player_1 = new MediaPlayer();
            }
            c2_player_1.setSurface(c2_preview_Surfcae_1);
            if (!isSoundEnabled()) {
                c2_player_1.setVolume(0.0f, 0.0f);
            }
            c2_player_1.setLooping(true);
            try {
                c2_player_1.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                    @Override
                    public void onPrepared(MediaPlayer mp) {
                        if (c2_player_1 != null) {
                            c2_player_1.start();
                        }
                    }
                });
                c2_player_1.setDataSource(video_path + "virtual.mp4");
                c2_player_1.prepare();
            } catch (Exception e) {
                XposedBridge.log("【VCAM】[c2player1][" + c2_preview_Surfcae_1.toString() + "]" + e);
            }
        }
        XposedBridge.log("【VCAM】Camera2处理过程完全执行");
    }

    private Surface create_virtual_surface() {
        if (this.need_recreate) {
            if (c2_virtual_surfaceTexture != null) {
                c2_virtual_surfaceTexture.release();
                c2_virtual_surfaceTexture = null;
            }
            if (c2_virtual_surface != null) {
                c2_virtual_surface.release();
                c2_virtual_surface = null;
            }
            c2_virtual_surfaceTexture = new SurfaceTexture(15);
            c2_virtual_surface = new Surface(c2_virtual_surfaceTexture);
            this.need_recreate = false;
        } else if (c2_virtual_surface == null) {
            this.need_recreate = true;
            c2_virtual_surface = create_virtual_surface();
        }
        XposedBridge.log("【VCAM】【重建垃圾场】" + c2_virtual_surface.toString());
        return c2_virtual_surface;
    }

    private void hookCameraDeviceClass(Class<?> deviceClass) {
        if (!hookedCameraDeviceClasses.add(deviceClass)) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(deviceClass, "close", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    releaseCamera2Resources();
                }
            });
        } catch (Throwable ignored) {
        }

        XposedHelpers.findAndHookMethod(deviceClass, "createCaptureSession", List.class, CameraCaptureSession.StateCallback.class, Handler.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                if (!isCurrentCameraActive() || c2_virtual_surface == null) {
                    return;
                }
                if (param.args[0] != null) {
                    XposedBridge.log("【VCAM】createCaptureSession创捷捕获，原始:" + param.args[0].toString() + "虚拟：" + c2_virtual_surface.toString());
                    param.args[0] = Arrays.asList(c2_virtual_surface);
                    if (param.args[1] != null) {
                        process_camera2Session_callback((CameraCaptureSession.StateCallback) param.args[1]);
                    }
                }
            }
        });

        if (Build.VERSION.SDK_INT >= 24) {
            XposedHelpers.findAndHookMethod(deviceClass, "createCaptureSessionByOutputConfigurations", List.class, CameraCaptureSession.StateCallback.class, Handler.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    super.beforeHookedMethod(param);
                    if (!isCurrentCameraActive() || c2_virtual_surface == null) {
                        return;
                    }
                    if (param.args[0] != null) {
                        outputConfiguration = new OutputConfiguration(c2_virtual_surface);
                        param.args[0] = Arrays.asList(outputConfiguration);
                        XposedBridge.log("【VCAM】执行了createCaptureSessionByOutputConfigurations-144777");
                        if (param.args[1] != null) {
                            process_camera2Session_callback((CameraCaptureSession.StateCallback) param.args[1]);
                        }
                    }
                }
            });
        }

        XposedHelpers.findAndHookMethod(deviceClass, "createConstrainedHighSpeedCaptureSession", List.class, CameraCaptureSession.StateCallback.class, Handler.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                super.beforeHookedMethod(param);
                if (!isCurrentCameraActive() || c2_virtual_surface == null) {
                    return;
                }
                if (param.args[0] != null) {
                    param.args[0] = Arrays.asList(c2_virtual_surface);
                    XposedBridge.log("【VCAM】执行了 createConstrainedHighSpeedCaptureSession -5484987");
                    if (param.args[1] != null) {
                        process_camera2Session_callback((CameraCaptureSession.StateCallback) param.args[1]);
                    }
                }
            }
        });

        if (Build.VERSION.SDK_INT >= 23) {
            XposedHelpers.findAndHookMethod(deviceClass, "createReprocessableCaptureSession", InputConfiguration.class, List.class, CameraCaptureSession.StateCallback.class, Handler.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    super.beforeHookedMethod(param);
                    if (!isCurrentCameraActive() || c2_virtual_surface == null) {
                        return;
                    }
                    if (param.args[1] != null) {
                        param.args[1] = Arrays.asList(c2_virtual_surface);
                        XposedBridge.log("【VCAM】执行了 createReprocessableCaptureSession ");
                        if (param.args[2] != null) {
                            process_camera2Session_callback((CameraCaptureSession.StateCallback) param.args[2]);
                        }
                    }
                }
            });
        }

        if (Build.VERSION.SDK_INT >= 24) {
            XposedHelpers.findAndHookMethod(deviceClass, "createReprocessableCaptureSessionByConfigurations", InputConfiguration.class, List.class, CameraCaptureSession.StateCallback.class, Handler.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    super.beforeHookedMethod(param);
                    if (!isCurrentCameraActive() || c2_virtual_surface == null) {
                        return;
                    }
                    if (param.args[1] != null) {
                        outputConfiguration = new OutputConfiguration(c2_virtual_surface);
                        param.args[1] = Arrays.asList(outputConfiguration);
                        XposedBridge.log("【VCAM】执行了 createReprocessableCaptureSessionByConfigurations");
                        if (param.args[2] != null) {
                            process_camera2Session_callback((CameraCaptureSession.StateCallback) param.args[2]);
                        }
                    }
                }
            });
        }

        if (Build.VERSION.SDK_INT >= 28) {
            XposedHelpers.findAndHookMethod(deviceClass, "createCaptureSession", SessionConfiguration.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    super.beforeHookedMethod(param);
                    if (!isCurrentCameraActive() || c2_virtual_surface == null) {
                        return;
                    }
                    if (param.args[0] != null) {
                        XposedBridge.log("【VCAM】执行了 createCaptureSession -5484987");
                        sessionConfiguration = (SessionConfiguration) param.args[0];
                        outputConfiguration = new OutputConfiguration(c2_virtual_surface);
                        fake_sessionConfiguration = new SessionConfiguration(
                                sessionConfiguration.getSessionType(),
                                Arrays.asList(outputConfiguration),
                                sessionConfiguration.getExecutor(),
                                sessionConfiguration.getStateCallback());
                        param.args[0] = fake_sessionConfiguration;
                        process_camera2Session_callback(sessionConfiguration.getStateCallback());
                    }
                }
            });
        }
    }

    private void process_camera2_init(Class<?> cls) {
        if (!hookedStateCallbackClasses.add(cls)) {
            return;
        }
        XposedHelpers.findAndHookMethod(cls, "onOpened", CameraDevice.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                releaseCamera2Resources();
                if (!isCurrentCameraActive()) {
                    if (toast_content != null) {
                        showMissingSourceToastIfNeeded(toast_content.getPackageName());
                    }
                    return;
                }
                need_recreate = true;
                create_virtual_surface();
                XposedBridge.log("【VCAM】打开相机C2");
                if (param.args[0] != null) {
                    hookCameraDeviceClass(param.args[0].getClass());
                }
            }
        });

        XposedHelpers.findAndHookMethod(cls, "onError", CameraDevice.class, int.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                XposedBridge.log("【VCAM】相机错误onerror：" + ((Integer) param.args[1]));
            }
        });

        XposedHelpers.findAndHookMethod(cls, "onDisconnected", CameraDevice.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                releaseCamera2Resources();
                XposedBridge.log("【VCAM】相机断开onDisconnected ：");
            }
        });
    }

    private void process_a_shot_jpeg(XC_MethodHook.MethodHookParam param, int index) {
        try {
            XposedBridge.log("【VCAM】第二个jpeg:" + param.args[index].toString());
        } catch (Exception e) {
            XposedBridge.log("【VCAM】" + e);
        }
        Class<?> cbClass = param.args[index].getClass();
        if (!hookedJpegCallbackClasses.add(cbClass)) {
            return;
        }
        XposedHelpers.findAndHookMethod(cbClass, "onPictureTaken", byte[].class, Camera.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param2) throws Throwable {
                if (!isCurrentCameraActive()) {
                    return;
                }
                try {
                    Camera camera = (Camera) param2.args[1];
                    onemwidth = camera.getParameters().getPreviewSize().width;
                    onemhight = camera.getParameters().getPreviewSize().height;
                    XposedBridge.log("【VCAM】JPEG拍照回调初始化：宽：" + onemwidth + "高：" + onemhight + "对应的类：" + camera.toString());
                    need_to_show_toast = isToastEnabled();
                    if (toast_content != null && need_to_show_toast) {
                        try {
                            Toast.makeText(toast_content, "发现拍照\n宽：" + onemwidth + "\n高：" + onemhight + "\n格式：JPEG", Toast.LENGTH_SHORT).show();
                        } catch (Exception e) {
                            XposedBridge.log("【VCAM】[toast]" + e.toString());
                        }
                    }
                    Bitmap bmp = getBMP(video_path + "1000.bmp");
                    if (bmp != null) {
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        bmp.compress(Bitmap.CompressFormat.JPEG, 100, baos);
                        param2.args[0] = baos.toByteArray();
                    }
                } catch (Exception e) {
                    XposedBridge.log("【VCAM】" + e.toString());
                }
            }
        });
    }

    private void process_a_shot_YUV(XC_MethodHook.MethodHookParam param) {
        try {
            XposedBridge.log("【VCAM】发现拍照YUV:" + param.args[1].toString());
        } catch (Exception e) {
            XposedBridge.log("【VCAM】" + e);
        }
        Class<?> cbClass = param.args[1].getClass();
        if (!hookedYuvCallbackClasses.add(cbClass)) {
            return;
        }
        XposedHelpers.findAndHookMethod(cbClass, "onPictureTaken", byte[].class, Camera.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param2) throws Throwable {
                if (!isCurrentCameraActive()) {
                    return;
                }
                try {
                    Camera camera = (Camera) param2.args[1];
                    onemwidth = camera.getParameters().getPreviewSize().width;
                    onemhight = camera.getParameters().getPreviewSize().height;
                    XposedBridge.log("【VCAM】YUV拍照回调初始化：宽：" + onemwidth + "高：" + onemhight + "对应的类：" + camera.toString());
                    need_to_show_toast = isToastEnabled();
                    if (toast_content != null && need_to_show_toast) {
                        try {
                            Toast.makeText(toast_content, "发现拍照\n宽：" + onemwidth + "\n高：" + onemhight + "\n格式：YUV_420_888", Toast.LENGTH_SHORT).show();
                        } catch (Exception e) {
                            XposedBridge.log("【VCAM】[toast]" + e.toString());
                        }
                    }
                    Bitmap bmp = getBMP(video_path + "1000.bmp");
                    if (bmp != null) {
                        input = getYUVByBitmap(bmp);
                        param2.args[0] = input;
                    }
                } catch (Exception e) {
                    XposedBridge.log("【VCAM】" + e.toString());
                }
            }
        });
    }

    private void process_callback(XC_MethodHook.MethodHookParam param) {
        final Class<?> cls = param.args[0].getClass();
        if (!isCurrentCameraActive()) {
            if (toast_content != null) {
                showMissingSourceToastIfNeeded(toast_content.getPackageName());
            }
            return;
        }
        if (!hookedPreviewCallbackClasses.add(cls)) {
            return;
        }
        XposedHelpers.findAndHookMethod(cls, "onPreviewFrame", byte[].class, Camera.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param2) throws Throwable {
                if (!isCurrentCameraActive()) {
                    return;
                }
                Camera cam = (Camera) param2.args[1];
                if (cam != null && cam.equals(camera_onPreviewFrame)) {
                    while (data_buffer == null) {
                    }
                    System.arraycopy(data_buffer, 0, param2.args[0], 0, Math.min(data_buffer.length, ((byte[]) param2.args[0]).length));
                    return;
                }
                camera_callback_calss = cls;
                camera_onPreviewFrame = cam;
                mwidth = camera_onPreviewFrame.getParameters().getPreviewSize().width;
                mhight = camera_onPreviewFrame.getParameters().getPreviewSize().height;
                XposedBridge.log("【VCAM】帧预览回调初始化：宽：" + mwidth + " 高：" + mhight + " 帧率：" + camera_onPreviewFrame.getParameters().getPreviewFrameRate());
                need_to_show_toast = isToastEnabled();
                if (toast_content != null && need_to_show_toast) {
                    try {
                        Toast.makeText(toast_content, "发现预览\n宽：" + mwidth + "\n高：" + mhight + "\n需要视频分辨率与其完全相同", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        XposedBridge.log("【VCAM】[toast]" + e.toString());
                    }
                }
                File stillImage = findStillImage();
                if (stillImage != null) {
                    try {
                        Bitmap bmp = BitmapFactory.decodeFile(stillImage.getAbsolutePath());
                        if (bmp != null) {
                            if (bmp.getWidth() != mwidth || bmp.getHeight() != mhight) {
                                bmp = Bitmap.createScaledBitmap(bmp, mwidth, mhight, true);
                            }
                            data_buffer = getYUVByBitmap(bmp);
                            XposedBridge.log("【VCAM】静态图片模式：" + stillImage.getName() + " -> " + mwidth + "x" + mhight);
                        }
                    } catch (Throwable th) {
                        XposedBridge.log("【VCAM】图片加载失败: " + th);
                    }
                } else {
                    if (hw_decode_obj != null) {
                        hw_decode_obj.stopDecode();
                    }
                    hw_decode_obj = new VideoToFrames();
                    hw_decode_obj.setSaveFrames("", OutputImageFormat.NV21);
                    hw_decode_obj.decode(video_path + "virtual.mp4");
                    while (data_buffer == null) {
                    }
                }
                System.arraycopy(data_buffer, 0, param2.args[0], 0, Math.min(data_buffer.length, ((byte[]) param2.args[0]).length));
            }
        });
    }

    private void process_camera2Session_callback(CameraCaptureSession.StateCallback callback) {
        if (callback == null) {
            return;
        }
        Class<?> cls = callback.getClass();
        if (!hookedSessionCallbackClasses.add(cls)) {
            return;
        }
        XposedHelpers.findAndHookMethod(cls, "onConfigureFailed", CameraCaptureSession.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                XposedBridge.log("【VCAM】onConfigureFailed ：" + param.args[0].toString());
            }
        });
        XposedHelpers.findAndHookMethod(cls, "onConfigured", CameraCaptureSession.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                XposedBridge.log("【VCAM】onConfigured ：" + param.args[0].toString());
            }
        });
        XposedHelpers.findAndHookMethod(cls, "onClosed", CameraCaptureSession.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                XposedBridge.log("【VCAM】onClosed ：" + param.args[0].toString());
            }
        });
    }

    private Bitmap getBMP(String path) throws Throwable {
        return BitmapFactory.decodeFile(path);
    }

    private static byte[] rgb2YCbCr420(int[] pixels, int width, int height) {
        int len = width * height;
        byte[] yuv = new byte[len * 3 / 2];
        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                int idx = i * width + j;
                int rgb = pixels[idx] & 0x00FFFFFF;
                int r = rgb & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = (rgb >> 16) & 0xFF;
                int y = ((66 * r + 129 * g + 25 * b + 128) >> 8) + 16;
                int u = ((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128;
                int v = ((112 * r - 94 * g - 18 * b + 128) >> 8) + 128;
                y = y < 16 ? 16 : Math.min(y, 255);
                u = u < 0 ? 0 : Math.min(u, 255);
                v = v < 0 ? 0 : Math.min(v, 255);
                yuv[idx] = (byte) y;
                int uvIdx = len + (i >> 1) * width + (j & ~1);
                yuv[uvIdx] = (byte) u;
                yuv[uvIdx + 1] = (byte) v;
            }
        }
        return yuv;
    }

    private static byte[] getYUVByBitmap(Bitmap bitmap) {
        if (bitmap == null) {
            return null;
        }
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        return rgb2YCbCr420(pixels, width, height);
    }
}
