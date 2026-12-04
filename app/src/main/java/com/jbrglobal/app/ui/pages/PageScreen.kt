package com.jbrglobal.app.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Article
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jbrglobal.app.core.DeepLinks
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.data.CustomPage
import com.jbrglobal.app.data.PageSection
import com.jbrglobal.app.data.SectionType
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.ErrorBox
import com.jbrglobal.app.ui.components.LoadingBox
import com.jbrglobal.app.ui.components.ProductImage
import com.jbrglobal.app.ui.components.ZoomToolbar
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PageViewModel(private val slug: String) : ViewModel() {
    private val pages = ServiceLocator.pages
    private val _page = MutableStateFlow<CustomPage?>(null)
    val page = _page.asStateFlow()
    private val _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { pages.page(slug).collect { _page.value = it; _loading.value = false } }
                .onFailure { _error.value = it.message; _loading.value = false }
        }
    }
}

@Composable
fun PageScreen(
    slug: String,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
) {
    val vm: PageViewModel = viewModel(key = "page_$slug", factory = vmFactory { PageViewModel(slug) })
    val page by vm.page.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var zoom by remember { mutableFloatStateOf(1f) }

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        Row(
            Modifier.fillMaxWidth().background(JbrColors.Navy).padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Text(
                page?.title ?: "Page",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }

        when {
            loading -> LoadingBox("Loading page")
            error != null -> ErrorBox(error!!)
            page == null -> EmptyState(
                title = "Page not found",
                message = "This page has been removed or is not published. (/ $slug)",
                icon = Icons.Filled.Article,
                actionLabel = "Go back",
                onAction = onBack,
            )
            else -> {
                val current = page!!
                Column(Modifier.padding(horizontal = 16.dp)) {
                    ZoomToolbar(
                        zoom = zoom,
                        onZoomIn = { zoom = (zoom + 0.15f).coerceAtMost(2.0f) },
                        onZoomOut = { zoom = (zoom - 0.15f).coerceAtLeast(0.7f) },
                        onReset = { zoom = 1f },
                        onCopy = { DeepLinks.copy(context, DeepLinks.pageUrl(current.slug), "Page link copied") },
                        onShare = { DeepLinks.sharePage(context, current.title, current.slug) },
                    )
                }
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(18.dp)
                    ) {
                        CompositionLocalProvider(
                            LocalDensity provides Density(
                                density = LocalDensity.current.density * zoom,
                                fontScale = 1f,
                            )
                        ) {
                            Text(current.title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy)
                            if (current.subtitle.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(current.subtitle, fontSize = 13.sp, color = JbrColors.Muted, lineHeight = 19.sp)
                            }
                            Spacer(Modifier.height(14.dp))
                            current.sections.forEach { section -> SectionRenderer(section) }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Last updated ${com.jbrglobal.app.core.Fmt.dateTime(current.updatedAt)}",
                                fontSize = 10.sp,
                                color = JbrColors.Muted,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.jbrglobal.app.ui.components.JbrButton(
                            "Copy page link",
                            onClick = { DeepLinks.copy(context, DeepLinks.pageUrl(current.slug), "Page link copied") },
                            modifier = Modifier.weight(1f),
                            style = com.jbrglobal.app.ui.components.JbrButtonStyle.Secondary,
                        )
                        com.jbrglobal.app.ui.components.JbrButton(
                            "Share page",
                            onClick = { DeepLinks.sharePage(context, current.title, current.slug) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun SectionRenderer(section: PageSection) {
    when (section.type) {
        SectionType.HEADING -> {
            Text(
                section.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = JbrColors.Navy,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
        }
        SectionType.BULLETS -> {
            if (section.title.isNotBlank()) {
                Text(
                    section.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = JbrColors.Navy,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                )
            }
            section.body.lines().filter { it.isNotBlank() }.forEach { line ->
                Row(Modifier.padding(vertical = 2.dp)) {
                    Text("\u2022", fontSize = 14.sp, color = JbrColors.Orange, modifier = Modifier.width(14.dp))
                    Text(line, fontSize = 13.sp, lineHeight = 20.sp, color = Color(0xFF3B4353))
                }
            }
        }
        SectionType.IMAGE -> {
            if (section.imageUrl.isNotBlank()) {
                ProductImage(
                    url = section.imageUrl,
                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)),
                    contentDescription = section.title,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        else -> {
            if (section.title.isNotBlank()) {
                Text(
                    section.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = JbrColors.Navy,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                )
            }
            Text(section.body, fontSize = 13.sp, lineHeight = 20.sp, color = Color(0xFF3B4353))
            Spacer(Modifier.height(6.dp))
        }
    }
}

class PageListViewModel : ViewModel() {
    private val pages = ServiceLocator.pages
    private val _pages = MutableStateFlow<List<CustomPage>>(emptyList())
    val pagesFlow = _pages.asStateFlow()

    init {
        viewModelScope.launch { runCatching { pages.publishedPages().collect { _pages.value = it } } }
    }
}

@Composable
fun PageListScreen(onBack: () -> Unit, onOpenPage: (String) -> Unit) {
    val vm: PageListViewModel = viewModel(factory = vmFactory { PageListViewModel() })
    val pages by vm.pagesFlow.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        Row(
            Modifier.fillMaxWidth().background(JbrColors.Navy).padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Text("All pages", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (pages.isEmpty()) {
                EmptyState(
                    title = "No published pages",
                    message = "Pages created in the admin panel appear here.",
                    icon = Icons.Filled.Article,
                )
            } else {
                pages.forEach { page ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(page.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                            Text("/${page.slug}", fontSize = 11.sp, color = JbrColors.Muted)
                        }
                        com.jbrglobal.app.ui.components.JbrButton(
                            "Open",
                            onClick = { onOpenPage(page.slug) },
                            style = com.jbrglobal.app.ui.components.JbrButtonStyle.Secondary,
                        )
                    }
                }
            }
        }
    }
}
