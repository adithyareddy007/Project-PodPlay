package com.podplay.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.*;
import java.util.List;

@Database(entities = HistoryDatabase.RecentTrack.class, version = 1, exportSchema = false)
public abstract class HistoryDatabase extends RoomDatabase {
    @Entity
    public static class RecentTrack {
        @PrimaryKey @NonNull public String trackId = "";
        @NonNull public String title = "";
        @NonNull public String artist = "";
        @NonNull public String album = "";
        public String artUrl;
        public long durationMs;
        public long lastPlayedAt;
        public long playCount;
    }

    @Dao
    public interface History {
        @Query("SELECT * FROM RecentTrack ORDER BY lastPlayedAt DESC")
        List<RecentTrack> recent();

        @Query("SELECT playCount FROM RecentTrack WHERE trackId = :id")
        long count(String id);

        @Upsert void save(RecentTrack row);

        @Query("DELETE FROM RecentTrack WHERE trackId NOT IN (SELECT trackId FROM RecentTrack ORDER BY lastPlayedAt DESC LIMIT 100)")
        void trim();

        @Transaction
        default void record(RecentTrack row) {
            row.playCount = count(row.trackId) + 1;
            save(row);
            trim();
        }
    }

    public abstract History history();
}
