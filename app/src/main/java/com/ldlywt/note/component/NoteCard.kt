package com.ldlywt.note.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.toTime
import com.moriafly.salt.ui.SaltTheme
import dev.jeziellago.compose.markdowntext.MarkdownText

enum class NoteCardFrom {
    SEARCH, TAG_DETAIL, COMMON,
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    noteShowBean: NoteShowBean,
    navHostController: NavHostController,
    from: NoteCardFrom = NoteCardFrom.COMMON,
    onCommentClick: ((NoteShowBean) -> Unit)? = null,
    isCanNavigate: Boolean = true,
    highlightText: String = "",
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onSelectToggle: (() -> Unit)? = null,
    onEnterSelectionMode: (() -> Unit)? = null,
) {

    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    var isExpanded by rememberSaveable { mutableStateOf(true) }
    val note = noteShowBean.note

    Box {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) SaltTheme.colors.highlight.copy(alpha = 0.15f)
                             else SaltTheme.colors.subBackground
        ),
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(CardDefaults.shape)
            .combinedClickable(
                enabled = isCanNavigate,
                onClick = {
                    if (isSelectionMode) {
                        onSelectToggle?.invoke()
                    } else if (note.parentNoteId != null) {
                        navHostController.navigate(route = Screen.CommentList(note.parentNoteId!!))
                    } else {
                        navHostController.navigate(route = Screen.MemoPreview(noteShowBean.note.noteId))
                    }
                },
                onLongClick = {
                    if (isSelectionMode) {
                        onSelectToggle?.invoke()
                    } else {
                        openBottomSheet = true
                    }
                },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            MarkdownText(
                markdown = note.content,
                maxLines = if (isExpanded) 8 else Int.MAX_VALUE,
                style = SaltTheme.textStyles.paragraph.copy(
                    fontSize = 16.sp,
                    lineHeight = 26.sp,
                    color = SaltTheme.colors.text
                ), onTagClick = {
                    if (from == NoteCardFrom.COMMON && isCanNavigate) {
                        navHostController.navigate(Screen.TagDetail(it))
                    }
                },
                highlightText = highlightText
            )
            // 添加展开/收起按钮
            if (note.content.length > 200) {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = if (isExpanded) stringResource(R.string.read_more) else stringResource(R.string.collapse),
                    modifier = Modifier
                        .clickable { isExpanded = !isExpanded },
                    color = Color.Blue.copy(alpha = 0.5f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (noteShowBean.parentNote != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Gray.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
//                        .border(1.dp, SaltTheme.colors.subText.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
//                        .clickable {
//                            navHostController.navigate(route = Screen.InputDetail(noteShowBean.parentNote.noteId))
//                        }
                        .padding(8.dp)
                ) {
                    Text(
                        text = noteShowBean.parentNote.content,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        style = SaltTheme.textStyles.paragraph.copy(
                            fontSize = 13.sp,
                            color = SaltTheme.colors.subText
                        )
                    )
                }
            }

            if (note.attachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                ImageCard(note, navHostController)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                modifier = Modifier.padding(start = 2.dp),
                text = note.createTime.toTime(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
        if (isSelectionMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onSelectToggle?.invoke() },
                colors = CheckboxDefaults.colors(
                    checkedColor = SaltTheme.colors.highlight
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 18.dp)
            )
        }
    }

    if (!isSelectionMode) {
        ActionBottomSheet(
            navHostController = navHostController,
            noteShowBean = noteShowBean,
            show = openBottomSheet,
            onCommentClick = onCommentClick,
            onEnterSelectionMode = onEnterSelectionMode,
            onDismissRequest = {
                openBottomSheet = false
            }
        )
    }

}