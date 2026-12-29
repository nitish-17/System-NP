package com.np.process.data.focusscreens

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.nextactions.NextActionsDao
import com.np.process.domain.focusscreens.FocusScreen
import com.np.process.domain.focusscreens.FocusScreenId
import com.np.process.domain.focusscreens.FocusScreenValidationResult
import com.np.process.domain.focusscreens.FocusScreensCatalog
import com.np.process.domain.focusscreens.FocusScreensLoadState
import com.np.process.domain.focusscreens.FocusScreensPolicies
import com.np.process.domain.focusscreens.FocusScreensRepository
import com.np.process.domain.focusscreens.FocusSection
import com.np.process.domain.focusscreens.FocusSectionId
import com.np.process.domain.focusscreens.FocusSectionValidationResult
import com.np.process.domain.focusscreens.FocusSubTab
import com.np.process.domain.focusscreens.FocusSubTabId
import com.np.process.domain.focusscreens.FocusSubTabValidationResult
import com.np.process.domain.nextactions.NextActionParentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock
import java.util.UUID

// State: state/focus-screens.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomFocusScreensRepository(
    private val database: ProcessDatabase,
    private val dao: FocusScreensDao,
    private val clock: Clock,
    private val nextActionsDao: NextActionsDao? = null,
) : FocusScreensRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val catalogState: Flow<FocusScreensLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                dao.observeScreens(),
                dao.observeSections(),
                dao.observeSubTabs(),
            ) { screenEntities, sectionEntities, subTabEntities ->
                val catalog =
                    FocusScreensCatalog(
                        screens = screenEntities.map { it.toDomain() },
                        sections = sectionEntities.map { it.toDomain() },
                        subTabs = subTabEntities.map { it.toDomain() },
                    )
                FocusScreensLoadState.Loaded(catalog) as FocusScreensLoadState
            }.flowOn(Dispatchers.Default)
                .onStart { emit(FocusScreensLoadState.Loading) }
                .catch { throwable ->
                    if (throwable is SQLiteException || throwable is IOException) {
                        emit(FocusScreensLoadState.Error("Unable to load Focus Screens."))
                    } else {
                        throw throwable
                    }
                }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun createFocusScreen(
        name: String,
        iconKey: String,
    ): Result<FocusScreen> =
        runSafeWriteResult {
            database.withTransaction {
                val existing = dao.getScreensOnce().map { it.toDomain() }
                when (
                    val validation =
                        FocusScreensPolicies.validateScreenInput(
                            nameInput = name,
                            iconKey = iconKey,
                            existingScreens = existing,
                        )
                ) {
                    is FocusScreenValidationResult.Invalid ->
                        error(validation.nameError ?: "Invalid screen details.")
                    is FocusScreenValidationResult.Valid -> {
                        val nextOrder = (dao.getMaxScreenSortOrder() ?: -1) + 1
                        val now = clock.millis()
                        val tempEntity =
                            FocusScreenEntity(
                                screenKey = "pending_${UUID.randomUUID()}",
                                name = validation.name,
                                iconKey = validation.iconKey,
                                sortOrder = nextOrder,
                                updatedAtEpochMillis = now,
                            )
                        val insertedId = dao.insertScreen(tempEntity)
                        val finalEntity =
                            tempEntity.copy(
                                id = insertedId,
                                screenKey = FocusScreen.screenKeyFor(FocusScreenId(insertedId)),
                            )
                        dao.updateScreen(finalEntity)
                        finalEntity.toDomain()
                    }
                }
            }
        }

    override suspend fun updateFocusScreen(
        id: FocusScreenId,
        name: String,
        iconKey: String,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existingScreens = dao.getScreensOnce().map { it.toDomain() }
                val existing = dao.getScreenById(id.value) ?: error("Screen not found.")
                when (
                    val validation =
                        FocusScreensPolicies.validateScreenInput(
                            nameInput = name,
                            iconKey = iconKey,
                            existingScreens = existingScreens,
                            editingId = id,
                        )
                ) {
                    is FocusScreenValidationResult.Invalid ->
                        error(validation.nameError ?: "Invalid screen details.")
                    is FocusScreenValidationResult.Valid -> {
                        dao.updateScreen(
                            existing.copy(
                                name = validation.name,
                                iconKey = validation.iconKey,
                                updatedAtEpochMillis = clock.millis(),
                            ),
                        )
                        if (existing.name != validation.name) {
                            dao.getSectionsForScreenOnce(id.value).forEach { sectionEntity ->
                                dao.getSubTabsForSectionOnce(sectionEntity.id).forEach { subTabEntity ->
                                    nextActionsDao?.updateParentSnapshotTitle(
                                        parentTypeName = NextActionParentType.FOCUS_SUB_TAB.name,
                                        parentId = subTabEntity.id,
                                        snapshotTitle =
                                            subTabEntity.toDomain().snapshotLabel(
                                                screenName = validation.name,
                                                sectionName = sectionEntity.name,
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

    override suspend fun deleteFocusScreen(id: FocusScreenId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val screen = dao.getScreenById(id.value) ?: return@withTransaction
                dao.getSectionsForScreenOnce(id.value).forEach { sectionEntity ->
                    dao.getSubTabsForSectionOnce(sectionEntity.id).forEach { subTabEntity ->
                        nextActionsDao?.detachParent(
                            parentTypeName = NextActionParentType.FOCUS_SUB_TAB.name,
                            parentId = subTabEntity.id,
                            snapshotTitle =
                                subTabEntity.toDomain().snapshotLabel(
                                    screenName = screen.name,
                                    sectionName = sectionEntity.name,
                                ),
                        )
                    }
                }
                dao.deleteScreenById(id.value)
            }
        }

    override suspend fun createSection(
        focusScreenId: FocusScreenId,
        name: String,
    ): Result<FocusSection> =
        runSafeWriteResult {
            database.withTransaction {
                dao.getScreenById(focusScreenId.value) ?: error("Screen not found.")
                val existing = dao.getSectionsForScreenOnce(focusScreenId.value).map { it.toDomain() }
                when (
                    val validation =
                        FocusScreensPolicies.validateSectionName(
                            nameInput = name,
                            focusScreenId = focusScreenId,
                            existingSections = existing,
                        )
                ) {
                    is FocusSectionValidationResult.Invalid -> error(validation.nameError)
                    is FocusSectionValidationResult.Valid -> {
                        val nextOrder = (dao.getMaxSectionSortOrder(focusScreenId.value) ?: -1) + 1
                        val entity =
                            FocusSectionEntity(
                                focusScreenId = focusScreenId.value,
                                name = validation.name,
                                sortOrder = nextOrder,
                                updatedAtEpochMillis = clock.millis(),
                            )
                        val insertedId = dao.insertSection(entity)
                        entity.copy(id = insertedId).toDomain()
                    }
                }
            }
        }

    override suspend fun renameSection(
        id: FocusSectionId,
        name: String,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getSectionById(id.value) ?: error("Tab not found.")
                val screen = dao.getScreenById(existing.focusScreenId) ?: error("Screen not found.")
                val siblingSections = dao.getSectionsForScreenOnce(existing.focusScreenId).map { it.toDomain() }
                when (
                    val validation =
                        FocusScreensPolicies.validateSectionName(
                            nameInput = name,
                            focusScreenId = FocusScreenId(existing.focusScreenId),
                            existingSections = siblingSections,
                            editingId = id,
                        )
                ) {
                    is FocusSectionValidationResult.Invalid -> error(validation.nameError)
                    is FocusSectionValidationResult.Valid -> {
                        dao.updateSection(
                            existing.copy(
                                name = validation.name,
                                updatedAtEpochMillis = clock.millis(),
                            ),
                        )
                        dao.getSubTabsForSectionOnce(id.value).forEach { subTabEntity ->
                            nextActionsDao?.updateParentSnapshotTitle(
                                parentTypeName = NextActionParentType.FOCUS_SUB_TAB.name,
                                parentId = subTabEntity.id,
                                snapshotTitle =
                                    subTabEntity.toDomain().snapshotLabel(
                                        screenName = screen.name,
                                        sectionName = validation.name,
                                    ),
                            )
                        }
                    }
                }
            }
        }

    override suspend fun deleteSection(id: FocusSectionId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val section = dao.getSectionById(id.value) ?: return@withTransaction
                val screen = dao.getScreenById(section.focusScreenId)
                val screenName = screen?.name ?: "Focus"
                dao.getSubTabsForSectionOnce(id.value).forEach { subTabEntity ->
                    nextActionsDao?.detachParent(
                        parentTypeName = NextActionParentType.FOCUS_SUB_TAB.name,
                        parentId = subTabEntity.id,
                        snapshotTitle =
                            subTabEntity.toDomain().snapshotLabel(
                                screenName = screenName,
                                sectionName = section.name,
                            ),
                    )
                }
                dao.deleteSectionById(id.value)
            }
        }

    override suspend fun createSubTab(
        sectionId: FocusSectionId,
        name: String,
    ): Result<FocusSubTab> =
        runSafeWriteResult {
            database.withTransaction {
                val section = dao.getSectionById(sectionId.value) ?: error("Section not found.")
                val existing = dao.getSubTabsForSectionOnce(sectionId.value).map { it.toDomain() }
                when (
                    val validation =
                        FocusScreensPolicies.validateSubTabName(
                            nameInput = name,
                            sectionId = sectionId,
                            sectionName = section.name,
                            existingSubTabs = existing,
                        )
                ) {
                    is FocusSubTabValidationResult.Invalid -> error(validation.nameError)
                    is FocusSubTabValidationResult.Valid -> {
                        val nextOrder = (dao.getMaxSubTabSortOrder(sectionId.value) ?: -1) + 1
                        val entity =
                            FocusSubTabEntity(
                                sectionId = sectionId.value,
                                name = validation.name,
                                sortOrder = nextOrder,
                                updatedAtEpochMillis = clock.millis(),
                            )
                        val insertedId = dao.upsertSubTab(entity)
                        entity.copy(id = insertedId).toDomain()
                    }
                }
            }
        }

    override suspend fun renameSubTab(
        id: FocusSubTabId,
        name: String,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getSubTabById(id.value) ?: error("Focus not found.")
                val section = dao.getSectionById(existing.sectionId) ?: error("Section not found.")
                val screen = dao.getScreenById(section.focusScreenId) ?: error("Screen not found.")
                val siblingSubTabs = dao.getSubTabsForSectionOnce(existing.sectionId).map { it.toDomain() }
                when (
                    val validation =
                        FocusScreensPolicies.validateSubTabName(
                            nameInput = name,
                            sectionId = FocusSectionId(existing.sectionId),
                            sectionName = section.name,
                            existingSubTabs = siblingSubTabs,
                            excludingId = id,
                        )
                ) {
                    is FocusSubTabValidationResult.Invalid -> error(validation.nameError)
                    is FocusSubTabValidationResult.Valid -> {
                        val updated =
                            existing.copy(
                                name = validation.name,
                                updatedAtEpochMillis = clock.millis(),
                            )
                        dao.upsertSubTab(updated)
                        nextActionsDao?.updateParentSnapshotTitle(
                            parentTypeName = NextActionParentType.FOCUS_SUB_TAB.name,
                            parentId = id.value,
                            snapshotTitle =
                                updated.toDomain().snapshotLabel(
                                    screenName = screen.name,
                                    sectionName = section.name,
                                ),
                        )
                    }
                }
            }
        }

    override suspend fun deleteSubTab(id: FocusSubTabId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getSubTabById(id.value) ?: return@withTransaction
                val section = dao.getSectionById(existing.sectionId)
                val screen = section?.let { dao.getScreenById(it.focusScreenId) }
                val snapshotLabel =
                    when {
                        section != null && screen != null ->
                            existing.toDomain().snapshotLabel(screen.name, section.name)
                        section != null -> "${section.name} · ${existing.name}"
                        else -> existing.name
                    }
                nextActionsDao?.detachParent(
                    parentTypeName = NextActionParentType.FOCUS_SUB_TAB.name,
                    parentId = id.value,
                    snapshotTitle = snapshotLabel,
                )
                dao.deleteSubTabById(id.value)
            }
        }

    private suspend inline fun runSafeWrite(crossinline block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }

    private suspend inline fun <T> runSafeWriteResult(crossinline block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }
}
