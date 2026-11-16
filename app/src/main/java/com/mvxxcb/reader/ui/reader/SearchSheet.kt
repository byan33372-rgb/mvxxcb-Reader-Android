package com.mvxxcb.reader.ui.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.mvxxcb.reader.domain.model.SearchHit
import com.mvxxcb.reader.ui.theme.spacing

/** 书内全文搜索面板（契约 v1.2）：输入关键词 → 命中章节列表 → 点击跳转（连续模式精确落位到命中段落） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchSheet(
    visible: Boolean,
    searching: Boolean,
    results: List<SearchHit>?,
    onDismiss: () -> Unit,
    onSearch: (String) -> Unit,
    onHitSelected: (SearchHit) -> Unit,
) {
    if (!visible) return
    var query by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = MaterialTheme.spacing.md)
                .padding(bottom = MaterialTheme.spacing.md),
        ) {
            Text(
                "书内搜索",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = MaterialTheme.spacing.sm),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("搜索正文中包含的文字") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions {
                        if (query.isNotBlank()) {
                            focusManager.clearFocus()
                            onSearch(query)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(MaterialTheme.spacing.sm))
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onSearch(query)
                    },
                    enabled = !searching && query.isNotBlank(),
                ) {
                    if (searching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("搜索")
                    }
                }
            }

            Spacer(Modifier.size(MaterialTheme.spacing.sm))

            when {
                searching -> Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = MaterialTheme.spacing.md),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
                results == null -> {}
                results.isEmpty() -> Text(
                    "未找到包含该文字的已缓存章节",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(vertical = MaterialTheme.spacing.md),
                    textAlign = TextAlign.Center,
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                ) {
                    items(results, key = { it.chapterId }) { hit ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onHitSelected(hit) }
                                .padding(vertical = MaterialTheme.spacing.sm),
                        ) {
                            Text(
                                "第${hit.chapterIndex + 1}章 · ${hit.chapterTitle}",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.size(MaterialTheme.spacing.xs))
                            Text(
                                hit.snippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

