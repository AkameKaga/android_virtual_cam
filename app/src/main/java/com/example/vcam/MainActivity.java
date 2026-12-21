package com.example.vcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_COMMON = 1001;
    private static final int REQ_FRONT = 1002;
    private static final int REQ_BACK = 1003;

    // Original 5 module switches
    private Switch force_show_switch;
    private Switch disable_switch;
    private Switch play_sound_switch;
    private Switch force_private_dir;
    private Switch disable_toast_switch;

    // New 3 independent asset channel switches
    private Switch switch_front_asset;
    private Switch switch_back_asset;
    private Switch switch_common_asset;

    // Visual status & feedback views
    private TextView badge_module_status;
    private TextView chip_overview_front;
    private TextView chip_overview_back;
    private TextView chip_overview_common;
    private TextView text_assets_counter;

    private View card_asset_front;
    private View card_asset_back;
    private View card_asset_common;

    private TextView badge_front_state;
    private TextView badge_back_state;
    private TextView badge_common_state;

    private TextView text_front_desc;
    private TextView text_back_desc;
    private TextView text_common_desc;

    private TextView text_front_file;
    private TextView text_back_file;
    private TextView text_common_file;

    private TextView text_status;
    private View banner_permission;

    private boolean isSyncingUi = false;

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (grantResults.length > 0) {
            if (grantResults[0] == -1) {
                Toast.makeText(this, R.string.permission_lack_warn, Toast.LENGTH_SHORT).show();
            } else {
                File dir = new File(camera1Root());
                if (!dir.exists()) {
                    dir.mkdirs();
                }
            }
            sync_statue_with_files();
            refresh_status();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        sync_statue_with_files();
        refresh_status();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Bind hero & permission views
        badge_module_status = findViewById(R.id.badge_module_status);
        chip_overview_front = findViewById(R.id.chip_overview_front);
        chip_overview_back = findViewById(R.id.chip_overview_back);
        chip_overview_common = findViewById(R.id.chip_overview_common);
        text_assets_counter = findViewById(R.id.text_assets_counter);
        banner_permission = findViewById(R.id.banner_permission);

        // Bind asset cards & 3 independent switches
        card_asset_front = findViewById(R.id.card_asset_front);
        card_asset_back = findViewById(R.id.card_asset_back);
        card_asset_common = findViewById(R.id.card_asset_common);

        badge_front_state = findViewById(R.id.badge_front_state);
        badge_back_state = findViewById(R.id.badge_back_state);
        badge_common_state = findViewById(R.id.badge_common_state);

        text_front_desc = findViewById(R.id.text_front_desc);
        text_back_desc = findViewById(R.id.text_back_desc);
        text_common_desc = findViewById(R.id.text_common_desc);

        text_front_file = findViewById(R.id.text_front_file);
        text_back_file = findViewById(R.id.text_back_file);
        text_common_file = findViewById(R.id.text_common_file);

        switch_front_asset = findViewById(R.id.switch_front_asset);
        switch_back_asset = findViewById(R.id.switch_back_asset);
        switch_common_asset = findViewById(R.id.switch_common_asset);

        // Bind original 5 switches
        force_show_switch = findViewById(R.id.switch1);
        disable_switch = findViewById(R.id.switch2);
        play_sound_switch = findViewById(R.id.switch3);
        force_private_dir = findViewById(R.id.switch4);
        disable_toast_switch = findViewById(R.id.switch5);

        text_status = findViewById(R.id.text_status);

        // Repo buttons (original behavior preserved)
        Button githubBtn = findViewById(R.id.button);
        Button giteeBtn = findViewById(R.id.button2);
        githubBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/w2016561536/android_virtual_cam")));
            }
        });
        giteeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://gitee.com/w2016561536/android_virtual_cam")));
            }
        });

        findViewById(R.id.btn_grant_permission).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                request_permission();
            }
        });

        // Media picker buttons (original behavior preserved)
        findViewById(R.id.btn_pick_front).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickMedia(REQ_FRONT);
            }
        });
        findViewById(R.id.btn_pick_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickMedia(REQ_BACK);
            }
        });
        findViewById(R.id.btn_pick_common).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickMedia(REQ_COMMON);
            }
        });

        // Bind 3 independent asset switches (checked = enabled = disable_*.jpg absent)
        bindInvertedFlagSwitch(switch_front_asset, HookMain.FLAG_DISABLE_FRONT, "前置素材");
        bindInvertedFlagSwitch(switch_back_asset, HookMain.FLAG_DISABLE_BACK, "后置素材");
        bindInvertedFlagSwitch(switch_common_asset, HookMain.FLAG_DISABLE_COMMON, "通用素材");

        // Allow tapping asset header row to toggle its switch
        bindRowToggle(findViewById(R.id.row_front_header), switch_front_asset);
        bindRowToggle(findViewById(R.id.row_back_header), switch_back_asset);
        bindRowToggle(findViewById(R.id.row_common_header), switch_common_asset);

        // Bind original 5 module switches (checked = flag file present)
        bindDirectFlagSwitch(disable_switch, HookMain.FLAG_DISABLE_ALL);
        bindDirectFlagSwitch(force_show_switch, HookMain.FLAG_FORCE_SHOW);
        bindDirectFlagSwitch(play_sound_switch, HookMain.FLAG_NO_SILENT);
        bindDirectFlagSwitch(force_private_dir, HookMain.FLAG_PRIVATE_DIR);
        bindDirectFlagSwitch(disable_toast_switch, HookMain.FLAG_NO_TOAST);

        // Allow tapping entire settings rows
        bindRowToggle(findViewById(R.id.row_switch1), force_show_switch);
        bindRowToggle(findViewById(R.id.row_switch2), disable_switch);
        bindRowToggle(findViewById(R.id.row_switch3), play_sound_switch);
        bindRowToggle(findViewById(R.id.row_switch4), force_private_dir);
        bindRowToggle(findViewById(R.id.row_switch5), disable_toast_switch);

        sync_statue_with_files();
        refresh_status();
    }

    private String camera1Root() {
        return Environment.getExternalStorageDirectory().getAbsolutePath() + "/DCIM/Camera1/";
    }

    private void bindRowToggle(View row, final Switch targetSwitch) {
        if (row == null || targetSwitch == null) return;
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                targetSwitch.setChecked(!targetSwitch.isChecked());
            }
        });
    }

    private void bindDirectFlagSwitch(Switch sw, final String flagFileName) {
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isSyncingUi) {
                    return;
                }
                if (!has_permission()) {
                    request_permission();
                } else {
                    setFlagFilePresent(flagFileName, isChecked);
                }
                sync_statue_with_files();
            }
        });
    }

    private void bindInvertedFlagSwitch(Switch sw, final String disableFlagFileName, final String label) {
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isEnabled) {
                if (isSyncingUi) {
                    return;
                }
                if (!has_permission()) {
                    request_permission();
                } else {
                    boolean ok = setFlagFilePresent(disableFlagFileName, !isEnabled);
                    if (ok) {
                        setStatus(label + (isEnabled ? "已开启" : "已关闭（不占用对应镜头资源）"));
                    }
                }
                sync_statue_with_files();
            }
        });
    }

    private boolean setFlagFilePresent(String fileName, boolean shouldExist) {
        File dir = new File(camera1Root());
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File file = new File(dir, fileName);
        if (file.exists() == shouldExist) {
            return true;
        }
        if (shouldExist) {
            try {
                boolean created = file.createNewFile();
                MediaScannerConnection.scanFile(this, new String[]{file.getAbsolutePath()}, null, null);
                return created || file.exists();
            } catch (IOException e) {
                e.printStackTrace();
                Toast.makeText(this, "写入配置失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                return false;
            }
        } else {
            boolean deleted = file.delete();
            MediaScannerConnection.scanFile(this, new String[]{file.getAbsolutePath()}, null, null);
            return deleted || !file.exists();
        }
    }

    private void pickMedia(int reqCode) {
        if (!has_permission()) {
            request_permission();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"video/*", "image/*"});
        try {
            startActivityForResult(intent, reqCode);
        } catch (Exception e) {
            Toast.makeText(this, "打不开文件选择器: " + e, Toast.LENGTH_LONG).show();
        }
    }

    private String dirForReq(int reqCode) {
        String root = camera1Root();
        if (reqCode == REQ_FRONT) {
            return root + "front/";
        }
        if (reqCode == REQ_BACK) {
            return root + "back/";
        }
        return root;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        final String targetDir = dirForReq(requestCode);
        final String label;
        if (requestCode == REQ_FRONT) {
            label = "前置";
        } else if (requestCode == REQ_BACK) {
            label = "后置";
        } else {
            label = "通用";
        }
        setStatus(label + "素材处理中…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String resultMsg;
                try {
                    new File(targetDir).mkdirs();
                    String mime = getContentResolver().getType(uri);
                    if (mime == null || !mime.startsWith("image/")) {
                        File outVideo = new File(targetDir, "virtual.mp4");
                        long bytes = copyUriToFile(uri, outVideo);
                        resultMsg = label + "视频已原样复制（" + formatSize(bytes) + "）→ " + outVideo.getAbsolutePath();
                    } else {
                        String ext;
                        if (mime.contains("png")) {
                            ext = "png";
                        } else if (mime.contains("webp")) {
                            ext = "webp";
                        } else if (mime.contains("bmp")) {
                            ext = "bmp";
                        } else {
                            ext = "jpg";
                        }
                        File outImage = new File(targetDir, "virtual." + ext);
                        String[] exts = {"jpg", "jpeg", "png", "webp", "bmp"};
                        for (String other : exts) {
                            File old = new File(targetDir, "virtual." + other);
                            if (!old.getAbsolutePath().equals(outImage.getAbsolutePath()) && old.exists()) {
                                old.delete();
                            }
                        }
                        long bytes = copyUriToFile(uri, outImage);
                        resultMsg = label + "图片已原样保存（" + formatSize(bytes) + "）→ " + outImage.getAbsolutePath();
                    }
                } catch (Throwable th) {
                    resultMsg = label + "素材处理失败：" + th;
                }
                final String finalMsg = resultMsg;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        setStatus(finalMsg);
                        Toast.makeText(MainActivity.this, finalMsg, Toast.LENGTH_LONG).show();
                        refresh_status();
                    }
                });
            }
        }).start();
    }

    private long copyUriToFile(Uri uri, File outFile) throws IOException {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) {
            throw new IOException("打不开输入流");
        }
        FileOutputStream out = new FileOutputStream(outFile);
        byte[] buf = new byte[65536];
        long total = 0;
        try {
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                total += n;
            }
        } finally {
            try { out.close(); } catch (IOException ignored) {}
            try { in.close(); } catch (IOException ignored) {}
        }
        return total;
    }

    private void setStatus(String msg) {
        if (text_status != null) {
            text_status.setText(msg);
        }
    }

    private void refresh_status() {
        String root = camera1Root();
        String frontInfo = describeSource(new File(root + "front/"));
        String backInfo = describeSource(new File(root + "back/"));
        String commonInfo = describeSource(new File(root));

        if (text_front_file != null) {
            text_front_file.setText(frontInfo);
        }
        if (text_back_file != null) {
            text_back_file.setText(backInfo);
        }
        if (text_common_file != null) {
            text_common_file.setText(commonInfo);
        }
    }

    private String describeSource(File dir) {
        File video = new File(dir, "virtual.mp4");
        if (video.exists() && video.length() > 0) {
            return "视频 MP4 · " + formatSize(video.length());
        }
        String[] exts = {"jpg", "jpeg", "png", "webp", "bmp"};
        for (String ext : exts) {
            File img = new File(dir, "virtual." + ext);
            if (img.exists() && img.length() > 0) {
                return "图片 " + ext.toUpperCase(Locale.US) + " · " + formatSize(img.length());
            }
        }
        return "未设置素材";
    }

    private String formatSize(long bytes) {
        if (bytes >= 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        }
        return Math.max(1L, bytes / 1024L) + " KB";
    }

    public void request_permission() {
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") == -1
                    || checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == -1) {
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle(R.string.permission_lack_warn);
                builder.setMessage(R.string.permission_description);
                builder.setNegativeButton(R.string.negative, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Toast.makeText(MainActivity.this, R.string.permission_lack_warn, Toast.LENGTH_SHORT).show();
                    }
                });
                builder.setPositiveButton(R.string.positive, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        requestPermissions(new String[]{
                                "android.permission.READ_EXTERNAL_STORAGE",
                                "android.permission.WRITE_EXTERNAL_STORAGE"
                        }, 1);
                    }
                });
                builder.show();
            }
        }
    }

    public boolean has_permission() {
        if (Build.VERSION.SDK_INT >= 23) {
            return checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != -1
                    && checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != -1;
        }
        return true;
    }

    public void sync_statue_with_files() {
        Log.d(getApplication().getPackageName(), "【VCAM】[sync]同步开关状态");
        boolean granted = has_permission();
        if (banner_permission != null) {
            banner_permission.setVisibility(granted ? View.GONE : View.VISIBLE);
        }
        if (!granted) {
            request_permission();
        } else {
            File dir = new File(camera1Root());
            if (!dir.exists()) {
                dir.mkdirs();
            }
        }

        String root = camera1Root();
        boolean moduleDisabled = new File(root + HookMain.FLAG_DISABLE_ALL).exists();
        boolean forceShow = new File(root + HookMain.FLAG_FORCE_SHOW).exists();
        boolean playSound = new File(root + HookMain.FLAG_NO_SILENT).exists();
        boolean privateDir = new File(root + HookMain.FLAG_PRIVATE_DIR).exists();
        boolean noToast = new File(root + HookMain.FLAG_NO_TOAST).exists();

        boolean frontEnabled = !new File(root + HookMain.FLAG_DISABLE_FRONT).exists();
        boolean backEnabled = !new File(root + HookMain.FLAG_DISABLE_BACK).exists();
        boolean commonEnabled = !new File(root + HookMain.FLAG_DISABLE_COMMON).exists();

        isSyncingUi = true;
        try {
            disable_switch.setChecked(moduleDisabled);
            force_show_switch.setChecked(forceShow);
            play_sound_switch.setChecked(playSound);
            force_private_dir.setChecked(privateDir);
            disable_toast_switch.setChecked(noToast);

            switch_front_asset.setChecked(frontEnabled);
            switch_back_asset.setChecked(backEnabled);
            switch_common_asset.setChecked(commonEnabled);
        } finally {
            isSyncingUi = false;
        }

        updateVisualStates(moduleDisabled, frontEnabled, backEnabled, commonEnabled);
    }

    private void updateVisualStates(boolean moduleDisabled, boolean frontEnabled, boolean backEnabled, boolean commonEnabled) {
        // Hero module status pill
        if (badge_module_status != null) {
            if (moduleDisabled) {
                badge_module_status.setText(R.string.status_paused);
                badge_module_status.setBackgroundResource(R.drawable.bg_badge_warning);
                badge_module_status.setTextColor(getResources().getColor(R.color.vcam_amber_text));
            } else {
                badge_module_status.setText(R.string.status_running);
                badge_module_status.setBackgroundResource(R.drawable.bg_badge_active);
                badge_module_status.setTextColor(getResources().getColor(R.color.vcam_emerald));
            }
        }

        // Active channel counter
        int activeCount = (frontEnabled ? 1 : 0) + (backEnabled ? 1 : 0) + (commonEnabled ? 1 : 0);
        if (text_assets_counter != null) {
            text_assets_counter.setText("已开启 " + activeCount + "/3");
        }

        // Overview chips in Hero card
        updateOverviewChip(chip_overview_front, "前置", frontEnabled, moduleDisabled);
        updateOverviewChip(chip_overview_back, "后置", backEnabled, moduleDisabled);
        updateOverviewChip(chip_overview_common, "通用", commonEnabled, moduleDisabled);

        // Asset cards styling & copy
        updateAssetCardStyle(card_asset_front, badge_front_state, text_front_desc, frontEnabled,
                R.string.asset_front_desc_on, R.string.asset_front_desc_off);
        updateAssetCardStyle(card_asset_back, badge_back_state, text_back_desc, backEnabled,
                R.string.asset_back_desc_on, R.string.asset_back_desc_off);
        updateAssetCardStyle(card_asset_common, badge_common_state, text_common_desc, commonEnabled,
                R.string.asset_common_desc_on, R.string.asset_common_desc_off);
    }

    private void updateOverviewChip(TextView chip, String name, boolean enabled, boolean moduleDisabled) {
        if (chip == null) return;
        if (moduleDisabled) {
            chip.setText(name + " · 暂停");
            chip.setBackgroundResource(R.drawable.bg_badge_warning);
            chip.setTextColor(getResources().getColor(R.color.vcam_amber_text));
        } else if (enabled) {
            chip.setText(name + " · 开启");
            chip.setBackgroundResource(R.drawable.bg_badge_active);
            chip.setTextColor(getResources().getColor(R.color.vcam_emerald));
        } else {
            chip.setText(name + " · 关闭");
            chip.setBackgroundResource(R.drawable.bg_badge_inactive);
            chip.setTextColor(getResources().getColor(R.color.vcam_slate));
        }
    }

    private void updateAssetCardStyle(View card, TextView badge, TextView desc, boolean enabled, int descOnRes, int descOffRes) {
        if (card != null) {
            card.setBackgroundResource(enabled ? R.drawable.bg_asset_card_active : R.drawable.bg_asset_card_inactive);
        }
        if (badge != null) {
            badge.setText(enabled ? R.string.status_enabled : R.string.status_disabled);
            badge.setBackgroundResource(enabled ? R.drawable.bg_badge_active : R.drawable.bg_badge_inactive);
            badge.setTextColor(getResources().getColor(enabled ? R.color.vcam_emerald : R.color.vcam_slate));
        }
        if (desc != null) {
            desc.setText(enabled ? descOnRes : descOffRes);
            desc.setTextColor(getResources().getColor(enabled ? R.color.vcam_text_secondary : R.color.vcam_text_tertiary));
        }
    }
}
