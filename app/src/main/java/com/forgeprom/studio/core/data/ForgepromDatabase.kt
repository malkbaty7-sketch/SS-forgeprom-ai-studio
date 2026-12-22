package com.forgeprom.studio.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * قاعدة البيانات المحلية — Room، الإصدار 7.
 * v2 أضاف سجل الإصدارات؛ v3 أضاف محادثات المشروع؛ v4 يضيف الكتب وأجزاءها؛
 * v5 يضيف حقول التحليل المنظم لجدول image_analyses؛
 * v6 (v1.8) يضيف بطاقات الشخصيات ولوحات الحلقات السينمائية وفهارس
 * مفاتيح الربط والترتيب التي تثبت الاستعلامات الحاجة إليها؛
 * v7 (v2.0) يضيف إشارات وملاحظات الكتب المحلية.
 */
@Database(
    entities = [
        ProjectEntity::class,
        PromptEntity::class,
        AnalysisEntity::class,
        ActivityEntity::class,
        EditorFileEntity::class,
        ImageAnalysisEntity::class,
        PromptVersionEntity::class,
        ProjectConversationEntity::class,
        ProjectMessageEntity::class,
        StoryBookEntity::class,
        StoryBookPartEntity::class,
        StoryBookBookmarkEntity::class,
        CinematicCharacterEntity::class,
        CinematicEpisodeEntity::class,
        CinematicShotEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class ForgepromDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun promptDao(): PromptDao
    abstract fun analysisDao(): AnalysisDao
    abstract fun activityDao(): ActivityDao
    abstract fun editorFileDao(): EditorFileDao
    abstract fun imageAnalysisDao(): ImageAnalysisDao
    abstract fun promptVersionDao(): PromptVersionDao
    abstract fun projectConversationDao(): ProjectConversationDao
    abstract fun projectMessageDao(): ProjectMessageDao
    abstract fun storyBookDao(): StoryBookDao
    abstract fun cinematicCharacterDao(): CinematicCharacterDao
    abstract fun cinematicEpisodeDao(): CinematicEpisodeDao
    abstract fun cinematicShotDao(): CinematicShotDao

    companion object {

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `prompt_versions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`promptId` INTEGER NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`content` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `project_conversations` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`projectId` INTEGER NOT NULL, `title` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_conversations_projectId` ON `project_conversations` (`projectId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `project_messages` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`conversationId` INTEGER NOT NULL, `role` TEXT NOT NULL, " +
                        "`content` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`conversationId`) REFERENCES `project_conversations`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_messages_conversationId_createdAt_id` ON `project_messages` (`conversationId`, `createdAt`, `id`)")
            }
        }

        /**
         * v4 adds independent story books. The migration is additive and
         * preserves every project/prompt/conversation row.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                STORY_BOOK_MIGRATION_STATEMENTS.forEach { db.execSQL(it) }
            }
        }

        /**
         * v5 — حقول التحليل المنظم (R25): إضافات أعمدة فقط بقيم افتراضية،
         * تحفظ كل صفوف التحليلات السابقة كما هي.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                IMAGE_ANALYSIS_V5_STATEMENTS.forEach { db.execSQL(it) }
            }
        }

        internal val IMAGE_ANALYSIS_V5_STATEMENTS = listOf(
            "ALTER TABLE `image_analyses` ADD COLUMN `elementsJson` TEXT NOT NULL DEFAULT '[]'",
            "ALTER TABLE `image_analyses` ADD COLUMN `ocrJson` TEXT NOT NULL DEFAULT '[]'",
            "ALTER TABLE `image_analyses` ADD COLUMN `paletteJson` TEXT NOT NULL DEFAULT '[]'",
            "ALTER TABLE `image_analyses` ADD COLUMN `geometryJson` TEXT NOT NULL DEFAULT '{}'",
            "ALTER TABLE `image_analyses` ADD COLUMN `direction` TEXT NOT NULL DEFAULT 'LTR'",
            "ALTER TABLE `image_analyses` ADD COLUMN `isDark` INTEGER DEFAULT NULL",
            "ALTER TABLE `image_analyses` ADD COLUMN `sourceLabel` TEXT NOT NULL DEFAULT ''"
        )

        internal val STORY_BOOK_MIGRATION_STATEMENTS = listOf(
            "CREATE TABLE IF NOT EXISTS `story_books` (" +
                "`id` TEXT NOT NULL, `projectId` INTEGER NOT NULL, " +
                "`promptId` INTEGER NOT NULL, `title` TEXT NOT NULL, " +
                "`sourceName` TEXT NOT NULL, `sourceType` TEXT NOT NULL, " +
                "`partCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE INDEX IF NOT EXISTS `index_story_books_projectId_promptId` ON `story_books` (`projectId`, `promptId`)",
            "CREATE INDEX IF NOT EXISTS `index_story_books_updatedAt` ON `story_books` (`updatedAt`)",
            "CREATE TABLE IF NOT EXISTS `story_book_parts` (" +
                "`bookId` TEXT NOT NULL, `partIndex` INTEGER NOT NULL, " +
                "`content` TEXT NOT NULL, PRIMARY KEY(`bookId`, `partIndex`), " +
                "FOREIGN KEY(`bookId`) REFERENCES `story_books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            "CREATE INDEX IF NOT EXISTS `index_story_book_parts_bookId` ON `story_book_parts` (`bookId`)"
        )

        /**
         * v6 — جداول سينمائية جديدة وفهارس فقط؛ لا حذف ولا إعادة كتابة
         * لأي صف قائم، فيبقى الترقية آمنًا من كل إصدار سابق مدعوم.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                CINEMATIC_V6_STATEMENTS.forEach { db.execSQL(it) }
            }
        }

        internal val CINEMATIC_V6_STATEMENTS = listOf(
            "CREATE TABLE IF NOT EXISTS `cinematic_characters` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`nameAr` TEXT NOT NULL, `descriptionEn` TEXT NOT NULL, " +
                "`wardrobeEn` TEXT NOT NULL, `modestDress` INTEGER NOT NULL, " +
                "`visualReference` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)",
            "CREATE INDEX IF NOT EXISTS `index_cinematic_characters_updatedAt` " +
                "ON `cinematic_characters` (`updatedAt`)",
            "CREATE TABLE IF NOT EXISTS `cinematic_episodes` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, `aspect` TEXT NOT NULL, " +
                "`targetSeconds` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)",
            "CREATE INDEX IF NOT EXISTS `index_cinematic_episodes_updatedAt` " +
                "ON `cinematic_episodes` (`updatedAt`)",
            "CREATE TABLE IF NOT EXISTS `cinematic_shots` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`episodeId` INTEGER NOT NULL, `position` INTEGER NOT NULL, " +
                "`ideaAr` TEXT NOT NULL, `subjectEn` TEXT NOT NULL, " +
                "`characterCardId` INTEGER NOT NULL, `duration` TEXT NOT NULL, " +
                "`shot` TEXT NOT NULL, `camera` TEXT NOT NULL, " +
                "`light` TEXT NOT NULL, `era` TEXT NOT NULL, `mood` TEXT NOT NULL, " +
                "`liveMotion` INTEGER NOT NULL, `modestDress` INTEGER NOT NULL, " +
                "`noOnScreenText` INTEGER NOT NULL, `voiceoverAr` TEXT NOT NULL, " +
                "`transitionAr` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "FOREIGN KEY(`episodeId`) REFERENCES `cinematic_episodes`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)",
            "CREATE INDEX IF NOT EXISTS `index_cinematic_shots_episodeId_position` " +
                "ON `cinematic_shots` (`episodeId`, `position`)",
            "CREATE INDEX IF NOT EXISTS `index_cinematic_shots_characterCardId` " +
                "ON `cinematic_shots` (`characterCardId`)",
            // فهارس استعلامات قائمة فعلًا: قوائم مشروع مرتبة بالتحديث/الإنشاء.
            "CREATE INDEX IF NOT EXISTS `index_projects_isArchived_isPinned_updatedAt` " +
                "ON `projects` (`isArchived`, `isPinned`, `updatedAt`)",
            "CREATE INDEX IF NOT EXISTS `index_prompts_projectId_updatedAt` " +
                "ON `prompts` (`projectId`, `updatedAt`)",
            "CREATE INDEX IF NOT EXISTS `index_analyses_projectId_createdAt` " +
                "ON `analyses` (`projectId`, `createdAt`)",
            "CREATE INDEX IF NOT EXISTS `index_activities_at` ON `activities` (`at`)",
            "CREATE INDEX IF NOT EXISTS `index_editor_files_projectId_updatedAt` " +
                "ON `editor_files` (`projectId`, `updatedAt`)",
            "CREATE INDEX IF NOT EXISTS `index_image_analyses_projectId_createdAt` " +
                "ON `image_analyses` (`projectId`, `createdAt`)",
            "CREATE INDEX IF NOT EXISTS `index_prompt_versions_promptId_createdAt` " +
                "ON `prompt_versions` (`promptId`, `createdAt`)"
        )

        /**
         * v7 — جدول إشارات كتب جديد فقط؛ لا مساس بأي صف قائم.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                BOOKMARK_V7_STATEMENTS.forEach { db.execSQL(it) }
            }
        }

        internal val BOOKMARK_V7_STATEMENTS = listOf(
            "CREATE TABLE IF NOT EXISTS `story_book_bookmarks` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`bookId` TEXT NOT NULL, `partIndex` INTEGER NOT NULL, " +
                "`charOffset` INTEGER NOT NULL, `note` TEXT NOT NULL, " +
                "`excerpt` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "FOREIGN KEY(`bookId`) REFERENCES `story_books`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)",
            "CREATE INDEX IF NOT EXISTS `index_story_book_bookmarks_bookId` " +
                "ON `story_book_bookmarks` (`bookId`)"
        )

        fun build(context: Context): ForgepromDatabase =
            Room.databaseBuilder(context, ForgepromDatabase::class.java, "forgeprom.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
    }
}
