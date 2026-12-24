package com.mamadtaha.moviespy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.mamadtaha.moviespy.data.Country
import com.mamadtaha.moviespy.data.Genre
import com.mamadtaha.moviespy.data.Source
import com.mamadtaha.moviespy.data.Title
import com.mamadtaha.moviespy.data.WatchStore
import android.content.Intent
import android.net.Uri

/** Opens the link in the app itself first (Rubika/Telegram); falls back to the browser. */
private fun openInApp(
    context: android.content.Context,
    packages: List<String>,
    appUri: String,
    webUrl: String
) {
    for (pkg in packages) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(appUri)).setPackage(pkg)
            context.startActivity(intent)
            return
        } catch (e: Exception) {
            // App not installed; try the next option or the browser
        }
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(appUri)))
    } catch (e: Exception) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)))
    }
}

@Composable
fun HomeScreen(
    onTitle: (Title) -> Unit,
    onSeeAll: (kind: String, title: String) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var menuOpen by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    if (aboutOpen) {
        AlertDialog(
            onDismissRequest = { aboutOpen = false },
            title = { Text("درباره ما", fontFamily = Vazir) },
            text = {
                Column {
                    Text("فیلمینو — فیلم، سریال و دنیای سرگرمی", fontFamily = Vazir)
                    Spacer(Modifier.height(12.dp))
                    Text("گیت‌هاب سازنده:", fontFamily = Vazir, color = TextMuted)
                    Text("github.com/Mamadtahatt", fontFamily = Vazir, color = Accent,
                        modifier = Modifier.clickable {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Mamadtahatt")))
                        })
                    Spacer(Modifier.height(12.dp))
                    Text("انتقادات و پیشنهادات در تلگرام:", fontFamily = Vazir, color = TextMuted)
                    Text("@nobles_hit", fontFamily = Vazir, color = Accent,
                        modifier = Modifier.clickable {
                            openInApp(
                                context,
                                listOf("org.telegram.messenger", "org.telegram.messenger.web"),
                                "tg://resolve?domain=nobles_hit",
                                "https://t.me/nobles_hit"
                            )
                        })
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "برای خبرهای جدید و به‌روزرسانی‌ها، کانال روبیکای ما را به نشانی زیر دنبال کنید:",
                        fontFamily = Vazir, color = TextMuted
                    )
                    Text("@Filmino_news", fontFamily = Vazir, color = Accent,
                        modifier = Modifier.clickable {
                            openInApp(
                                context,
                                listOf("app.rbmain.a", "ir.resaneh1.iptv"),
                                "https://rubika.ir/Filmino_news",
                                "https://rubika.ir/Filmino_news"
                            )
                        })
                }
            },
            confirmButton = {
                TextButton(onClick = { aboutOpen = false }) { Text("بستن", fontFamily = Vazir) }
            }
        )
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 110.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(Accent, AccentBlue))),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.PlayArrow, null, tint = Color.White) }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Filmino", style = MaterialTheme.typography.titleLarge)
                        Text("فیلم، سریال و دنیای سرگرمی", style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.weight(1f))
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.Menu, contentDescription = "منو", tint = TextMain, modifier = Modifier.size(22.dp))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("درباره ما", fontFamily = Vazir) },
                                onClick = { menuOpen = false; aboutOpen = true }
                            )
                        }
                    }
                }
            }
        }
        when {
            state.loading -> item { LoadingBox() }
            state.error != null -> item { ErrorBox(state.error!!) { viewModel.load() } }
            state.data != null -> {
                val data = state.data!!
                val heroes = data.movies.take(5)
                if (heroes.isNotEmpty()) {
                    item {
                        val pagerState = rememberPagerState(pageCount = { heroes.size })
                        LaunchedEffect(pagerState) {
                            while (true) {
                                delay(3000)
                                val next = (pagerState.currentPage + 1) % heroes.size
                                pagerState.animateScrollToPage(next)
                            }
                        }
                        Column {
                            HorizontalPager(state = pagerState) { page ->
                                val hero = heroes[page]
                                Box(
                                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(210.dp)
                                        .clip(RoundedCornerShape(24.dp)).clickable { onTitle(hero) }
                                ) {
                                    AsyncImage(
                                        model = hero.cover.ifBlank { hero.image },
                                        contentDescription = hero.title, contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        Modifier.fillMaxSize().background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, BgDeep.copy(alpha = 0.92f))
                                            )
                                        )
                                    )
                                    Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                                        Text("تازه‌ترین فیلم‌ها", color = Accent, fontFamily = Vazir, fontSize = 12.sp)
                                        Text(hero.title, style = MaterialTheme.typography.headlineMedium,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Star, null, tint = StarGold, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("%.1f".format(hero.imdb), color = TextMain, fontFamily = Vazir)
                                            if (hero.year > 0) Text("  •  ${hero.year}", color = TextMuted, fontFamily = Vazir)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                repeat(heroes.size) { index ->
                                    val selected = pagerState.currentPage == index
                                    Box(
                                        Modifier.padding(horizontal = 3.dp)
                                            .size(if (selected) 8.dp else 6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (selected) Accent else TextMuted.copy(alpha = 0.4f))
                                    )
                                }
                            }
                        }
                    }
                }
                item { SectionHeader("فیلم‌های جدید", "مشاهده همه") { onSeeAll("new_movie", "فیلم‌های جدید") } }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(data.movies.take(15)) { PosterCard(it) { onTitle(it) } }
                    }
                }
                item { SectionHeader("سریال‌های جدید", "مشاهده همه") { onSeeAll("new_series", "سریال‌های جدید") } }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(data.series.take(15)) { PosterCard(it) { onTitle(it) } }
                    }
                }
                item { SectionHeader("برترین‌های IMDb", "مشاهده همه") { onSeeAll("top_movie", "برترین‌های IMDb") } }
                items(data.topImdb.take(9).chunked(3)) { rowTitles ->
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTitles.forEach { title ->
                            TitleGridCard(
                                title,
                                rank = data.topImdb.indexOf(title) + 1,
                                modifier = Modifier.weight(1f)
                            ) { onTitle(title) }
                        }
                        repeat(3 - rowTitles.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(onTitle: (Title) -> Unit, viewModel: SearchViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Text("جستجو", style = MaterialTheme.typography.headlineMedium)
            Text("فیلم و سریال موردعلاقه‌ات را پیدا کن", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("جستجوی فیلم، سریال...", fontFamily = Vazir, color = TextMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GlassFill, unfocusedContainerColor = GlassFill,
                    focusedBorderColor = Accent, unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextMain, unfocusedTextColor = TextMain
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    searched = true; viewModel.search(query)
                }),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { searched = true; viewModel.search(query) },
                colors = ButtonDefaults.buttonColors(containerColor = Accent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("جستجو کن", fontFamily = Vazir, fontWeight = FontWeight.Bold) }
        }
        when {
            state.loading -> LoadingBox()
            state.error != null -> ErrorBox(state.error!!) { viewModel.search(query) }
            searched && state.data.isNullOrEmpty() -> EmptyBox("چیزی پیدا نشد؛ اسم دیگری را امتحان کن.")
            !searched -> EmptyBox("نام فیلم یا سریال را بنویس و جستجو کن.")
            else -> TitleGrid(
                titles = state.data!!,
                onTitle = onTitle,
                bottomPadding = 118.dp,
                header = {
                    Text(
                        "${state.data!!.size} نتیجه", style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            )
        }
    }
}

@Composable
fun GenresScreen(
    onGenre: (Genre, isSeries: Boolean) -> Unit,
    viewModel: GenresViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var seriesMode by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Text("ژانرها", style = MaterialTheme.typography.headlineMedium)
            Text("بر اساس حال‌وهوایت انتخاب کن", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassChip("فیلم", selected = !seriesMode) { seriesMode = false }
                GlassChip("سریال", selected = seriesMode) { seriesMode = true }
            }
        }
        when {
            state.loading -> LoadingBox()
            state.error != null -> ErrorBox(state.error!!) { viewModel.load() }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 118.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.data ?: emptyList()) { genre ->
                    Box(
                        Modifier.aspectRatio(0.95f).glass(RoundedCornerShape(18.dp))
                            .clickable { onGenre(genre, seriesMode) }.padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(genre.title, style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold, maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun CountriesScreen(onCountry: (Country) -> Unit, viewModel: CountriesViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Text("کشورها", style = MaterialTheme.typography.headlineMedium)
            Text("سینمای هر کشور را کشف کن", style = MaterialTheme.typography.bodyMedium)
        }
        when {
            state.loading -> LoadingBox()
            state.error != null -> ErrorBox(state.error!!) { viewModel.load() }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 118.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.data ?: emptyList()) { country ->
                    Column(
                        Modifier.glass(RoundedCornerShape(18.dp))
                            .clickable { onCountry(country) }.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (country.image.isNotBlank()) {
                            AsyncImage(
                                model = country.image, contentDescription = country.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1.4f)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(country.title, style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun ListScreen(
    kind: String,
    id: Int,
    heading: String,
    onBack: () -> Unit,
    onTitle: (Title) -> Unit,
    viewModel: ListViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val loadingMore by viewModel.loadingMore.collectAsStateWithLifecycle()
    LaunchedEffect(kind, id) { viewModel.load(kind, id) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت", tint = TextMain)
            }
            Text(heading, style = MaterialTheme.typography.titleLarge)
        }
        when {
            state.loading -> LoadingBox()
            state.error != null -> ErrorBox(state.error!!) { viewModel.retry() }
            state.data.isNullOrEmpty() -> EmptyBox("موردی برای نمایش نیست.")
            else -> TitleGrid(
                titles = state.data!!,
                onTitle = onTitle,
                onNearEnd = { viewModel.loadMore() },
                footer = {
                    if (loadingMore) {
                        Box(
                            Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(color = Accent) }
                    }
                }
            )
        }
    }
}

@Composable
private fun SourceButtons(
    sources: List<Source>,
    onPlay: (Source) -> Unit
) {
    val context = LocalContext.current
    if (sources.isEmpty()) {
        Text("لینک پخش یا دانلودی برای این عنوان ثبت نشده.", style = MaterialTheme.typography.bodyMedium)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        sources.forEach { source ->
            val label = source.quality + if (source.type.isNotBlank()) "  •  ${source.type}" else ""
            Button(
                onClick = { onPlay(source) },
                colors = ButtonDefaults.buttonColors(containerColor = Accent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "پخش آنلاین $label",
                    fontFamily = Vazir, fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(source.url)))
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("دانلود $label", fontFamily = Vazir)
            }
        }
    }
}

@Composable
fun DetailScreen(
    title: Title,
    onBack: () -> Unit,
    onPlay: (Source, String, String) -> Unit = { _, _, _ -> },
    viewModel: DetailViewModel = viewModel()
) {
    val seasonsState by viewModel.seasons.collectAsStateWithLifecycle()
    LaunchedEffect(title.id) { if (title.isSeries) viewModel.loadSeasons(title.id) }
    var expandedSeason by remember { mutableStateOf(0) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(300.dp)) {
                AsyncImage(
                    model = title.cover.ifBlank { title.image },
                    contentDescription = title.title, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color.Transparent, BgDeep))
                    )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.padding(12.dp).clip(RoundedCornerShape(14.dp))
                        .background(GlassFill)
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت", tint = TextMain) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row {
                    AsyncImage(
                        model = title.image, contentDescription = title.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.width(104.dp).aspectRatio(0.68f)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title.title, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, null, tint = StarGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "IMDb " + if (title.imdb > 0) "%.1f".format(title.imdb) else "—",
                                fontFamily = Vazir, fontWeight = FontWeight.Bold, color = TextMain
                            )
                        }
                        val meta = listOfNotNull(
                            title.year.takeIf { it > 0 }?.toString(),
                            title.duration,
                            if (title.isSeries) "سریال" else "فیلم"
                        ).joinToString("  •  ")
                        Text(meta, style = MaterialTheme.typography.bodyMedium)
                        if (title.countries.isNotEmpty()) {
                            Text(
                                title.countries.joinToString("، ") { it.title },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                if (title.genres.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(title.genres) { GlassChip(it.title) }
                    }
                }
                if (title.description.isNotBlank()) {
                    Spacer(Modifier.height(20.dp))
                    Text("درباره عنوان", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().glass().padding(16.dp)) {
                        Text(title.description, style = MaterialTheme.typography.bodyLarge,
                            color = TextMuted, lineHeight = 24.sp)
                    }
                }
                Spacer(Modifier.height(24.dp))
                if (!title.isSeries) {
                    Text("لینک‌های دانلود", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    SourceButtons(title.sources) { source -> onPlay(source, title.title, WatchStore.movieKey(title.id)) }
                } else {
                    Text("فصل‌ها و قسمت‌ها", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        if (title.isSeries) {
            when {
                seasonsState.loading -> item { LoadingBox() }
                seasonsState.error != null -> item {
                    ErrorBox(seasonsState.error!!) { viewModel.retrySeasons() }
                }
                seasonsState.data.isNullOrEmpty() -> item { EmptyBox("فصلی برای این سریال ثبت نشده.") }
                else -> {
                    val seasons = seasonsState.data!!
                    itemsIndexed(seasons) { index, season ->
                        Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                            Row(
                                Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp))
                                    .clickable { expandedSeason = if (expandedSeason == index) -1 else index }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    season.title.ifBlank { "فصل ${index + 1}" },
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${season.episodes.size} قسمت",
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                            if (expandedSeason == index) {
                                Spacer(Modifier.height(10.dp))
                                season.episodes.forEach { episode ->
                                    Column(
                                        Modifier.fillMaxWidth()
                                            .glass(RoundedCornerShape(16.dp)).padding(14.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                episode.title.ifBlank { "قسمت ${episode.id}" },
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val epKey = WatchStore.episodeKey(title.id, season.id, episode.id)
                                            if (WatchStore.isWatched(LocalContext.current, epKey)) {
                                                WatchedBadge(WatchStore.isFinished(LocalContext.current, epKey))
                                            }
                                        }
                                        if (!episode.duration.isNullOrBlank()) {
                                            Text(episode.duration,
                                                style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        SourceButtons(episode.sources) { source -> onPlay(source, episode.title.ifBlank { title.title }, WatchStore.episodeKey(title.id, season.id, episode.id)) }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
