package `in`.satishyadav.iscanner.data.local.converter

import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.FilterMode
import org.junit.Assert.assertEquals
import org.junit.Test

class IScannerTypeConvertersTest {

    private val converters = IScannerTypeConverters()

    @Test
    fun `roundtrips all CaptureMode and FilterMode enum values`() {
        CaptureMode.entries.forEach { mode ->
            val raw = converters.fromCaptureMode(mode)
            assertEquals(mode, converters.toCaptureMode(raw))
        }
        FilterMode.entries.forEach { mode ->
            val raw = converters.fromFilterMode(mode)
            assertEquals(mode, converters.toFilterMode(raw))
        }
    }

    @Test
    fun `falls back safely on unknown database strings`() {
        assertEquals(CaptureMode.SINGLE, converters.toCaptureMode("UNKNOWN"))
        assertEquals(FilterMode.ORIGINAL, converters.toFilterMode("UNKNOWN"))
    }
}
