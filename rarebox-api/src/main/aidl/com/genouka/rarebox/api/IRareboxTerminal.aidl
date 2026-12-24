package com.genouka.rarebox.api;

import com.genouka.rarebox.api.IRareboxCallback;

/**
 * 终端会话：串行执行命令，并记住当前工作目录。
 *
 * 每次 [exec] 都在一个新的 shell 进程中运行（受限于 Shizuku / Dhizuku / 本机 ADB
 * 的进程模型），因此环境变量与 `cd` 的进程内状态不会自动保留；本接口会为你
 * 记住并注入工作目录，需要持久环境变量时请在命令前自行 `export`。
 */
interface IRareboxTerminal {
    /** 异步串行执行；结果按提交顺序回调。timeoutMs<=0 时使用默认 60 秒。 */
    void exec(String command, int timeoutMs, IRareboxCallback callback);

    /** 校验并切换工作目录；目录不存在或不可访问时返回 false。 */
    boolean setWorkingDirectory(String path);

    String getWorkingDirectory();

    /** 终止会话；之后调用 [exec] 返回错误。 */
    void close();

    boolean isClosed();
}
