package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.MediaAndApkHelper
import com.example.data.DEFAULT_APP_CATEGORIES
import com.example.data.DEFAULT_GAME_CATEGORIES
import com.example.data.StoreApp
import com.example.data.StoreCategory
import com.example.data.StoreConfig
import com.example.data.ZenoTab
import com.example.ui.components.ZenoAppIcon
import com.example.ui.components.ZenoEmptyStateCard
import com.example.ui.components.ZenoRatingInline
import com.example.ui.components.ZenoSearchBar
import com.example.ui.theme.ZenoTheme

@Composable
fun HomeStoreScreen(
    apps: List<StoreApp>,
    config: StoreConfig,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onExploreGames: () -> Unit,
    onExploreApps: () -> Unit,
    onOpenApp: (StoreApp) -> Unit
) {
    val tokens = ZenoTheme.tokens
    val filtered = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter {
            it.name.contains(searchQuery, true) ||
                it.category.contains(searchQuery, true) ||
                it.developerName.contains(searchQuery, true)
        }
    }
    val trendingGames = remember(filtered) { filtered.filter { it.isGame } }
    val popularApps = remember(filtered) { filtered.filter { !it.isGame } }
    val topCharts = remember(filtered) { filtered.sortedByDescending { it.downloadsCount }.take(5) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            ZenoSearchBar(query = searchQuery, onQueryChange = onSearchChange)
        }

        if (searchQuery.isBlank() && config.bannerEnabled) {
            item {
                TopFreeGamesHeroBanner(
                    config = config,
                    onClick = onExploreGames
                )
            }
        }

        if (searchQuery.isNotBlank()) {
            item {
                SectionHeader(title = "Search results (${filtered.size})", onSeeMore = null)
                Spacer(modifier = Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    ZenoEmptyStateCard(
                        title = "No apps available yet",
                        subtitle = "No published apps match \"$searchQuery\"."
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filtered.forEach { app ->
                            AppChartRow(rank = null, app = app, onClick = { onOpenApp(app) })
                        }
                    }
                }
            }
        } else {
            item {
                SectionHeader(title = "Recommended for you", onSeeMore = onExploreApps)
                Spacer(modifier = Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    ZenoEmptyStateCard(
                        title = "No apps available yet",
                        subtitle = "Be the first developer to publish! Tap your profile icon → Publish Your App."
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filtered.take(10), key = { it.id }) { app ->
                            AppSquareCard(app = app, onClick = { onOpenApp(app) })
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Trending games",
                    trailingIcon = Icons.Filled.LocalFireDepartment,
                    trailingTint = tokens.amber,
                    onSeeMore = onExploreGames
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (trendingGames.isEmpty()) {
                    ZenoEmptyStateCard(
                        title = "No apps available yet",
                        subtitle = "Approved games will appear in Trending games."
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(trendingGames.take(10), key = { it.id }) { app ->
                            AppSquareCard(app = app, onClick = { onOpenApp(app) })
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Popular apps", onSeeMore = onExploreApps)
                Spacer(modifier = Modifier.height(10.dp))
                if (popularApps.isEmpty()) {
                    ZenoEmptyStateCard(
                        title = "No apps available yet",
                        subtitle = "Approved apps will appear in Popular apps."
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(popularApps.take(10), key = { it.id }) { app ->
                            AppSquareCard(app = app, onClick = { onOpenApp(app) })
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Top charts", onSeeMore = onExploreApps)
                Spacer(modifier = Modifier.height(10.dp))
                if (topCharts.isEmpty()) {
                    ZenoEmptyStateCard(
                        title = "No apps available yet",
                        subtitle = "Top charts update automatically from real verified downloads."
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        topCharts.forEachIndexed { index, app ->
                            AppChartRow(rank = index + 1, app = app, onClick = { onOpenApp(app) })
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun TopFreeGamesHeroBanner(
    config: StoreConfig,
    onClick: () -> Unit
) {
    val tokens = ZenoTheme.tokens
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.zeno_games_banner_1798637874894)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 186.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("hero_games_banner")
    ) {
        AsyncImage(
            model = R.drawable.zeno_games_banner_1798637874894,
            contentDescription = config.bannerTitle,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xFF0A1D4D).copy(alpha = 0.88f),
                        0.55f to Color(0xFF0A1D4D).copy(alpha = 0.45f),
                        1.0f to Color.Transparent
                    )
                )
        )
        Icon(
            imageVector = Icons.Filled.SportsEsports,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
                .size(28.dp)
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.65f)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = config.bannerTitle.ifBlank { "Top Free Games" },
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 30.sp
                ),
                color = Color.White
            )
            Text(
                text = config.bannerSubtitle.ifBlank { "Play More, Enjoy More!" },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White.copy(alpha = 0.92f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = tokens.yellow
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = config.bannerCta.ifBlank { "Explore Games" },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF111827)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF111827),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CatalogTabScreen(
    tab: ZenoTab,
    apps: List<StoreApp>,
    adminCategories: List<StoreCategory>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onOpenApp: (StoreApp) -> Unit
) {
    val tokens = ZenoTheme.tokens
    var selectedCategory by remember(tab) { mutableStateOf("All") }

    val availableCategories = remember(tab, adminCategories) {
        when (tab) {
            ZenoTab.GAMES -> {
                val custom = adminCategories.filter { it.isGame }.map { it.name }
                listOf("All") + (custom.ifEmpty { DEFAULT_GAME_CATEGORIES })
            }
            ZenoTab.APPS -> {
                val custom = adminCategories.filter { !it.isGame }.map { it.name }
                listOf("All") + (custom.ifEmpty { DEFAULT_APP_CATEGORIES })
            }
            else -> listOf("All")
        }
    }

    val filtered = remember(tab, apps, selectedCategory, searchQuery) {
        apps.filter { app ->
            val matchesTab = when (tab) {
                ZenoTab.GAMES -> app.isGame
                ZenoTab.APPS -> !app.isGame
                ZenoTab.OFFERS -> app.featuredOffer
                ZenoTab.HOME, ZenoTab.CHAT -> true
            }
            val matchesCat = selectedCategory == "All" || app.category.equals(selectedCategory, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                app.name.contains(searchQuery, true) ||
                app.developerName.contains(searchQuery, true) ||
                app.category.contains(searchQuery, true)
            matchesTab && matchesCat && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ZenoSearchBar(query = searchQuery, onQueryChange = onSearchChange)
        }

        if (tab == ZenoTab.GAMES || tab == ZenoTab.APPS) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableCategories.forEach { cat ->
                        val active = cat == selectedCategory
                        FilterChip(
                            selected = active,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tokens.greenSoft,
                                selectedLabelColor = tokens.green
                            )
                        )
                    }
                }
            }
        }

        if (tab == ZenoTab.OFFERS) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.greenSoft,
                    border = BorderStroke(1.dp, tokens.green.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalOffer,
                            contentDescription = null,
                            tint = tokens.green,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = "Exclusive Store Offers",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Special deals curated by the ZENO STORE administrator.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                ZenoEmptyStateCard(
                    title = "No apps available yet",
                    subtitle = when (tab) {
                        ZenoTab.GAMES -> "No published games match this category yet."
                        ZenoTab.APPS -> "No published apps match this category yet."
                        ZenoTab.OFFERS -> "No active featured offers yet."
                        else -> "Apps will appear here once approved and published."
                    }
                )
            }
        } else {
            itemsIndexed(filtered, key = { _, it -> it.id }) { index, app ->
                AppChartRow(rank = index + 1, app = app, onClick = { onOpenApp(app) })
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailingTint: Color = ZenoTheme.tokens.amber,
    onSeeMore: (() -> Unit)?
) {
    val tokens = ZenoTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = trailingTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (onSeeMore != null) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSeeMore)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "See more",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.green
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = tokens.green,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AppSquareCard(app: StoreApp, onClick: () -> Unit) {
    val tokens = ZenoTheme.tokens
    Column(
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        ZenoAppIcon(
            name = app.name,
            iconBase64 = app.iconBase64,
            size = 86.dp,
            cornerRadius = 18.dp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = app.name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = tokens.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        ZenoRatingInline(app = app)
    }
}

@Composable
fun AppChartRow(rank: Int?, app: StoreApp, onClick: () -> Unit) {
    val tokens = ZenoTheme.tokens
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = tokens.bg,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (rank != null) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textSecondary,
                    modifier = Modifier.width(24.dp)
                )
            }
            ZenoAppIcon(name = app.name, iconBase64 = app.iconBase64, size = 56.dp, cornerRadius = 14.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.category} • ${app.developerName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZenoRatingInline(app)
                    Text(
                        text = MediaAndApkHelper.formatBytes(app.sizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                    if (app.downloadsCount > 0L) {
                        Text(
                            text = "${app.downloadsCount} downloads",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                }
                if (app.featuredOffer && app.offerText.isNotBlank()) {
                    Text(
                        text = app.offerText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.green
                    )
                }
            }
        }
    }
}
