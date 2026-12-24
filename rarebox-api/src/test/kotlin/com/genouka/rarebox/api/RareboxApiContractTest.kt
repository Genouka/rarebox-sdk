package com.genouka.rarebox.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RareboxApiContractTest {

    @Test
    fun resultCodesAndCapabilitiesStayStable() {
        assertEquals(1, RareboxApiContract.API_VERSION)
        assertEquals(0, RareboxApiContract.RESULT_OK)
        assertEquals(1, RareboxApiContract.RESULT_PERMISSION_DENIED)
        assertEquals(2, RareboxApiContract.RESULT_NEED_PRIVILEGE)
        assertEquals(3, RareboxApiContract.RESULT_INVALID_ARGUMENT)
        assertEquals(4, RareboxApiContract.RESULT_INSTALL_FAILED)
        assertEquals(5, RareboxApiContract.RESULT_SHELL_FAILED)
        assertEquals(6, RareboxApiContract.RESULT_TIMEOUT)
        assertEquals("install", RareboxApiContract.CAPABILITY_INSTALL)
        assertEquals("shell", RareboxApiContract.CAPABILITY_SHELL)
    }

    @Test
    fun permissionForMapsKnownCapabilitiesOnly() {
        assertEquals(
            "com.yuanwow.adb.permission.INSTALL_APPS",
            RareboxApiContract.permissionFor(RareboxApiContract.CAPABILITY_INSTALL),
        )
        assertEquals(
            "com.yuanwow.adb.permission.RUN_SHELL",
            RareboxApiContract.permissionFor(RareboxApiContract.CAPABILITY_SHELL),
        )
        assertNull(RareboxApiContract.permissionFor("unknown"))
    }

    @Test
    fun hostsExposeMobileAndWatchInBindOrder() {
        val mobile = RareboxHosts.Host(
            packageName = "com.genouka.rarebox.mobile",
            action = "com.genouka.rarebox.mobile.action.API",
            serviceClass = "com.genouka.rarebox.mobile.service.RareboxApiService",
        )
        val watch = RareboxHosts.Host(
            packageName = "com.yuanwow.adb",
            action = "com.yuanwow.adb.action.API",
            serviceClass = "com.yuanwow.adb.service.RareboxApiService",
        )
        assertEquals(mobile, RareboxHosts.MOBILE)
        assertEquals(watch, RareboxHosts.WATCH)
        assertEquals(listOf(mobile, watch), RareboxHosts.ALL)
    }
}
