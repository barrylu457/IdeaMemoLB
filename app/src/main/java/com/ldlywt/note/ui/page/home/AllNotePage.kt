package com.ldlywt.note.ui.page.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AvTimer
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.ldlywt.note.R
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.NoteCard
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.state.NoteState
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.SortTime
import com.ldlywt.note.ui.page.input.ChatInputDialog
import com.ldlywt.note.ui.page.router.Screen
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.ldlywt.note.App
import com.ldlywt.note.utils.BackUp
import com.ldlywt.note.utils.FirstTimeWarmDialog
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.lunchMain
import com.ldlywt.note.utils.str
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun AllNotesPage(
    navController: NavHostController,
    hideBottomNavBar: ((Boolean) -> Unit)
) {
    val noteState: NoteState = LocalMemosState.current
    val viewModel = LocalMemosViewModel.current
    var showWarnDialog by rememberSaveable { mutableStateOf(false) }
    var showInputDialog by rememberSaveable { mutableStateOf(false) }
    var showDateRangePicker by rememberSaveable { mutableStateOf(false) }
    var parentNoteForComment by rememberSaveable { mutableStateOf<NoteShowBean?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var isGalleryMode by rememberSaveable { mutableStateOf(false) }

    // 多选模式状态
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedNoteIds by remember { mutableStateOf(setOf<Long>()) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val sortTime by SharedPreferencesUtils.sortTime.collectAsState(SortTime.UPDATE_TIME_DESC)
    var lastScrolledSortTime by rememberSaveable { mutableStateOf<SortTime?>(null) }

    LaunchedEffect(sortTime, noteState.notes) {
        if (lastScrolledSortTime != sortTime) {
            scrollToTop(coroutineScope, listState)
            if (noteState.notes.isNotEmpty()) {
                lastScrolledSortTime = sortTime
            }
        }
    }

    LaunchedEffect(Unit) {
        showWarnDialog = SettingsPreferences.firstLaunch.first()
    }

    // 退出多选模式
    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedNoteIds = emptySet()
    }

    RYScaffold(
        navController = null,
        titleContent = {
            if (isSelectionMode) {
                Text(
                    text = stringResource(R.string.selected_count, selectedNoteIds.size),
                    style = SaltTheme.textStyles.main.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text
                    )
                )
            } else {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HomeTabTitle(
                        selected = !isGalleryMode,
                        text = "Notes",
                        onClick = { isGalleryMode = false }
                    )
                    HomeTabTitle(
                        selected = isGalleryMode,
                        text = "Gallery",
                        onClick = { isGalleryMode = true }
                    )
                }
            }
        },
        actions = {
            if (isSelectionMode) {
                // 全选按钮
                IconButton(onClick = {
                    selectedNoteIds = if (selectedNoteIds.size == noteState.notes.size) {
                        emptySet()
                    } else {
                        noteState.notes.map { it.note.noteId }.toSet()
                    }
                }) {
                    Icon(
                        imageVector = Icons.Rounded.CheckBox,
                        contentDescription = R.string.select_all.str,
                        tint = SaltTheme.colors.text
                    )
                }
                // 分享按钮
                IconButton(
                    enabled = selectedNoteIds.isNotEmpty(),
                    onClick = {
                        val selected = noteState.notes.filter { it.note.noteId in selectedNoteIds }
                        lunchMain {
                            shareSelectedAsZip(context, selected)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = R.string.share_selected.str,
                        tint = if (selectedNoteIds.isNotEmpty()) SaltTheme.colors.highlight
                               else SaltTheme.colors.subText
                    )
                }
                // 批量删除按钮
                IconButton(
                    enabled = selectedNoteIds.isNotEmpty(),
                    onClick = { showDeleteConfirmDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = R.string.delete_selected.str,
                        tint = if (selectedNoteIds.isNotEmpty()) MaterialTheme.colorScheme.error
                               else SaltTheme.colors.subText
                    )
                }
                // 退出多选
                IconButton(onClick = {
                    isSelectionMode = false
                    selectedNoteIds = emptySet()
                }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = R.string.cancel_select.str,
                        tint = SaltTheme.colors.text
                    )
                }
            } else {
                Toolbar(navController, dateRangeBlock = {
                    showDateRangePicker = true
                }, onSortChanged = {
                    scrollToTop(coroutineScope, listState)
                })
            }
        },
        floatingActionButton = {
            if (!showInputDialog && !isSelectionMode) {
                FloatingActionButton(onClick = {
                    hideBottomNavBar.invoke(true)
                    parentNoteForComment = null
                    showInputDialog = true
                }, modifier = Modifier.padding(end = 16.dp, bottom = 32.dp)) {
                    Icon(
                        Icons.Rounded.Edit, stringResource(R.string.edit)
                    )
                }
            }
        },
        content = {

            Box {
                if (isGalleryMode) {
                    val galleryNotes = remember(noteState.notes) {
                        noteState.notes.filter { it.note.attachments.isNotEmpty() }
                    }
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp)
                    ) {
                        items(galleryNotes) { noteBean ->
                            GalleryItem(noteBean) {
                                navController.navigate(Screen.MemoPreview(noteBean.note.noteId))
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(100.dp))
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            count = noteState.notes.size,
                            key = { noteState.notes[it].note.noteId }
                        ) { index ->
                            val noteBean = noteState.notes[index]
                            NoteCard(
                                noteShowBean = noteBean,
                                navHostController = navController,
                                onCommentClick = {
                                    parentNoteForComment = it
                                    hideBottomNavBar.invoke(true)
                                    showInputDialog = true
                                },
                                isSelectionMode = isSelectionMode,
                                isSelected = noteBean.note.noteId in selectedNoteIds,
                                onSelectToggle = {
                                    selectedNoteIds = if (noteBean.note.noteId in selectedNoteIds) {
                                        selectedNoteIds - noteBean.note.noteId
                                    } else {
                                        selectedNoteIds + noteBean.note.noteId
                                    }
                                },
                                onEnterSelectionMode = {
                                    isSelectionMode = true
                                    selectedNoteIds = setOf(noteBean.note.noteId)
                                }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(100.dp))
                        }
                    }
                }

                if (showInputDialog) {
                    BackHandler(enabled = true) {
                        hideBottomNavBar.invoke(false)
                        showInputDialog = false
                        parentNoteForComment = null
                    }
                }

                ChatInputDialog(
                    isShow = showInputDialog,
                    parentNote = parentNoteForComment,
                    modifier =
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                ) {
                    hideBottomNavBar.invoke(false)
                    showInputDialog = false
                    parentNoteForComment = null
                    scrollToTop(coroutineScope, listState)
                }
            }
        }
    )

    if (showWarnDialog) {
        FirstTimeWarmDialog {
            lunchMain {
                SettingsPreferences.changeFirstLaunch(false)
                showWarnDialog = false
            }
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(stringResource(R.string.delete_selected)) },
            text = { Text(stringResource(R.string.delete_selected_confirm, selectedNoteIds.size)) },
            confirmButton = {
                TextButton(onClick = {
                    val toDelete = noteState.notes.filter { it.note.noteId in selectedNoteIds }
                    lunchMain {
                        toDelete.forEach { viewModel.deleteNote(it.note, it.tagList) }
                    }
                    isSelectionMode = false
                    selectedNoteIds = emptySet()
                    showDeleteConfirmDialog = false
                }) {
                    Text(
                        text = stringResource(R.string.sure),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showDateRangePicker) {
        ModernDateRangePicker(
            onDismissRequest = { showDateRangePicker = false },
            onConfirm = { startTime, endTime ->
                navController.navigate(
                    Screen.DateRangePage(
                        startTime = startTime,
                        endTime = endTime
                    )
                )
                showDateRangePicker = false
            }
        )
    }

}

@Composable
fun HomeTabTitle(
    selected: Boolean,
    text: String,
    onClick: () -> Unit
) {
    val color by animateColorAsState(
        targetValue = if (selected) SaltTheme.colors.text else SaltTheme.colors.subText,
        animationSpec = tween(durationMillis = 300), label = "colorAnim"
    )
    val fontSize by animateFloatAsState(
        targetValue = if (selected) 24f else 18f,
        animationSpec = tween(durationMillis = 300), label = "fontSizeAnim"
    )

    Box(
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Text(
            text = text,
            style = SaltTheme.textStyles.main.copy(
                fontSize = fontSize.sp,
                color = color,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

@Composable
fun GalleryItem(noteBean: NoteShowBean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(6.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SaltTheme.colors.subBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column {
            val firstImage = noteBean.note.attachments.firstOrNull()
            if (firstImage != null) {
                AsyncImage(
                    model = File(firstImage.path),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                )
            }
            Text(
                text = noteBean.note.content,
                style = SaltTheme.textStyles.main.copy(
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

private fun scrollToTop(
    coroutineScope: CoroutineScope,
    listState: LazyListState
) {
    coroutineScope.launch {
        delay(200)
        listState.scrollToItem(0)
    }
}

suspend fun shareSelectedAsZip(context: Context, notes: List<com.ldlywt.note.bean.NoteShowBean>) {
    val fileName = "IdeaMemo_selected_${System.currentTimeMillis()}.zip"
    val file = File(context.cacheDir, fileName)
    val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
    withContext(Dispatchers.IO) {
        BackUp.exportMarkDownZip(notes, uri)
    }
    val shareUri = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/zip"
        putExtra(Intent.EXTRA_STREAM, shareUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_selected)))
}

@Composable
private fun Toolbar(
    navController: NavHostController,
    dateRangeBlock: () -> Unit,
    onSortChanged: () -> Unit
) {
    IconButton(onClick = dateRangeBlock) {
        Icon(
            contentDescription = R.string.date_range.str,
            imageVector = Icons.Outlined.AvTimer,
            tint = SaltTheme.colors.text
        )
    }
    IconButton(
        onClick = {
            navController.navigate(route = Screen.TagList) {
                launchSingleTop = true
            }
        }
    ) {
        Icon(
            imageVector = Icons.Outlined.Tag,
            contentDescription = R.string.tag.str,
            tint = SaltTheme.colors.text
        )
    }

    IconButton(
        onClick = {
            navController.navigate(route = Screen.Search) {
                launchSingleTop = true
            }
        },
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = R.string.search_hint.str,
            tint = SaltTheme.colors.text
        )
    }

    SortFilterMenu(
        onSortChanged = {
            onSortChanged()
        }
    )
}

@Composable
fun SortFilterMenu(onSortChanged: () -> Unit = {}) {
    var expanded by remember { mutableStateOf(false) }
    val sortTime by SharedPreferencesUtils.sortTime.collectAsState(SortTime.UPDATE_TIME_DESC)
    val scope = rememberCoroutineScope()

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Outlined.FilterList,
                contentDescription = "sort",
                tint = SaltTheme.colors.text
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(SaltTheme.colors.popup)
        ) {
            SortMenuItem(
                text = stringResource(R.string.update_time_desc),
                selected = sortTime == SortTime.UPDATE_TIME_DESC,
                onClick = {
                    scope.launch {
                        SharedPreferencesUtils.updateSortTime(SortTime.UPDATE_TIME_DESC)
                        expanded = false
                        onSortChanged()
                    }
                }
            )
            SortMenuItem(
                text = stringResource(R.string.update_time_asc),
                selected = sortTime == SortTime.UPDATE_TIME_ASC,
                onClick = {
                    scope.launch {
                        SharedPreferencesUtils.updateSortTime(SortTime.UPDATE_TIME_ASC)
                        expanded = false
                        onSortChanged()
                    }
                }
            )
            SortMenuItem(
                text = stringResource(R.string.create_time_desc),
                selected = sortTime == SortTime.CREATE_TIME_DESC,
                onClick = {
                    scope.launch {
                        SharedPreferencesUtils.updateSortTime(SortTime.CREATE_TIME_DESC)
                        expanded = false
                        onSortChanged()
                    }
                }
            )
            SortMenuItem(
                text = stringResource(R.string.create_time_asc),
                selected = sortTime == SortTime.CREATE_TIME_ASC,
                onClick = {
                    scope.launch {
                        SharedPreferencesUtils.updateSortTime(SortTime.CREATE_TIME_ASC)
                        expanded = false
                        onSortChanged()
                    }
                }
            )
        }
    }
}

@Composable
fun SortMenuItem(text: String, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = text,
                    color = if (selected) SaltTheme.colors.highlight else SaltTheme.colors.text,
                    fontSize = 14.sp
                )
                if (selected) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        },
        onClick = onClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernDateRangePicker(
    onDismissRequest: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    val currentYear = LocalDate.now().year
    val years = remember { (currentYear - 10..currentYear + 10).toList() }
    val months = remember { (1..12).toList() }
    
    var startYear by remember { mutableIntStateOf(LocalDate.now().year) }
    var startMonth by remember { mutableIntStateOf(LocalDate.now().monthValue) }
    var startDay by remember { mutableIntStateOf(LocalDate.now().dayOfMonth) }

    var endYear by remember { mutableIntStateOf(LocalDate.now().year) }
    var endMonth by remember { mutableIntStateOf(LocalDate.now().monthValue) }
    var endDay by remember { mutableIntStateOf(LocalDate.now().dayOfMonth) }

    var selectingStartDate by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = SaltTheme.colors.background,
        dragHandle = { BottomSheetDefaults.DragHandle(color = SaltTheme.colors.subText.copy(alpha = 0.4f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismissRequest) {
                    Text(stringResource(R.string.cancel), color = SaltTheme.colors.subText)
                }
                Text(
                    text = stringResource(R.string.date_range),
                    style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.Bold)
                )
                TextButton(onClick = {
                    val start = LocalDate.of(startYear, startMonth, startDay)
                        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val end = LocalDate.of(endYear, endMonth, endDay)
                        .atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    onConfirm(start, end)
                }) {
                    Text(stringResource(R.string.confirm), color = SaltTheme.colors.highlight)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SaltTheme.colors.subBackground)
                    .padding(4.dp)
            ) {
                val tabModifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { selectingStartDate = !selectingStartDate }
                    .padding(vertical = 8.dp)

                Box(
                    modifier = tabModifier.then(
                        if (selectingStartDate) Modifier.background(SaltTheme.colors.background) else Modifier
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$startYear-$startMonth-$startDay",
                        style = SaltTheme.textStyles.main.copy(
                            fontSize = 14.sp,
                            fontWeight = if (selectingStartDate) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }

                Box(
                    modifier = tabModifier.then(
                        if (!selectingStartDate) Modifier.background(SaltTheme.colors.background) else Modifier
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$endYear-$endMonth-$endDay",
                        style = SaltTheme.textStyles.main.copy(
                            fontSize = 14.sp,
                            fontWeight = if (!selectingStartDate) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (selectingStartDate) {
                WheelDatePicker(
                    year = startYear,
                    month = startMonth,
                    day = startDay,
                    onYearChange = { startYear = it },
                    onMonthChange = { startMonth = it },
                    onDayChange = { startDay = it }
                )
            } else {
                WheelDatePicker(
                    year = endYear,
                    month = endMonth,
                    day = endDay,
                    onYearChange = { endYear = it },
                    onMonthChange = { endMonth = it },
                    onDayChange = { endDay = it }
                )
            }
        }
    }
}

@Composable
fun WheelDatePicker(
    year: Int,
    month: Int,
    day: Int,
    onYearChange: (Int) -> Unit,
    onMonthChange: (Int) -> Unit,
    onDayChange: (Int) -> Unit
) {
    val currentYear = LocalDate.now().year
    val years = remember { (currentYear - 20..currentYear + 5).toList() }
    val months = remember { (1..12).toList() }
    val days = remember(year, month) {
        val daysInMonth = java.time.YearMonth.of(year, month).lengthOfMonth()
        (1..daysInMonth).toList()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.weight(1f)) {
            WheelPicker(items = years, initialItem = year, onItemSelected = onYearChange)
        }
        Box(modifier = Modifier.weight(1f)) {
            WheelPicker(items = months, initialItem = month, onItemSelected = onMonthChange)
        }
        Box(modifier = Modifier.weight(1f)) {
            WheelPicker(items = days, initialItem = day, onItemSelected = onDayChange)
        }
    }
}

@Composable
fun <T> WheelPicker(
    items: List<T>,
    initialItem: T,
    onItemSelected: (T) -> Unit
) {
    val lazyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = items.indexOf(initialItem).coerceAtLeast(0)
    )
    
    val coroutineScope = rememberCoroutineScope()

    // 自动吸附到中心
    LaunchedEffect(lazyListState.isScrollInProgress) {
        if (!lazyListState.isScrollInProgress) {
            val centerIndex = lazyListState.firstVisibleItemIndex
            // 这里简单处理，取第一个可见项
            if (centerIndex < items.size) {
                onItemSelected(items[centerIndex])
                lazyListState.animateScrollToItem(centerIndex)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // 选择框遮罩
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(SaltTheme.colors.highlight.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
        )

        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(items.size) { index ->
                val item = items[index]
                Text(
                    text = item.toString(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    textAlign = TextAlign.Center,
                    style = SaltTheme.textStyles.main.copy(
                        fontSize = 18.sp,
                        fontWeight = if (lazyListState.firstVisibleItemIndex == index) FontWeight.Bold else FontWeight.Normal,
                        color = if (lazyListState.firstVisibleItemIndex == index) SaltTheme.colors.text else SaltTheme.colors.subText
                    )
                )
            }
        }
    }
}
