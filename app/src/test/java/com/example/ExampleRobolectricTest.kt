package com.example

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.data.local.NoorDatabase
import com.example.data.local.SeedData
import com.example.data.repository.DuaRepository
import com.example.data.repository.ProjectRepository
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.ProjectConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: NoorDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        if (!WorkManager.isInitialized()) {
            val config = Configuration.Builder()
                .setMinimumLoggingLevel(Log.DEBUG)
                .setExecutor(SynchronousExecutor())
                .build()
            WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        }
        db = Room.inMemoryDatabaseBuilder(context, NoorDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appNameMatchesNoorAlDua() {
        val appName = context.getString(R.string.app_name)
        assertEquals("نور الدعاء", appName)
    }

    @Test
    fun roomPersistsDuasAndProjectsAcrossSessions() = runTest {
        val duaRepo = DuaRepository(db.duaDao())
        duaRepo.ensureSeeded()
        val duas = duaRepo.allDuas.first()
        assertEquals(SeedData.initialDuas().size, duas.size)

        val projectRepo = ProjectRepository(db.projectDao(), db.exportDao())
        val created = ProjectConfig(
            id = "proj_test_1",
            name = "مشروع دعاء الرزق",
            duaId = duas.first().id,
            duaTitle = duas.first().title,
            duaFullText = duas.first().text,
            duaSource = duas.first().source,
            duaCategoryId = duas.first().categoryId,
            aspectRatio = AspectRatioOption.RATIO_9_16,
        )
        projectRepo.saveProject(created)

        val loaded = projectRepo.getById("proj_test_1")
        assertNotNull(loaded)
        assertEquals("مشروع دعاء الرزق", loaded?.name)

        val duplicated = projectRepo.duplicateProject("proj_test_1")
        assertNotNull(duplicated)
        assertEquals(2, projectRepo.allProjects.first().size)
    }
}
