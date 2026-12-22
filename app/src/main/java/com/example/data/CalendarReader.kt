package com.example.data

import android.content.Context
import android.provider.CalendarContract
import android.util.Log
import com.example.model.CalendarEventHint
import com.example.model.DayKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object CalendarReader {

    /**
     * Reads upcoming events for the next 7 days once READ_CALENDAR runtime permission is granted.
     * Highlights evening events or busy Tuesday shopping days so the user can adjust servings.
     */
    fun readUpcomingWeekEvents(context: Context): List<CalendarEventHint> {
        val results = mutableListOf<CalendarEventHint>()
        return try {
            val now = Calendar.getInstance()
            val end = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 7) }
            val timeFmt = SimpleDateFormat("h:mm a", Locale.US)

            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY
            )
            val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            android.content.ContentUris.appendId(uriBuilder, now.timeInMillis)
            android.content.ContentUris.appendId(uriBuilder, end.timeInMillis)

            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)

                while (cursor.moveToNext() && results.size < 20) {
                    val title = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty() else ""
                    val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else continue
                    val allDay = if (allDayIdx >= 0) cursor.getInt(allDayIdx) == 1 else false
                    if (title.isBlank()) continue

                    val cal = Calendar.getInstance().apply { timeInMillis = begin }
                    val dayKey = when (cal.get(Calendar.DAY_OF_WEEK)) {
                        Calendar.MONDAY -> DayKey.MON
                        Calendar.TUESDAY -> DayKey.TUE
                        Calendar.WEDNESDAY -> DayKey.WED
                        Calendar.THURSDAY -> DayKey.THU
                        Calendar.FRIDAY -> DayKey.FRI
                        Calendar.SATURDAY -> DayKey.SAT
                        else -> DayKey.SUN
                    }
                    results.add(
                        CalendarEventHint(
                            day = dayKey,
                            title = title.take(48),
                            startTimeText = if (allDay) "All day" else timeFmt.format(Date(begin)),
                            isAllDay = allDay
                        )
                    )
                }
            }
            results
        } catch (e: SecurityException) {
            Log.w("CalendarReader", "READ_CALENDAR permission missing", e)
            emptyList()
        } catch (e: Exception) {
            Log.w("CalendarReader", "Failed to read calendar events", e)
            emptyList()
        }
    }
}
