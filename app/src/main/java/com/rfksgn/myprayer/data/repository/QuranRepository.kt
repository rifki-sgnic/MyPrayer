package com.rfksgn.myprayer.data.repository

import com.rfksgn.myprayer.core.database.AyahEntity
import com.rfksgn.myprayer.core.database.QuranDao
import com.rfksgn.myprayer.core.database.SurahEntity
import com.rfksgn.myprayer.data.mapper.toEntity
import com.rfksgn.myprayer.data.mapper.toSurahEntity
import com.rfksgn.myprayer.data.remote.api.QuranApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/** DIP: Contract for Quran offline & remote synchronization. */
interface QuranDataSource {
    val allSurahsFlow: Flow<List<SurahEntity>>
    val bookmarkedAyahsFlow: Flow<List<AyahEntity>>
    fun getAyahsFlow(surahNumber: Int): Flow<List<AyahEntity>>
    fun getAyahFlow(surahNumber: Int, ayahNumber: Int): Flow<AyahEntity?>
    suspend fun getSurahByNumber(surahNumber: Int): SurahEntity?
    suspend fun toggleBookmark(ayah: AyahEntity)
    suspend fun ensureInitialized()
    suspend fun ensureSurahAyahsLoaded(surahNumber: Int): Boolean
    suspend fun downloadFullQuranOffline(onProgress: (Int, Int) -> Unit): Boolean
}

class QuranRepository(
    private val dao: QuranDao,
    private val apiService: QuranApiService
) : QuranDataSource {

    override val allSurahsFlow: Flow<List<SurahEntity>> = dao.getAllSurahsFlow()
    override val bookmarkedAyahsFlow: Flow<List<AyahEntity>> = dao.getBookmarkedAyahsFlow()

    override fun getAyahsFlow(surahNumber: Int): Flow<List<AyahEntity>> =
        dao.getAyahsBySurahFlow(surahNumber)

    /** Null until that surah's ayahs are cached. */
    override fun getAyahFlow(surahNumber: Int, ayahNumber: Int): Flow<AyahEntity?> =
        dao.getAyahFlow(surahNumber, ayahNumber)

    override suspend fun getSurahByNumber(surahNumber: Int): SurahEntity? =
        dao.getSurahByNumber(surahNumber)

    override suspend fun toggleBookmark(ayah: AyahEntity) {
        dao.setBookmark(ayah.id, !ayah.isBookmarked)
    }

    override suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
        if (dao.getSurahCount() == 0) {
            dao.insertSurahs(QuranSeedData.initialSurahs)
            dao.insertAyahs(QuranSeedData.initialAyahs)
        }
        if (dao.getSurahCount() < 114) {
            fetchAllSurahMetadataFromKemenagApi()
        }
    }

    override suspend fun ensureSurahAyahsLoaded(surahNumber: Int): Boolean = withContext(Dispatchers.IO) {
        val surah = dao.getSurahByNumber(surahNumber)
        val currentCount = dao.getAyahCountForSurah(surahNumber)
        if (surah != null && currentCount >= surah.versesCount) {
            return@withContext true
        }
        fetchAndCacheSingleSurah(surahNumber)
    }

    override suspend fun downloadFullQuranOffline(onProgress: (Int, Int) -> Unit): Boolean =
        withContext(Dispatchers.IO) {
            try {
                fetchAllSurahMetadataFromKemenagApi()
                for (surahNum in 1..114) {
                    coroutineContext.ensureActive()
                    onProgress(surahNum, 114)
                    val surah = dao.getSurahByNumber(surahNum)
                    val localAyahCount = dao.getAyahCountForSurah(surahNum)
                    if (surah == null || localAyahCount < surah.versesCount) {
                        val success = fetchAndCacheSingleSurah(surahNum)
                        if (!success) {
                            return@withContext false
                        }
                    }
                }
                true
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                false
            }
        }

    private suspend fun fetchAllSurahMetadataFromKemenagApi() {
        try {
            val response = apiService.getAllSurahs()
            if (response.code == 200) {
                val list = response.data.map { it.toEntity() }
                dao.insertSurahs(list)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            e.printStackTrace()
        }
    }

    private suspend fun fetchAndCacheSingleSurah(surahNumber: Int): Boolean {
        return try {
            val response = apiService.getSurahDetail(surahNumber)
            if (response.code != 200) return false

            val detail = response.data
            val existingBookmarks = dao.getBookmarkedIdsForSurah(surahNumber).toSet()
            val ayahs = detail.ayahs.map { aDto ->
                aDto.toEntity(
                    surahNumber = surahNumber,
                    isBookmarked = existingBookmarks.contains(surahNumber * 1000 + aDto.ayahNumber)
                )
            }
            dao.insertSurahWithAyahs(detail.toSurahEntity(), ayahs)
            true
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            e.printStackTrace()
            false
        }
    }
}
