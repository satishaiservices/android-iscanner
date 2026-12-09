package `in`.satishyadav.iscanner.data.local.converter

import androidx.room.TypeConverter
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.FilterMode

class IScannerTypeConverters {

    @TypeConverter
    fun fromCaptureMode(mode: CaptureMode): String = mode.name

    @TypeConverter
    fun toCaptureMode(raw: String): CaptureMode =
        CaptureMode.entries.firstOrNull { it.name == raw } ?: CaptureMode.SINGLE

    @TypeConverter
    fun fromFilterMode(mode: FilterMode): String = mode.name

    @TypeConverter
    fun toFilterMode(raw: String): FilterMode =
        FilterMode.entries.firstOrNull { it.name == raw } ?: FilterMode.ORIGINAL
}
