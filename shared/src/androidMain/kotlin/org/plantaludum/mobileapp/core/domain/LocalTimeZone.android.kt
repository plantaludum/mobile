package org.plantaludum.mobileapp.core.domain

import java.util.TimeZone

actual object DeviceTimeZone : LocalTimeZone {
    actual override fun offsetMillisAt(epochMillis: Long): Long = TimeZone.getDefault().getOffset(epochMillis).toLong()
}
