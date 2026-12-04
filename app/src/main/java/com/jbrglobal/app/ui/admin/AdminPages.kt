package com.jbrglobal.app.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.data.CustomPage
import com.jbrglobal.app.data.PageRepository
import com.jbrglobal.app.data.PageSection
import com.jbrglobal.app.data.SectionType
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.FilterChipJbr
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.JbrTextField
import com.jbrglobal.app.ui.components.LoadingBox
import com.jbrglobal.app.ui.components.ProductImage
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminPagesViewModel : ViewModel() {
    private val pages = ServiceLocator.pages
    private val _pages = MutableStateFlow<List<CustomPage>?>(null)
    val allPages = _pages.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _installing = MutableStateFlow(false)
    val installing = _installing.asStateFlow()

    init {
        viewModelScope.launch { runCatching { pages.allPages().collect { _pages.value = it } } }
    }

    fun togglePublish(page: CustomPage) {
        viewModelScope.launch {
            runCatching { pages.savePage(page.copy(published = !page.published), page.slug) }
                .onFailure { _message.value = it.message }
        }
    }

    fun delete(slug: String) {
        viewModelScope.launch {
            runCatching { pages.deletePage(slug) }
                .onSuccess { _message.value = "Page deleted" }
                .onFailure { _message.value = it.message }
        }
    }

    fun installPolicies() {
        viewModelScope.launch {
            _installing.value = true
            runCatching { pages.installDefaultPolicies() }
                .onSuccess { created -> _message.value = if (created == 0) "All 6 policy pages already exist" else "$created policy pages created" }
                .onFailure { _message.value = it.message }
            _installing.value = false
        }
    }
}

@Composable
fun AdminPagesScreen(onBack: () -> Unit, onEditPage: (String?) -> Unit) {
    val vm: AdminPagesViewModel = viewModel(factory = vmFactory { AdminPagesViewModel() })
    val pages by vm.allPages.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val installing by vm.installing.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<CustomPage?>(null) }

    Scaffold(
        containerColor = JbrColors.Background,
        topBar = { AdminTopBar("Pages", onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEditPage(null) },
                containerColor = JbrColors.Orange,
                contentColor = Color.White,
            ) { Icon(Icons.Filled.Add, contentDescription = "New page") }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Unlimited custom pages. Published pages appear in the app and work with deep links.",
                    fontSize = 11.sp,
                    color = JbrColors.Muted,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(Modifier.padding(horizontal = 16.dp)) {
                JbrButton(
                    "Install 6 policy pages",
                    onClick = { vm.installPolicies() },
                    style = JbrButtonStyle.Secondary,
                    loading = installing,
                )
            }
            if (message != null) {
                Text(message.orEmpty(), fontSize = 12.sp, color = JbrColors.Olive, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            }

            when {
                pages == null -> LoadingBox("Loading pages")
                pages.orEmpty().isEmpty() -> EmptyState(
                    title = "No pages yet",
                    message = "Create a page or install the six standard policy pages.",
                    icon = Icons.Filled.Article,
                )
                else -> LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                    items(pages.orEmpty(), key = { it.id }) { page ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp))
                                .background(Color.White).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(page.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                                Text(
                                    "/${page.slug}${if (page.isPolicy) "  \u00B7  policy" else ""}${if (page.showInFooter) "  \u00B7  in footer" else ""}",
                                    fontSize = 10.sp,
                                    color = JbrColors.Muted,
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Switch(
                                    checked = page.published,
                                    onCheckedChange = { vm.togglePublish(page) },
                                    modifier = Modifier.height(22.dp),
                                )
                                Text(if (page.published) "Live" else "Draft", fontSize = 9.sp, color = JbrColors.Muted)
                            }
                            IconButton(onClick = { onEditPage(page.slug) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = JbrColors.Navy, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { deleteTarget = page }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = JbrColors.Danger, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete page?", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text("${deleteTarget?.title} and its link /${deleteTarget?.slug} will stop working.", fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = { deleteTarget?.let { vm.delete(it.slug) }; deleteTarget = null }) {
                    Text("Delete", color = JbrColors.Danger)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = JbrColors.Muted) } },
        )
    }
}

class AdminPageEditorViewModel(private val originalSlug: String?) : ViewModel() {
    private val pages = ServiceLocator.pages
    private val storage = ServiceLocator.storage
    private val _page = MutableStateFlow<CustomPage?>(null)
    val page = _page.asStateFlow()
    private val _saved = MutableStateFlow(false)
    val saved = _saved.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    init {
        if (originalSlug != null) {
            viewModelScope.launch {
                runCatching { pages.page(originalSlug).collect { if (it != null) _page.value = it } }
            }
        }
    }

    fun uploadImage(context: android.content.Context, uri: android.net.Uri, onUploaded: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { storage.uploadImage(context, uri, "pages") }
                .onSuccess(onUploaded)
                .onFailure { _message.value = it.message }
        }
    }

    fun save(page: CustomPage) {
        if (page.title.isBlank()) { _message.value = "Enter a page title"; return }
        viewModelScope.launch {
            runCatching { pages.savePage(page, originalSlug.orEmpty()) }
                .onSuccess { _saved.value = true }
                .onFailure { _message.value = it.message ?: "Could not save page" }
        }
    }

    fun clearMessage() { _message.value = null }
}

@Composable
fun AdminPageEditorScreen(slug: String?, onBack: () -> Unit) {
    val vm: AdminPageEditorViewModel = viewModel(
        key = "page_editor_${slug ?: "new"}",
        factory = vmFactory { AdminPageEditorViewModel(slug) },
    )
    val loadedPage by vm.page.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var title by remember { mutableStateOf("") }
    var pageSlug by remember { mutableStateOf(slug.orEmpty()) }
    var subtitle by remember { mutableStateOf("") }
    var published by remember { mutableStateOf(true) }
    var isPolicy by remember { mutableStateOf(false) }
    var showInFooter by remember { mutableStateOf(true) }
    var order by remember { mutableStateOf("0") }
    var sections by remember { mutableStateOf<List<PageSection>>(emptyList()) }
    var loaded by remember { mutableStateOf(slug == null) }
    var editingSection by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(loadedPage) {
        val page = loadedPage
        if (page != null && !loaded) {
            title = page.title
            pageSlug = page.slug
            subtitle = page.subtitle
            published = page.published
            isPolicy = page.isPolicy
            showInFooter = page.showInFooter
            order = "${page.order}"
            sections = page.sections
            loaded = true
        }
    }

    LaunchedEffect(saved) { if (saved) onBack() }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            vm.uploadImage(context, uri) { url ->
                val index = editingSection
                if (index != null && index in sections.indices) {
                    sections = sections.toMutableList().also {
                        it[index] = it[index].copy(imageUrl = url)
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        AdminTopBar(if (slug == null) "New page" else "Edit page", onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            JbrTextField("Page title", title, {
                title = it
                if (slug == null && pageSlug.isBlank()) pageSlug = PageRepository.slugify(it)
            })
            Spacer(Modifier.height(8.dp))
            JbrTextField(
                "Page URL slug",
                pageSlug,
                { pageSlug = PageRepository.slugify(it) },
                placeholder = "privacy-policy",
                prefix = "/",
            )
            Text(
                "Share link: https://${com.jbrglobal.app.BuildConfig.DEEP_LINK_HOST}/${pageSlug.ifBlank { "your-page" }}",
                fontSize = 10.sp,
                color = JbrColors.Muted,
            )
            Spacer(Modifier.height(8.dp))
            JbrTextField("Subtitle (optional)", subtitle, { subtitle = it })
            Spacer(Modifier.height(8.dp))
            JbrTextField("Display order", order, { order = it.filter { c -> c.isDigit() } }, keyboardType = KeyboardType.Number)

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = published, onCheckedChange = { published = it })
                Spacer(Modifier.width(8.dp))
                Text("Published", fontSize = 12.sp, color = JbrColors.Navy)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = isPolicy, onCheckedChange = { isPolicy = it })
                Spacer(Modifier.width(8.dp))
                Text("Policy page", fontSize = 12.sp, color = JbrColors.Navy)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = showInFooter, onCheckedChange = { showInFooter = it })
                Spacer(Modifier.width(8.dp))
                Text("Show in footer", fontSize = 12.sp, color = JbrColors.Navy)
            }

            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Content sections", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                JbrButton(
                    "Add section",
                    onClick = {
                        sections = sections + PageSection(SectionType.TEXT, "", "")
                        editingSection = sections.lastIndex
                    },
                    style = JbrButtonStyle.Secondary,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(6.dp))

            sections.forEachIndexed { index, section ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(10.dp))
                        .background(Color.White).clickable { editingSection = index }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${index + 1}. ${section.type.uppercase()}${if (section.title.isNotBlank()) " - ${section.title}" else ""}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = JbrColors.Navy,
                            maxLines = 1,
                        )
                        Text(
                            section.body.take(60).ifBlank { section.imageUrl.take(40) },
                            fontSize = 10.sp,
                            color = JbrColors.Muted,
                            maxLines = 1,
                        )
                    }
                    IconButton(onClick = {
                        if (index > 0) {
                            sections = sections.toMutableList().also {
                                val item = it.removeAt(index)
                                it.add(index - 1, item)
                            }
                        }
                    }) { Text("\u2191", fontSize = 14.sp, color = JbrColors.Muted) }
                    IconButton(onClick = {
                        if (index < sections.lastIndex) {
                            sections = sections.toMutableList().also {
                                val item = it.removeAt(index)
                                it.add(index + 1, item)
                            }
                        }
                    }) { Text("\u2193", fontSize = 14.sp, color = JbrColors.Muted) }
                    IconButton(onClick = { sections = sections.toMutableList().also { it.removeAt(index) } }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = JbrColors.Danger, modifier = Modifier.size(15.dp))
                    }
                }
            }

            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message.orEmpty(), fontSize = 12.sp, color = JbrColors.Danger)
            }

            Spacer(Modifier.height(14.dp))
            JbrButton(
                if (slug == null) "Publish page" else "Save page",
                onClick = {
                    vm.save(
                        CustomPage(
                            id = slug.orEmpty(),
                            slug = pageSlug,
                            title = title.trim(),
                            subtitle = subtitle.trim(),
                            sections = sections,
                            published = published,
                            isPolicy = isPolicy,
                            showInFooter = showInFooter,
                            order = order.toIntOrNull() ?: 0,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            JbrButton("Cancel", onClick = onBack, modifier = Modifier.fillMaxWidth(), style = JbrButtonStyle.Secondary)
            Spacer(Modifier.height(24.dp))
        }
    }

    val sectionIndex = editingSection
    if (sectionIndex != null && sectionIndex in sections.indices) {
        val section = sections[sectionIndex]
        var type by remember(sectionIndex) { mutableStateOf(section.type) }
        var sectionTitle by remember(sectionIndex) { mutableStateOf(section.title) }
        var body by remember(sectionIndex) { mutableStateOf(section.body) }
        var imageUrl by remember(sectionIndex) { mutableStateOf(section.imageUrl) }

        AlertDialog(
            onDismissRequest = { editingSection = null },
            title = { Text("Section ${sectionIndex + 1}", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(SectionType.TEXT, SectionType.HEADING, SectionType.BULLETS, SectionType.IMAGE).forEach { option ->
                            FilterChipJbr(
                                option.replaceFirstChar { it.uppercase() },
                                type == option,
                            ) { type = option }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (type != SectionType.IMAGE) {
                        JbrTextField("Section title (optional)", sectionTitle, { sectionTitle = it })
                        Spacer(Modifier.height(8.dp))
                        JbrTextField(
                            if (type == SectionType.BULLETS) "One bullet per line" else "Text",
                            body,
                            { body = it },
                            singleLine = false,
                            minLines = 4,
                        )
                    } else {
                        JbrButton(
                            "Upload image",
                            onClick = {
                                editingSection = sectionIndex
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            style = JbrButtonStyle.Secondary,
                        )
                        if (imageUrl.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            ProductImage(
                                url = imageUrl,
                                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    sections = sections.toMutableList().also {
                        it[sectionIndex] = PageSection(type, sectionTitle, body, imageUrl)
                    }
                    editingSection = null
                }) { Text("Done", color = JbrColors.Orange) }
            },
            dismissButton = { TextButton(onClick = { editingSection = null }) { Text("Cancel", color = JbrColors.Muted) } },
        )
    }
}
