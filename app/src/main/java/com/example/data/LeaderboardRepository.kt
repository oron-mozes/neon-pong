package com.example.data

import kotlinx.coroutines.flow.Flow

class LeaderboardRepository(private val leaderboardDao: LeaderboardDao) {
    val topScores: Flow<List<LeaderboardEntry>> = leaderboardDao.getTopScores()

    suspend fun addEntry(entry: LeaderboardEntry) {
        leaderboardDao.insertEntry(entry)
    }

    suspend fun removeEntry(id: Int) {
        leaderboardDao.deleteEntryById(id)
    }

    suspend fun clearLeaderboard() {
        leaderboardDao.clearAll()
    }
}
