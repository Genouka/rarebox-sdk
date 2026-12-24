package com.genouka.rarebox.plugin.api

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginMatcherTest {
    private fun manifest(vararg handles: PluginHandle) = PluginManifest(
        id = "test.plugin",
        name = "Test",
        entry = "test.Entry",
        handles = handles.toList(),
    )

    @Test
    fun exactExtensionWinsOverWildcardMime() {
        val m = manifest(
            PluginHandle(mime = "image/*", ext = listOf("png")),
            PluginHandle(mime = "application/pdf", ext = listOf("pdf")),
        )
        assertEquals(1, PluginMatcher.rank(m, "photo.png", "image/png"))
        assertEquals(0, PluginMatcher.rank(m, "doc.pdf", "application/pdf"))
    }

    @Test
    fun wildcardMimeMatchesWhenExtensionMissing() {
        val m = manifest(PluginHandle(mime = "text/*"))
        assertTrue(PluginMatcher.matches(m, "README", "text/plain"))
        assertFalse(PluginMatcher.matches(m, "archive.bin", "application/octet-stream"))
    }

    @Test
    fun manifestJsonRoundTrip() {
        val original = PluginManifest(
            id = "com.genouka.rarebox.plugin.reader",
            name = "Reader",
            versionCode = 3,
            versionName = "1.0.2",
            entry = "com.genouka.rarebox.plugin.reader.ReaderActivity",
            capabilities = listOf(PluginCapability.VIEW),
            handles = listOf(PluginHandle(mime = "text/*", ext = listOf("txt", "md"))),
        )
        val text = PluginJson.encode(original)
        assertEquals(original, PluginJson.parse(text))
    }
}

class PluginApiV2Test {
    @Test
    fun v1ManifestGetsEmptyV2Collections() {
        val v1 = """{"id":"old.reader","name":"Old","entry":"old.Entry","handles":[]}"""
        val parsed = PluginJson.parse(v1)!!
        assertTrue(parsed.permissions.isEmpty())
        assertTrue(parsed.tools.isEmpty())
        assertTrue(parsed.targets.isEmpty())
    }

    @Test
    fun v2ManifestRoundTripsToolsPermissionsAndTargets() {
        val original = PluginManifest(
            id = "com.genouka.rarebox.plugin.sys",
            name = "Sys",
            entry = "com.genouka.rarebox.plugin.sys.Main",
            permissions = listOf(PluginPermission.FILES),
            tools = listOf(
                PluginTool(
                    id = "dpi",
                    title = "改 DPI",
                    entry = "com.genouka.rarebox.plugin.sys.DpiTool",
                    permissions = listOf(PluginPermission.SHELL, PluginPermission.SETTINGS),
                )
            ),
            targets = listOf(PluginTarget.ADB, PluginTarget.HDC),
        )
        val parsed = PluginJson.parse(PluginJson.encode(original))!!
        assertEquals(original, parsed)
        assertEquals(
            setOf(PluginPermission.FILES, PluginPermission.SHELL, PluginPermission.SETTINGS),
            PluginValidator.permissions(parsed),
        )
    }

    @Test
    fun unknownPermissionAndTargetAreReportedNotFatal() {
        val parsed = PluginJson.parse(
            """{"id":"p","name":"P","entry":"e","permissions":["root"],"targets":["toaster"]}"""
        )!!
        assertEquals(listOf("root"), PluginValidator.unknownPermissions(parsed))
        assertEquals(listOf("toaster"), PluginValidator.unknownTargets(parsed))
    }
}

class PluginContractTest {
    private val manifest = PluginManifest(
        id = "com.genouka.rarebox.plugin.future",
        name = "Future",
        entry = "future.Entry",
    )

    @Test
    fun rejectsPluginRequiringNewerHost() {
        assertThrows(IllegalArgumentException::class.java) {
            PluginContract.requireCompatibleHost(
                manifest.copy(minHostVersionCode = PluginContract.HOST_API_VERSION + 1)
            )
        }
    }

    @Test
    fun acceptsPluginMatchingCurrentHost() {
        val compatible = manifest.copy(minHostVersionCode = PluginContract.HOST_API_VERSION)
        assertEquals(compatible, PluginContract.requireCompatibleHost(compatible))
    }

    @Test
    fun readsManifestFromApkAssets() {
        val apk = File.createTempFile("rarebox-plugin-", ".apk")
        try {
            ZipOutputStream(apk.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("assets/${PluginContract.MANIFEST_ASSET}"))
                zip.write(PluginJson.encode(manifest).toByteArray())
                zip.closeEntry()
            }
            assertEquals(manifest, PluginJson.readFromApk(apk))
        } finally {
            apk.delete()
        }
    }
}
