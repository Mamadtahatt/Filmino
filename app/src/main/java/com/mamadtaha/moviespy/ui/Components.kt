package com.mamadtaha.moviespy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mamadtaha.moviespy.data.Title
import com.mamadtaha.moviespy.data.WatchStore

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(action, color = Accent, fontSize = 13.sp, fontFamily = Vazir,
                modifier = Modifier.clickable { onAction() }.padding(4.dp))
        }
    }
}


@Composable
fun WatchedBadge(finished: Boolean = false) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Accent)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.CheckCircle, null, tint = Color.White, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            if (finished) "دیده شده" else "بازدید شده",
            color = Color.White, fontFamily = Vazir, fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PosterCard(title: Title, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    val watchKey = WatchStore.movieKey(title.id)
    Column(modifier.width(128.dp).clickable { onClick() }) {
        Box {
            AsyncImage(
                model = title.image, contentDescription = title.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(0.68f)
                    .clip(RoundedCornerShape(16.dp))
            )
            if (!title.isSeries && WatchStore.isWatched(context, watchKey)) {
                Box(Modifier.align(Alignment.TopStart).padding(6.dp)) {
                    WatchedBadge(WatchStore.isFinished(context, watchKey))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(title.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, null, tint = StarGold, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                if (title.imdb > 0) "%.1f".format(title.imdb) else "—",
                color = TextMuted, fontSize = 12.sp, fontFamily = Vazir
            )
            if (title.year > 0) Text("  •  ${title.year}", color = TextMuted, fontSize = 12.sp, fontFamily = Vazir)
        }
    }
}

@Composable
fun TitleRowItem(title: Title, rank: Int? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            .glass().clickable { onClick() }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rank != null) {
            Text("$rank", color = Accent, fontWeight = FontWeight.Bold, fontSize = 20.sp,
                fontFamily = Vazir, modifier = Modifier.padding(horizontal = 8.dp))
        }
        AsyncImage(
            model = title.image, contentDescription = title.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(56.dp).aspectRatio(0.68f).clip(RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title.title, style = MaterialTheme.typography.titleMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            val meta = listOfNotNull(
                title.year.takeIf { it > 0 }?.toString(),
                title.duration,
                title.genres.firstOrNull()?.title
            ).joinToString("  •  ")
            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, null, tint = StarGold, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (title.imdb > 0) "IMDb %.1f".format(title.imdb) else "IMDb —",
                    color = TextMuted, fontSize = 12.sp, fontFamily = Vazir)
            }
        }
    }
}


/** Three-column grid poster card: blue year badge bottom-right, orange rating bottom-left, title centered below the poster. */
@Composable
fun TitleGridCard(title: Title, rank: Int? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    val watchKey = WatchStore.movieKey(title.id)
    Column(
        modifier.clip(RoundedCornerShape(8.dp)).background(GlassFill).clickable { onClick() }
    ) {
        Box {
            AsyncImage(
                model = title.image, contentDescription = title.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(0.68f)
            )
            if (title.year > 0) {
                // RTL: BottomStart is the poster's bottom-right
                Text(
                    "${title.year}", color = Color.White, fontFamily = Vazir,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomStart)
                        .background(Color(0xFF1976D2)).padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
            if (title.imdb > 0) {
                // RTL: BottomEnd is the poster's bottom-left
                Text(
                    "%.1f".format(title.imdb), color = Color.White, fontFamily = Vazir,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .background(Color(0xFFF57C00)).padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
            if (rank != null) {
                Text(
                    "$rank", color = Color.White, fontFamily = Vazir,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopStart)
                        .clip(RoundedCornerShape(bottomEnd = 8.dp)).background(Accent)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            if (!title.isSeries && WatchStore.isWatched(context, watchKey)) {
                Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                    WatchedBadge(WatchStore.isFinished(context, watchKey))
                }
            }
        }
        Text(
            title.title, color = TextMain, fontFamily = Vazir,
            fontSize = 13.sp, fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp)
        )
    }
}

/** Three-column title grid with optional full-width header/footer. */
@Composable
fun TitleGrid(
    titles: List<Title>,
    onTitle: (Title) -> Unit,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    onNearEnd: (() -> Unit)? = null,
    bottomPadding: androidx.compose.ui.unit.Dp = 28.dp
) {
    val gridState = rememberLazyGridState()
    if (onNearEnd != null) {
        val nearEnd by remember {
            derivedStateOf {
                val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                last >= gridState.layoutInfo.totalItemsCount - 7
            }
        }
        LaunchedEffect(nearEnd, titles.size) {
            if (nearEnd) onNearEnd()
        }
    }
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (header != null) {
            item(span = { GridItemSpan(maxLineSpan) }) { header() }
        }
        items(titles) { TitleGridCard(it) { onTitle(it) } }
        if (footer != null) {
            item(span = { GridItemSpan(maxLineSpan) }) { footer() }
        }
    }
}

@Composable
fun GlassChip(text: String, selected: Boolean = false, onClick: () -> Unit = {}) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) Accent else GlassFill,
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(text, color = if (selected) Color.White else TextMain,
            fontFamily = Vazir, fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
    }
}

@Composable
fun LoadingBox() {
    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Accent)
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(24.dp).glass().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
            Text("تلاش دوباره", fontFamily = Vazir)
        }
    }
}

@Composable
fun EmptyBox(message: String) {
    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyMedium)
    }
}
