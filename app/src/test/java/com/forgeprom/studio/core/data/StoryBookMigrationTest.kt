package com.forgeprom.studio.core.data

import org.junit.Assert.assertTrue
import org.junit.Test

/** JVM-level migration contract; SQL must be additive to preserve user data. */
class StoryBookMigrationTest {
    @Test
    fun migrationOnlyCreatesBookTablesAndIndexes() {
        val statements = ForgepromDatabase.STORY_BOOK_MIGRATION_STATEMENTS
        assertTrue(statements.any { it.contains("CREATE TABLE IF NOT EXISTS `story_books`") })
        assertTrue(statements.any { it.contains("CREATE TABLE IF NOT EXISTS `story_book_parts`") })
        assertTrue(statements.all { it.startsWith("CREATE TABLE") || it.startsWith("CREATE INDEX") })
        // ON DELETE CASCADE is a foreign-key declaration, not data deletion.
        val destructiveStatement = Regex("^(DROP|DELETE|ALTER|TRUNCATE)\\b", RegexOption.IGNORE_CASE)
        assertTrue(statements.none { destructiveStatement.containsMatchIn(it.trimStart()) })
        assertTrue(statements.any { it.contains("ON DELETE CASCADE") })
    }
}
