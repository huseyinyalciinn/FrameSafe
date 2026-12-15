package com.huseyindev.framesafe.data.hardware

import org.junit.Assert.assertEquals
import org.junit.Test

class SocNormalizerTest {

    @Test
    fun `prefers Build SOC_MODEL when available on Android 12+`() {
        val result = SocNormalizer.resolve(
            buildSocModel = "SM8650",
            buildSocManufacturer = "Qualcomm",
            buildHardware = "qcom",
            buildBoard = "kalama",
            cpuInfoHardware = "Qualcomm Technologies, Inc SM8650",
            gpuRenderer = "Adreno (TM) 750"
        )

        assertEquals("SM8650", result.primaryCode)
        assertEquals("Qualcomm", result.manufacturer)
        assertEquals(SocDetectionSource.BUILD_SOC_MODEL, result.source)
    }

    @Test
    fun `falls back to cpuinfo Hardware and infers MediaTek on older Android`() {
        val result = SocNormalizer.resolve(
            buildSocModel = null,
            buildSocManufacturer = null,
            buildHardware = "mt6897",
            buildBoard = "duchamp",
            cpuInfoHardware = "MT6897",
            gpuRenderer = "Mali-G615 MC6"
        )

        assertEquals("MT6897", result.primaryCode)
        assertEquals("MediaTek", result.manufacturer)
        assertEquals(SocDetectionSource.PROC_CPUINFO, result.source)
    }

    @Test
    fun `falls back to GPU renderer when SOC_MODEL and cpuinfo are missing or unknown`() {
        val result = SocNormalizer.resolve(
            buildSocModel = "unknown",
            buildSocManufacturer = "",
            buildHardware = "qcom",
            buildBoard = "taro",
            cpuInfoHardware = "",
            gpuRenderer = "Adreno (TM) 730"
        )

        assertEquals("Adreno (TM) 730", result.primaryCode)
        assertEquals("Qualcomm", result.manufacturer)
        assertEquals(SocDetectionSource.GPU_RENDERER, result.source)
    }

    @Test
    fun `returns UNKNOWN when all hardware identifiers are empty or invalid`() {
        val result = SocNormalizer.resolve(
            buildSocModel = "unknown",
            buildSocManufacturer = null,
            buildHardware = "generic",
            buildBoard = "default",
            cpuInfoHardware = "",
            gpuRenderer = ""
        )

        assertEquals("", result.primaryCode)
        assertEquals(SocDetectionSource.UNKNOWN, result.source)
    }
}
