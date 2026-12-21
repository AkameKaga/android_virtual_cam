# android_virtual_cam (VCAM Plus Fork)

[简体中文](./README.md) | [繁體中文](./README_tc.md) | [English](./README_en.md)

基于 Xposed / LSPosed 的 Android 虚拟摄像头模块，Fork 自 [w2016561536/android_virtual_cam](https://github.com/w2016561536/android_virtual_cam)。

> [!CAUTION]
> **免责声明**：本项目仅供 Android 开发学习、相机 Hook 原理研究与合法的本地测试使用。**严禁用于任何违法违规、欺诈或违反第三方服务协议的用途，一切直接或间接后果与法律责任均由使用者自行承担。**

---

## 本 Fork 主要改进（v4.6-vcam-plus）

1. **全新现代化卡片式 UI**：重构主界面布局，顶部提供模块运行状态与前置/后置双路启用状态总览，支持直接点击整行切换开关。
2. **前置 / 后置双路独立素材通道（已移除通用回退通道）**：
   - **前置摄像头素材**：独立存放于 `DCIM/Camera1/front/`，通过独立开关控制（对应标记文件 `disable_front.jpg`）；
   - **后置摄像头素材**：独立存放于 `DCIM/Camera1/back/`，通过独立开关控制（对应标记文件 `disable_back.jpg`）；
   - 关闭某一路开关后，对应镜头立刻恢复原生直通并释放虚拟媒体资源，互不干扰。
3. **内置一键素材导入（支持视频与静态图片）**：
   - 在 App 内直接点击「选择素材」即可导入视频（保存为 `virtual.mp4`）或静态图片（`jpg / png / webp / bmp`，保存为 `virtual.<ext>`），无需手动拷贝重命名；
   - 实时显示当前前后置通道已加载素材的格式与文件大小。
4. **完整保留原版全局控制开关**：
   - 强制显示目录重定向提示（`force_show.jpg`）
   - 临时关闭模块（`disable.jpg`）
   - 播放视频声音（`no-silent.jpg`）
   - 强制使用应用私有目录（`private_dir.jpg`）
   - 关闭 Toast 提示（`no_toast.jpg`）

---

## 支持平台

- Android 5.0+（需 Xposed / LSPosed 等框架）

## 使用方法

1. 安装本模块并在 LSPosed / Xposed 中启用，勾选需要生效的目标应用作用域（无需勾选系统框架）。
2. 打开 **VCAM** App 并授予存储读写权限，自动初始化 `/[内部存储]/DCIM/Camera1/` 目录。
3. 在「前置摄像头素材」或「后置摄像头素材」卡片中：
   - 点击「选择素材」直接导入视频或图片；
   - 通过对应开关按需单独启用或关闭前置 / 后置替换。
4. 若目标应用未获得外部存储读取权限，模块会自动重定向至该应用的私有目录 `/[内部存储]/Android/data/[应用包名]/files/Camera1/`（前置/后置子目录同样为 `front/` 与 `back/`）。
5. 预览分辨率与方向适配：
   - 打开目标应用相机预览时，若出现分辨率气泡提示（`宽：... 高：...`），按对应分辨率调整素材可避免花屏或拉伸；
   - 前置摄像头在部分机型/应用中可能需要水平翻转并右旋 90 度，请按实测画面调整。

## 常见问题

- **Q1：开启开关但画面没有替换？**
  - 检查 LSPosed 作用域是否勾选了目标应用并重启了目标应用；确认对应的「前置」或「后置」通道开关处于开启状态且已导入素材，且「临时关闭模块」未开启。
- **Q2：画面花屏或变形？**
  - 视频分辨率与目标应用相机预览分辨率不匹配，按 Toast 提示的宽高重新导出视频即可。
- **Q3：画面黑屏或相机启动失败？**
  - 部分系统相机或特殊相机实现不支持 Hook 替换；如使用私有目录模式，请确认素材已放置于目标应用私有目录对应的 `front/` 或 `back/` 目录下。

## 致谢与上游项目

- 上游原项目：[w2016561536/android_virtual_cam](https://github.com/w2016561536/android_virtual_cam)（Gitee：[w2016561536/android_virtual_cam](https://gitee.com/w2016561536/android_virtual_cam)）
- 提供 HOOK 思路：https://github.com/wangwei1237/CameraHook
- H264 硬解码：https://github.com/zhantong/Android-VideoToImages
- JPEG 转 YUV：https://blog.csdn.net/jacke121/article/details/73888732
