package com.genouka.rarebox.api

/**
 * RareBox 对外 API 的公共契约：版本、结果码、能力名与手表宿主的权限名。
 *
 * AIDL 事务码由 [IRareboxApi] 等接口定义；这里只放两侧都要共享的常量。
 * 手机宿主不使用自定义权限，只信任同 UID 调用，[permissionFor] 仅对
 * 手表宿主有意义。
 */
object RareboxApiContract {
    /** 当前 AIDL 接口版本；新增方法时递增。 */
    const val API_VERSION = 1

    /** [IRareboxCallback.onResult] 的结果码。 */
    const val RESULT_OK = 0
    const val RESULT_PERMISSION_DENIED = 1
    const val RESULT_NEED_PRIVILEGE = 2
    const val RESULT_INVALID_ARGUMENT = 3
    const val RESULT_INSTALL_FAILED = 4
    const val RESULT_SHELL_FAILED = 5
    const val RESULT_TIMEOUT = 6

    const val CAPABILITY_INSTALL = "install"
    const val CAPABILITY_SHELL = "shell"

    /** 手表宿主声明的自定义危险权限。 */
    const val PERMISSION_INSTALL = "com.yuanwow.adb.permission.INSTALL_APPS"
    const val PERMISSION_SHELL = "com.yuanwow.adb.permission.RUN_SHELL"

    fun permissionFor(capability: String): String? = when (capability) {
        CAPABILITY_INSTALL -> PERMISSION_INSTALL
        CAPABILITY_SHELL -> PERMISSION_SHELL
        else -> null
    }
}

/**
 * 已发布的 RareBox 宿主。客户端按顺序尝试绑定，组件名必须与宿主清单一致。
 */
object RareboxHosts {
    const val MOBILE_PACKAGE = "com.genouka.rarebox.mobile"
    const val MOBILE_ACTION = "com.genouka.rarebox.mobile.action.API"
    const val MOBILE_SERVICE = "com.genouka.rarebox.mobile.service.RareboxApiService"

    const val WATCH_PACKAGE = "com.yuanwow.adb"
    const val WATCH_ACTION = "com.yuanwow.adb.action.API"
    const val WATCH_SERVICE = "com.yuanwow.adb.service.RareboxApiService"

    data class Host(
        val packageName: String,
        val action: String,
        val serviceClass: String,
    )

    val MOBILE = Host(MOBILE_PACKAGE, MOBILE_ACTION, MOBILE_SERVICE)
    val WATCH = Host(WATCH_PACKAGE, WATCH_ACTION, WATCH_SERVICE)

    val ALL: List<Host> = listOf(MOBILE, WATCH)
}
