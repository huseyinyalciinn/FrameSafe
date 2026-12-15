package com.huseyindev.framesafe.data.hardware

import org.junit.Assert.assertEquals
import org.junit.Test

class CpuInfoParserTest {

    @Test
    fun `parses Qualcomm proc cpuinfo with core count and Hardware line`() {
        val sample = """
            Processor	: AArch64 Processor rev 1 (aarch64)
            processor	: 0
            BogoMIPS	: 38.40
            Features	: fp asimd evtstrm aes pmull sha1 sha2 crc32
            CPU implementer	: 0x41

            processor	: 1
            BogoMIPS	: 38.40

            processor	: 2
            BogoMIPS	: 38.40

            Hardware	: Qualcomm Technologies, Inc SM8550
        """.trimIndent()

        val parsed = CpuInfoParser.parse(sample)

        assertEquals("Qualcomm Technologies, Inc SM8550", parsed.hardware)
        assertEquals("AArch64 Processor rev 1 (aarch64)", parsed.processorName)
        assertEquals(3, parsed.coreCount)
    }

    @Test
    fun `parses MediaTek proc cpuinfo format`() {
        val sample = """
            processor	: 0
            model name	: ARMv8 Processor rev 0 (v8l)
            processor	: 1
            model name	: ARMv8 Processor rev 0 (v8l)
            Hardware	: MT6897
        """.trimIndent()

        val parsed = CpuInfoParser.parse(sample)

        assertEquals("MT6897", parsed.hardware)
        assertEquals("ARMv8 Processor rev 0 (v8l)", parsed.processorName)
        assertEquals(2, parsed.coreCount)
    }

    @Test
    fun `returns empty defaults on blank or malformed input`() {
        val parsed = CpuInfoParser.parse("   \n malformed-line-without-colon \n ")
        assertEquals(CpuInfoData(), parsed)
    }
}
