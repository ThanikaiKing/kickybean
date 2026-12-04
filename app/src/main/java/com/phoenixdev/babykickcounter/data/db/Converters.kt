package com.phoenixdev.babykickcounter.data.db

import androidx.room.TypeConverter
import com.phoenixdev.babykickcounter.domain.Feel
import com.phoenixdev.babykickcounter.domain.Outcome
import java.time.Instant

class Converters {
    @TypeConverter fun instantToMillis(value: Instant?): Long? = value?.toEpochMilli()
    @TypeConverter fun millisToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter fun outcomeToString(value: Outcome): String = value.name
    @TypeConverter fun stringToOutcome(value: String): Outcome = Outcome.valueOf(value)

    @TypeConverter fun feelToString(value: Feel?): String? = value?.name
    @TypeConverter fun stringToFeel(value: String?): Feel? = value?.let(Feel::valueOf)
}
