package com.mountaya.elements

import com.mountaya.client.InternalMountayaApi
import com.mountaya.geo.localeMomentText
import java.util.TimeZone
import kotlin.time.Instant

/**
 * momentText writes [instant] as a time slider's thumb reads it (`geo.layers.time-readout`): the weekday, the day, the
 * month, the hour and the minute, in the fields, the order, the words and the digits the platform's locale services
 * choose for [languageTag], the hour in the locale's own cycle, in [timeZone], the device's in a panel
 * (`deviceTimeZone`). It is written through Geo's one date home, `localeMomentText`, so a French moment is set in
 * French typography as every date is: its first of a month `1er`, and every space inside it a no-break space.
 *
 * A zone the platform knows no data for writes the instant as the machine reads it, which no device zone is.
 */
@OptIn(InternalMountayaApi::class)
internal fun momentText(
    instant: Instant,
    languageTag: String,
    timeZone: TimeZone,
): String = localeMomentText(instant.toEpochMilliseconds(), languageTag, timeZone.id) ?: instant.toString()
