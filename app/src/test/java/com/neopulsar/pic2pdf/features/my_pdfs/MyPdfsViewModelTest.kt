package com.neopulsar.pic2pdf.features.my_pdfs

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import com.neopulsar.pic2pdf.core.data.repository.SortOrderPreferences
import com.neopulsar.pic2pdf.core.image.ThumbnailGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MyPdfsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var viewModel: MyPdfsViewModel
    private lateinit var fakePdfRepository: FakePdfRepository
    private lateinit var fakeSortOrderPreferences: FakeSortOrderPreferences
    private val fakeThumbnailGenerator = FakeThumbnailGenerator()
    private val fakeApplication = FakeApplication()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakePdfRepository = FakePdfRepository()
        fakeSortOrderPreferences = FakeSortOrderPreferences()
        viewModel = MyPdfsViewModel(fakePdfRepository, fakeSortOrderPreferences, fakeThumbnailGenerator, fakeApplication)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `onSortOrderChanged updates sort order in state`() = runTest {
        viewModel.onSortOrderChanged(SortOrder.NAME_ASC)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(SortOrder.NAME_ASC, viewModel.state.value.sortOrder)
    }

    @Test
    fun `onSortOrderChanged persists sort order to preferences`() = runTest {
        viewModel.onSortOrderChanged(SortOrder.SIZE_DESC)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("SIZE_DESC", fakeSortOrderPreferences.savedSortOrder)
    }

    @Test
    fun `onSortOrderChanged dismisses sort sheet`() = runTest {
        viewModel.onSortClicked()
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onSortOrderChanged(SortOrder.DATE_DESC)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(false, viewModel.state.value.isSortSheetVisible)
    }

    @Test
    fun `onSearchQueryChanged updates query in state`() = runTest {
        viewModel.onSearchQueryChanged("invoice")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("invoice", viewModel.state.value.searchQuery)
    }

    @Test
    fun `onRenameClicked sets rename target`() = runTest {
        val item = buildMyPdfItem(id = 42L, name = "Report.pdf")
        viewModel.onRenameClicked(item)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(item, viewModel.state.value.renameTarget)
    }

    @Test
    fun `onRenameDismissed clears rename target`() = runTest {
        val item = buildMyPdfItem(id = 1L, name = "Test.pdf")
        viewModel.onRenameClicked(item)
        viewModel.onRenameDismissed()
        testDispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.state.value.renameTarget)
    }

    @Test
    fun `onRenameConfirmed delegates to repository and clears target`() = runTest {
        val item = buildMyPdfItem(id = 5L, name = "Old.pdf")
        viewModel.onRenameClicked(item)
        viewModel.onRenameConfirmed("New")
        testDispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.state.value.renameTarget)
        assertEquals(5L, fakePdfRepository.lastRenamedId)
        assertEquals("New", fakePdfRepository.lastRenamedName)
    }

    // --- Helpers ---

    private fun buildMyPdfItem(id: Long, name: String) = MyPdfItem(
            id = id,
            name = name,
            formattedSize = "1 MB",
            formattedDate = "Jan 01, 2026",
            uriString = "content://test/$id",
            thumbnailPath = null,
            creationTimestamp = 1_700_000_000_000L,
            fileSizeInBytes = 1_000_000L,
            pageCount = 3
    )
}

// --- Fakes ---

private class FakePdfRepository : PdfRepository {
    var lastRenamedId: Long? = null
    var lastRenamedName: String? = null

    override fun getRecentPdfsStream(): Flow<List<GeneratedPdfEntity>> = flowOf(emptyList())
    override suspend fun insertPdf(pdf: GeneratedPdfEntity): Long = pdf.id
    override suspend fun deletePdf(pdf: GeneratedPdfEntity) {}
    override suspend fun deletePdfFiles(pdf: GeneratedPdfEntity) {}
    override suspend fun renamePdf(pdf: GeneratedPdfEntity, newName: String): Result<Unit> {
        lastRenamedId = pdf.id
        lastRenamedName = newName
        return Result.success(Unit)
    }
    override suspend fun clearHistory() {}
    override fun getPdfStream(id: Long): Flow<GeneratedPdfEntity?> = flowOf(null)
    override suspend fun setFavorite(id: Long, isFavorite: Boolean) {}
}

private class FakeSortOrderPreferences : SortOrderPreferences {
    var savedSortOrder: String? = null
    private val _sortOrder = MutableStateFlow("DATE_DESC")

    override val sortOrder: Flow<String> = _sortOrder

    override suspend fun setSortOrder(sortOrder: String) {
        savedSortOrder = sortOrder
        _sortOrder.value = sortOrder
    }
}

private class FakeThumbnailGenerator : ThumbnailGenerator {
    override suspend fun createThumbnail(context: android.content.Context, pdfUri: Uri): String? = null
}

private class FakeApplication : Application() {
    override fun getContentResolver(): ContentResolver = throw UnsupportedOperationException("not needed in tests")
    override fun getApplicationContext(): android.content.Context = this
}
