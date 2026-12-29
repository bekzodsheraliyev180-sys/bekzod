package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.export.ImageCompressor
import com.example.model.MakerProject
import com.example.model.ProjectType
import com.example.model.QuizQuestion
import com.example.model.ShopProduct
import com.example.model.StarterTemplates
import com.example.model.ThemeKey
import com.example.ui.components.EmojiPickerRow
import com.example.ui.components.ThemeColorPicker
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioEditorScreen(
    draft: MakerProject,
    isSaving: Boolean,
    onBack: () -> Unit,
    onPublish: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onThemeChange: (ThemeKey) -> Unit,
    onEmojiChange: (String) -> Unit,
    onCoverImageChange: (String?) -> Unit,
    onPublicChange: (Boolean) -> Unit,
    onQuizTimerChange: (Long) -> Unit,
    onQuizShuffleChange: (Boolean) -> Unit,
    onQuizPointsChange: (Long) -> Unit,
    onAddQuizQuestion: () -> Unit,
    onUpdateQuizQuestion: (Int, QuizQuestion) -> Unit,
    onRemoveQuizQuestion: (Int) -> Unit,
    onShopCurrencyChange: (String) -> Unit,
    onShopContactChange: (String) -> Unit,
    onShopButtonLabelChange: (String) -> Unit,
    onAddShopProduct: () -> Unit,
    onUpdateShopProduct: (Int, ShopProduct) -> Unit,
    onRemoveShopProduct: (Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    val theme = draft.theme

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = ImageCompressor.uriToDataUri(context, uri)
                if (compressed != null) {
                    onCoverImageChange(compressed)
                    onShowMessage("Rasm yuklandi!")
                } else {
                    onShowMessage("Rasmni qayta ishlab bo'lmadi.")
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("studio_back_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = draft.projectType.labelUz,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Kod: ${draft.shareCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = onPublish,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .testTag("publish_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                Icons.Outlined.RocketLaunch,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nashr qilish")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Tarkib") },
                    icon = { Icon(Icons.Outlined.ViewList, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("studio_tab_content")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Dizayn") },
                    icon = { Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("studio_tab_design")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Sinov") },
                    icon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("studio_tab_preview")
                )
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(spring()) togetherWith fadeOut(spring()) },
                label = "studio_tab",
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
            ) { tab ->
                when (tab) {
                    0 -> ContentEditorTab(
                        draft = draft,
                        onTitleChange = onTitleChange,
                        onDescriptionChange = onDescriptionChange,
                        onAddQuizQuestion = onAddQuizQuestion,
                        onUpdateQuizQuestion = onUpdateQuizQuestion,
                        onRemoveQuizQuestion = onRemoveQuizQuestion,
                        onShopContactChange = onShopContactChange,
                        onAddShopProduct = onAddShopProduct,
                        onUpdateShopProduct = onUpdateShopProduct,
                        onRemoveShopProduct = onRemoveShopProduct
                    )
                    1 -> DesignAndRulesTab(
                        draft = draft,
                        onThemeChange = onThemeChange,
                        onEmojiChange = onEmojiChange,
                        onPickImage = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearImage = { onCoverImageChange(null) },
                        onPublicChange = onPublicChange,
                        onQuizTimerChange = onQuizTimerChange,
                        onQuizShuffleChange = onQuizShuffleChange,
                        onQuizPointsChange = onQuizPointsChange,
                        onShopCurrencyChange = onShopCurrencyChange,
                        onShopButtonLabelChange = onShopButtonLabelChange
                    )
                    else -> ProjectPlayerContent(
                        project = draft,
                        onShare = null,
                        onShowMessage = onShowMessage,
                        isPreview = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun ContentEditorTab(
    draft: MakerProject,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onAddQuizQuestion: () -> Unit,
    onUpdateQuizQuestion: (Int, QuizQuestion) -> Unit,
    onRemoveQuizQuestion: (Int) -> Unit,
    onShopContactChange: (String) -> Unit,
    onAddShopProduct: () -> Unit,
    onUpdateShopProduct: (Int, ShopProduct) -> Unit,
    onRemoveShopProduct: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Asosiy ma'lumotlar", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = onTitleChange,
                        label = { Text("Loyiha nomi") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_title_input")
                    )
                    OutlinedTextField(
                        value = draft.description,
                        onValueChange = onDescriptionChange,
                        label = { Text("Qisqa tavsif") },
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (draft.projectType == ProjectType.SHOP) {
                        OutlinedTextField(
                            value = draft.shopContact,
                            onValueChange = onShopContactChange,
                            label = { Text("Telegram aloqa (@username)") },
                            placeholder = { Text("@mening_dokonim") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (draft.projectType == ProjectType.QUIZ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Savollar (${draft.quizQuestions.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(
                        onClick = onAddQuizQuestion,
                        enabled = draft.quizQuestions.size < 30,
                        modifier = Modifier.testTag("add_question_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Savol qo'shish")
                    }
                }
            }

            itemsIndexed(draft.quizQuestions) { index, q ->
                QuizQuestionEditorCard(
                    index = index,
                    question = q,
                    canDelete = draft.quizQuestions.size > 1,
                    accentColor = draft.theme.primary,
                    onUpdate = { onUpdateQuizQuestion(index, it) },
                    onDelete = { onRemoveQuizQuestion(index) }
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mahsulotlar (${draft.shopProducts.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(
                        onClick = onAddShopProduct,
                        enabled = draft.shopProducts.size < 40,
                        modifier = Modifier.testTag("add_product_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mahsulot qo'shish")
                    }
                }
            }

            itemsIndexed(draft.shopProducts) { index, product ->
                ShopProductEditorCard(
                    index = index,
                    product = product,
                    currency = draft.shopCurrency,
                    canDelete = draft.shopProducts.size > 1,
                    accentSoft = draft.theme.soft,
                    accentPrimary = draft.theme.primary,
                    onUpdate = { onUpdateShopProduct(index, it) },
                    onDelete = { onRemoveShopProduct(index) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun QuizQuestionEditorCard(
    index: Int,
    question: QuizQuestion,
    canDelete: Boolean,
    accentColor: Color,
    onUpdate: (QuizQuestion) -> Unit,
    onDelete: () -> Unit
) {
    val opts = if (question.options.size < 4) {
        question.options + List(4 - question.options.size) { "" }
    } else {
        question.options.take(4)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${index + 1}-savol",
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor
                )
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = question.prompt,
                onValueChange = { onUpdate(question.copy(prompt = it.take(240))) },
                label = { Text("Savol matni") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "To'g'ri javob yonidagi doirani belgilang:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            opts.forEachIndexed { optIdx, text ->
                val isCorrect = question.correctIndex == optIdx
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = { onUpdate(question.copy(options = opts, correctIndex = optIdx)) }
                    ) {
                        Icon(
                            imageVector = if (isCorrect) Icons.Outlined.CheckCircle
                            else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = "To'g'ri javob",
                            tint = if (isCorrect) accentColor else MaterialTheme.colorScheme.outline
                        )
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { newVal ->
                            val next = opts.toMutableList().also { it[optIdx] = newVal.take(120) }
                            onUpdate(question.copy(options = next))
                        },
                        placeholder = { Text("Variant ${optIdx + 1}") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = question.explanation,
                onValueChange = { onUpdate(question.copy(explanation = it.take(240))) },
                label = { Text("Izoh (ixtiyoriy)") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ShopProductEditorCard(
    index: Int,
    product: ShopProduct,
    currency: String,
    canDelete: Boolean,
    accentSoft: Color,
    accentPrimary: Color,
    onUpdate: (ShopProduct) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${index + 1}-mahsulot",
                    style = MaterialTheme.typography.titleSmall,
                    color = accentPrimary
                )
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            EmojiPickerRow(
                emojis = StarterTemplates.PRODUCT_EMOJIS,
                selected = product.emoji,
                accentSoft = accentSoft,
                accentPrimary = accentPrimary,
                onSelect = { onUpdate(product.copy(emoji = it)) }
            )

            OutlinedTextField(
                value = product.name,
                onValueChange = { onUpdate(product.copy(name = it.take(100))) },
                label = { Text("Mahsulot nomi") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = if (product.price > 0L) product.price.toString() else "",
                onValueChange = { raw ->
                    val parsed = raw.filter { it.isDigit() }.take(10).toLongOrNull() ?: 0L
                    onUpdate(product.copy(price = parsed))
                },
                label = { Text("Narxi ($currency)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = product.description,
                onValueChange = { onUpdate(product.copy(description = it.take(240))) },
                label = { Text("Qisqa izoh") },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DesignAndRulesTab(
    draft: MakerProject,
    onThemeChange: (ThemeKey) -> Unit,
    onEmojiChange: (String) -> Unit,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onPublicChange: (Boolean) -> Unit,
    onQuizTimerChange: (Long) -> Unit,
    onQuizShuffleChange: (Boolean) -> Unit,
    onQuizPointsChange: (Long) -> Unit,
    onShopCurrencyChange: (String) -> Unit,
    onShopButtonLabelChange: (String) -> Unit
) {
    val coverBitmap = remember(draft.coverImageData) {
        ImageCompressor.decodeDataUri(draft.coverImageData)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cover Image & Emoji Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Muqova rasmi yoki belgi", style = MaterialTheme.typography.titleMedium)

                    if (coverBitmap != null) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                bitmap = coverBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_cover_image),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable { onClearImage() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Rasmni olib tashlash",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onPickImage,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_cover_image_btn")
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (coverBitmap != null) "Boshqa rasm tanlash" else "Galereyadan rasm tanlash")
                    }

                    EmojiPickerRow(
                        emojis = if (draft.projectType == ProjectType.QUIZ)
                            StarterTemplates.QUIZ_EMOJIS else StarterTemplates.SHOP_EMOJIS,
                        selected = if (draft.coverImageData.isNullOrBlank()) draft.coverEmoji else "",
                        accentSoft = draft.theme.soft,
                        accentPrimary = draft.theme.primary,
                        onSelect = onEmojiChange
                    )
                }
            }
        }

        // Theme color card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Rang mavzusi", style = MaterialTheme.typography.titleMedium)
                    ThemeColorPicker(
                        selected = draft.theme,
                        onSelect = onThemeChange
                    )
                }
            }
        }

        // Rules Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Qoidalar va sozlamalar", style = MaterialTheme.typography.titleMedium)

                    if (draft.projectType == ProjectType.QUIZ) {
                        Column {
                            Text(
                                text = if (draft.quizTimerSeconds == 0L)
                                    "Taymer: Cheklovsiz"
                                else
                                    "Taymer: ${draft.quizTimerSeconds} soniya",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = draft.quizTimerSeconds.toFloat(),
                                onValueChange = {
                                    val snapped = (it / 5f).roundToInt() * 5L
                                    onQuizTimerChange(snapped)
                                },
                                valueRange = 0f..60f
                            )
                        }

                        Column {
                            Text(
                                text = "Har bir to'g'ri javob uchun ball: ${draft.quizPointsPerCorrect}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = draft.quizPointsPerCorrect.toFloat(),
                                onValueChange = {
                                    val snapped = (it / 5f).roundToInt().coerceAtLeast(1) * 5L
                                    onQuizPointsChange(snapped)
                                },
                                valueRange = 5f..100f
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Savollarni aralashtirish", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Har safar yangi tartibda chiqadi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = draft.quizShuffle,
                                onCheckedChange = onQuizShuffleChange
                            )
                        }
                    } else {
                        Text("Valyuta", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StarterTemplates.CURRENCIES.forEach { curr ->
                                FilterChip(
                                    selected = draft.shopCurrency == curr,
                                    onClick = { onShopCurrencyChange(curr) },
                                    label = { Text(curr) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = draft.shopButtonLabel,
                            onValueChange = onShopButtonLabelChange,
                            label = { Text("Buyurtma tugmasi matni") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ommaviy nashr (Kashf etish)", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Boshqalar qidirishi va kod bilan ochishi mumkin",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.publicVisible,
                            onCheckedChange = onPublicChange
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
