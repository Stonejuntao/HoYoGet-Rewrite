package com.stonejuntao.hoyoget.adb;

/** 运行在 Shizuku / Stellar 特权进程里的命令执行服务（对照原版 ShizukuAdbService）。 */
interface IShellService {
    /** 执行一条 shell 命令并返回合并输出。 */
    String exec(String command);
    /** 退出特权进程。 */
    void destroy();
}
