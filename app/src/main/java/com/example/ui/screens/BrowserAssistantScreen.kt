package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BrowserBookmarkEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalBhavishyaColors

@Composable
fun BrowserAssistantScreen(
    summaryOutput: String,
    isBusy: Boolean,
    bookmarks: List<BrowserBookmarkEntity>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSearchWeb: (String) -> Unit,
    onSearchYouTube: (String) -> Unit,
    onSummarizeUrl: (String) -> Unit,
    onDeleteBookmark: (BrowserBookmarkEntity) -> Unit,
) {
    val ext = LocalBhavishyaColors.current
    var queryOrUrl by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.desc_back))
                    }
                    Column {
                        Text("Chrome & Search Assistant", style = MaterialTheme.typography.headlineMedium)
                        Text("Open websites, search web/YouTube & summarize pages with AI", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                GlassCard(borderColor = ext.cyanGlow.copy(alpha = 0.4f)) {
                    OutlinedTextField(
                        value = queryOrUrl,
                        onValueChange = { queryOrUrl = it },
                        label = { Text("Enter URL or search query") },
                        placeholder = { Text("e.g., https://developer.android.com or latest AI news") },
                        leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("browser_input_field"),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (queryOrUrl.contains(".") && !queryOrUrl.contains(" ")) onOpenUrl(queryOrUrl)
                                else onSearchWeb(queryOrUrl)
                            },
                            enabled = queryOrUrl.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Chrome")
                        }
                        OutlinedButton(
                            onClick = { onSearchYouTube(queryOrUrl) },
                            enabled = queryOrUrl.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("YouTube")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onSummarizeUrl(queryOrUrl) },
                        enabled = !isBusy && queryOrUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("summarize_webpage_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Fetch & Summarize Webpage with AI")
                        }
                    }
                }
            }

            // Quick Links
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = { onOpenUrl("https://www.google.com") }, label = { Text("Google") })
                    AssistChip(onClick = { onOpenUrl("https://github.com") }, label = { Text("GitHub") })
                    AssistChip(onClick = { onOpenUrl("https://developer.android.com") }, label = { Text("Android Docs") })
                }
            }

            if (summaryOutput.isNotBlank()) {
                item {
                    GlassCard(borderColor = ext.tealGlow.copy(alpha = 0.45f)) {
                        Text("AI Webpage Summary", style = MaterialTheme.typography.titleMedium, color = ext.tealGlow)
                        Spacer(Modifier.height(6.dp))
                        Text(summaryOutput, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                SectionHeader(title = "Saved Research & Bookmarks", subtitle = "Pages summarized by Bhavishya AI")
            }

            if (bookmarks.isEmpty()) {
                item {
                    GlassCard {
                        Text("No saved summaries yet. Enter a public article URL above and tap Fetch & Summarize.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(bookmarks, key = { it.id }) { bm ->
                    Surface(shape = RoundedCornerShape(16.dp), color = ext.glassFill, onClick = { onOpenUrl(bm.url) }) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = ext.cyanGlow)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bm.title, style = MaterialTheme.typography.titleSmall)
                                Text(bm.url, style = MaterialTheme.typography.labelSmall, color = ext.cyanGlow)
                                if (bm.lastSummary.isNotBlank()) {
                                    Text(bm.lastSummary, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { onDeleteBookmark(bm) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bookmark")
                            }
                        }
                    }
                }
            }
        }
    }
}
