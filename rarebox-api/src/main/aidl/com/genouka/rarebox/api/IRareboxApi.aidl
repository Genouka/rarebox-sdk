package com.genouka.rarebox.api;

import android.os.ParcelFileDescriptor;
import com.genouka.rarebox.api.IRareboxCallback;
import com.genouka.rarebox.api.IRareboxTerminal;

/**
 * RareBox 对外能力接口（API v1）。
 *
 * 两个宿主共用同一套接口与 Binder 事务码，绑定地址见 RareboxHosts：
 * - 手机宿主 com.genouka.rarebox.mobile：仅接受同 UID 调用（Fairy 加载的插件）；
 * - 手表宿主 com.yuanwow.adb：调用方需持有对应自定义危险权限，
 *   且未被「设置 → 外部应用授权」撤销。
 *
 * 权限常量与结果码见 RareboxApiContract。
 */
interface IRareboxApi {
    /** 接口版本，当前为 1。 */
    int getApiVersion();

    /** capability = "install" | "shell"；是否可用由各宿主的信任模型决定。 */
    boolean hasCapability(String capability);

    /** 本机是否已有可用的 shell 提权（本机 ADB / Shizuku / Dhizuku）。 */
    boolean isShellReady();

    /**
     * 安装 APK / .apks / .xapk / .apkm。安装包由调用方通过文件描述符传入，
     * 服务端复制到自己的缓存后在后台安装，结果通过 callback 返回。
     *
     * @param userId -1 表示当前用户，其余值传给 `pm --user`
     */
    void installApk(
        in ParcelFileDescriptor apk,
        String displayName,
        boolean allowTestPackages,
        boolean allowDowngrade,
        int userId,
        IRareboxCallback callback
    );

    /** 用 RareBox 的提权 shell 执行一条命令；结果通过 callback 返回。 */
    void exec(String command, int timeoutMs, IRareboxCallback callback);

    /** 打开一个串行终端会话；需要 shell 能力。 */
    IRareboxTerminal openTerminal();
}
