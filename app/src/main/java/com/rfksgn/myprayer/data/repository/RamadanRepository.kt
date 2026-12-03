package com.rfksgn.myprayer.data.repository

import com.rfksgn.myprayer.core.database.RamadanDao
import com.rfksgn.myprayer.core.database.toDomain
import com.rfksgn.myprayer.core.database.toEntity
import com.rfksgn.myprayer.domain.model.RamadanDayLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** DIP: Abstraction over daily Ramadan worship logs so ViewModel never touches Room DAO directly. */
interface RamadanLogStore {
    fun getLogsForYearFlow(hijriYear: Int): Flow<Map<Int, RamadanDayLog>>
    suspend fun updateDayLog(hijriYear: Int, ramadanDay: Int, transform: (RamadanDayLog) -> RamadanDayLog)
}

class RamadanRepository(
    private val dao: RamadanDao
) : RamadanLogStore {

    override fun getLogsForYearFlow(hijriYear: Int): Flow<Map<Int, RamadanDayLog>> =
        dao.getLogsForYearFlow(hijriYear).map { entities ->
            entities.associate { it.ramadanDay to it.toDomain() }
        }

    override suspend fun updateDayLog(
        hijriYear: Int,
        ramadanDay: Int,
        transform: (RamadanDayLog) -> RamadanDayLog
    ) {
        val targetDay = ramadanDay.coerceIn(1, 30)
        val current = dao.getLog(hijriYear, targetDay)?.toDomain()
            ?: RamadanDayLog(hijriYear = hijriYear, ramadanDay = targetDay)
        dao.upsertLog(transform(current).toEntity())
    }
}
