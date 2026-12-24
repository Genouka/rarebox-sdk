package com.genouka.rarebox.plugin.api

import java.io.File
import java.util.zip.ZipFile
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 插件清单：随 APK 放在 `assets/rarebox-plugin.json`。
 *
 * 宿主只信任与自身签名的插件 APK；清单用于在安装前/安装后描述能力，不参与信任判断。
 */
@Serializable
data class PluginManifest(
    val id: String,
    val name: String,
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    val minHostVersionCode: Int = 1,
    /** 插件入口 Activity 的完整类名，例如 `com.genouka.rarebox.plugin.reader.ReaderActivity`。 */
    val entry: String,
    val capabilities: List<String> = listOf(PluginCapability.VIEW),
    val handles: List<PluginHandle> = emptyList(),
    val description: String = "",
    /** 插件申请的能力；宿主展示给用户，未知值忽略以保持向后兼容。 */
    val permissions: List<String> = emptyList(),
    /** 插件提供给宿主工作台的独立工具；v1 清单没有该字段。 */
    val tools: List<PluginTool> = emptyList(),
    /** 插件可操作的目标设备类型，例如 `local` / `adb` / `hdc` / `rarebox`。 */
    val targets: List<String> = emptyList(),
)

/** 插件向宿主工作台暴露的一个工具入口。 */
@Serializable
data class PluginTool(
    val id: String,
    val title: String,
    val description: String = "",
    /** 入口 Activity 的完整类名；缺省使用清单的 [PluginManifest.entry]。 */
    val entry: String? = null,
    /** 工具额外申请的权限，与清单 [PluginManifest.permissions] 取并集。 */
    val permissions: List<String> = emptyList(),
)

/** 插件能处理的文件类型；`mime` 支持精确类型、`image/*` 和 `*/*`。 */
@Serializable
data class PluginHandle(
    val mime: String = "*/*",
    val ext: List<String> = emptyList(),
)

object PluginCapability {
    /** 打开文件并展示（阅读器、图库等）。 */
    const val VIEW = "view"

    /** 独立工具入口，不依赖文件。 */
    const val TOOL = "tool"

    /** 可编辑文本并回写。 */
    const val EDIT = "edit"
}

object PluginPermission {
    /** 执行 shell / 命令通道。 */
    const val SHELL = "shell"
    /** 读写设备文件。 */
    const val FILES = "files"
    /** 查询、安装、卸载应用。 */
    const val APPS = "apps"
    /** 修改系统设置（DPI、屏幕等）。 */
    const val SETTINGS = "settings"
    /** 访问局域网 / 互联网。 */
    const val NETWORK = "network"
}

object PluginTarget {
    const val LOCAL = "local"
    const val ADB = "adb"
    const val HDC = "hdc"
    const val RAREBOX = "rarebox"
}

object PluginContract {
    const val MANIFEST_ASSET = "rarebox-plugin.json"

    const val ACTION_OPEN = "com.genouka.rarebox.plugin.action.OPEN"
    const val ACTION_MAIN = "com.genouka.rarebox.plugin.action.MAIN"

    const val EXTRA_FILE_URI = "com.genouka.rarebox.plugin.extra.FILE_URI"
    const val EXTRA_FILE_NAME = "com.genouka.rarebox.plugin.extra.FILE_NAME"
    const val EXTRA_FILE_MIME = "com.genouka.rarebox.plugin.extra.FILE_MIME"
    /** 宿主通过 Intent 打开插件内指定功能：目标应用包名 / 展示名称。 */
    const val EXTRA_STORE_PACKAGE = "com.genouka.rarebox.plugin.extra.STORE_PACKAGE"
    const val EXTRA_STORE_LABEL = "com.genouka.rarebox.plugin.extra.STORE_LABEL"

    /** 宿主插件 API 版本；插件清单的 minHostVersionCode 不得高于它。 */
    const val HOST_API_VERSION = 2

    /**
     * 校验插件要求的最低宿主版本；不兼容时抛出 [IllegalArgumentException]。
     * 返回原清单，便于在安装链路里链式调用。
     */
    fun requireCompatibleHost(manifest: PluginManifest): PluginManifest {
        require(manifest.minHostVersionCode <= HOST_API_VERSION) {
            "插件需要宿主 API ${manifest.minHostVersionCode}，当前为 $HOST_API_VERSION"
        }
        return manifest
    }
}

object PluginValidator {
    private val knownPermissions = setOf(
        PluginPermission.SHELL,
        PluginPermission.FILES,
        PluginPermission.APPS,
        PluginPermission.SETTINGS,
        PluginPermission.NETWORK,
    )
    private val knownTargets = setOf(
        PluginTarget.LOCAL,
        PluginTarget.ADB,
        PluginTarget.HDC,
        PluginTarget.RAREBOX,
    )

    /** 清单声明的全部权限：清单级 + 每个工具级。 */
    fun permissions(manifest: PluginManifest): Set<String> =
        (manifest.permissions + manifest.tools.flatMap { it.permissions }).toSet()

    /** 未知权限/目标不拒绝插件，只返回给宿主展示与日志。 */
    fun unknownPermissions(manifest: PluginManifest): List<String> =
        permissions(manifest).filterNot { it in knownPermissions }

    fun unknownTargets(manifest: PluginManifest): List<String> =
        manifest.targets.filterNot { it in knownTargets }
}

object PluginJson {
    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    fun parse(text: String): PluginManifest? =
        runCatching { json.decodeFromString(PluginManifest.serializer(), text) }.getOrNull()

    fun encode(manifest: PluginManifest): String =
        json.encodeToString(PluginManifest.serializer(), manifest)

    /**
     * 从 APK 的 `assets/rarebox-plugin.json` 读取清单；文件缺失或解析失败返回 null。
     * 只读取清单，不加载任何插件代码。
     */
    fun readFromApk(apk: File): PluginManifest? = runCatching {
        ZipFile(apk).use { zip ->
            val entry = zip.getEntry("assets/${PluginContract.MANIFEST_ASSET}") ?: return@use null
            zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { reader ->
                parse(reader.readText())
            }
        }
    }.getOrNull()
}

object PluginMatcher {
    fun extensionOf(name: String): String =
        name.substringAfterLast('.', "").lowercase()

    /**
     * 插件是否声明处理该文件。
     * `mime` 缺省时只按扩展名匹配；扩展名列表为空表示该条目的类型不限制。
     */
    fun matches(manifest: PluginManifest, name: String, mime: String?): Boolean {
        if (manifest.handles.isEmpty()) return false
        val ext = extensionOf(name)
        return manifest.handles.any { handle ->
            val mimeOk = when {
                handle.mime == "*/*" -> true
                handle.mime.endsWith("/*") -> mime?.startsWith(handle.mime.removeSuffix("*")) == true
                else -> mime?.equals(handle.mime, ignoreCase = true) == true
            }
            val extOk = handle.ext.isEmpty() || handle.ext.any { it.equals(ext, ignoreCase = true) }
            mimeOk && extOk
        }
    }

    /** 越小越具体：精确 MIME 0，扩展名 1，通配 2。 */
    fun rank(manifest: PluginManifest, name: String, mime: String?): Int {
        if (!matches(manifest, name, mime)) return Int.MAX_VALUE
        val ext = extensionOf(name)
        var best = 3
        for (handle in manifest.handles) {
            val exactMime = handle.mime != "*/*" && !handle.mime.endsWith("/*") &&
                mime?.equals(handle.mime, ignoreCase = true) == true
            val wildcardMime = handle.mime == "*/*" ||
                (handle.mime.endsWith("/*") && mime?.startsWith(handle.mime.removeSuffix("*")) == true)
            val extSpecific = handle.ext.isNotEmpty()
            val extHit = handle.ext.any { it.equals(ext, ignoreCase = true) }
            if ((!exactMime && !wildcardMime) || (extSpecific && !extHit)) continue
            best = minOf(best, if (exactMime && extSpecific) 0 else if (extSpecific) 1 else 2)
        }
        return best
    }
}
