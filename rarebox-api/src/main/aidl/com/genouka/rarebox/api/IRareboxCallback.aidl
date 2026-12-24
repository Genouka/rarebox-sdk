package com.genouka.rarebox.api;

/**
 * 异步结果回调。所有方法都是 oneway：服务端不会等待客户端处理完才继续。
 * 一次操作至少会收到一次 [onResult]；[onProgress] 可能收到 0..N 次。
 */
oneway interface IRareboxCallback {
    void onProgress(String stage, int percent);

    /**
     * @param code    0=成功；非 0 见 docs/RareBoxExternalApi.md 的错误码表
     * @param stdout  标准输出（exec 成功时）
     * @param stderr  标准错误（有则返回）
     * @param message 人类可读的结果 / 错误说明
     */
    void onResult(int code, String stdout, String stderr, String message);
}
