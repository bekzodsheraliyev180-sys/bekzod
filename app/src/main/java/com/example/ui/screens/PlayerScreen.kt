package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.export.HtmlExportEngine
import com.example.export.ImageCompressor
import com.example.model.MakerProject
import com.example.model.ProjectType
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ProjectCoverBox
import com.example.ui.components.formatNumberSpaces
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    project: MakerProject,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("player_back_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = project.projectType.labelUz,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                actions = {
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("player_share_btn")
                    ) {
                        Icon(
                            Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.cd_share),
                            tint = project.theme.primary
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            ProjectPlayerContent(
                project = project,
                onShare = onShare,
                onShowMessage = onShowMessage,
                isPreview = false,
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }
    }
}

@Composable
fun ProjectPlayerContent(
    project: MakerProject,
    onShare: (() -> Unit)?,
    onShowMessage: (String) -> Unit,
    isPreview: Boolean,
    modifier: Modifier = Modifier
) {
    if (project.projectType == ProjectType.QUIZ) {
        QuizPlayerContent(
            project = project,
            onShare = onShare,
            isPreview = isPreview,
            modifier = modifier
        )
    } else {
        ShopPlayerContent(
            project = project,
            onShowMessage = onShowMessage,
            modifier = modifier
        )
    }
}

@Composable
private fun ProjectHeroHeader(project: MakerProject) {
    val theme = project.theme
    val coverBitmap = remember(project.coverImageData) {
        ImageCompressor.decodeDataUri(project.coverImageData)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = RoundedCornerShape(999.dp), color = theme.soft) {
                Text(
                    text = if (project.projectType == ProjectType.QUIZ) {
                        "Viktorina • ${project.quizQuestions.size} ta savol"
                    } else {
                        "Mini do'kon • ${project.shopProducts.size} ta mahsulot"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_cover_image),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                ProjectCoverBox(project = project, size = 76.dp)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = project.title.ifBlank { "Nomsiz loyiha" },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (project.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            if (project.authorName.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Muallif: ${project.authorName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuizPlayerContent(
    project: MakerProject,
    onShare: (() -> Unit)?,
    isPreview: Boolean,
    modifier: Modifier = Modifier
) {
    val theme = project.theme
    var stage by remember(project) { mutableStateOf("START") } // START, PLAY, RESULT
    var questionIndex by remember(project) { mutableIntStateOf(0) }
    var pickedOption by remember(project) { mutableStateOf<Int?>(null) }
    var correctCount by remember(project) { mutableIntStateOf(0) }
    var score by remember(project) { mutableIntStateOf(0) }
    var remainingSec by remember(project) { mutableIntStateOf(project.quizTimerSeconds.toInt()) }
    var sessionSeed by remember(project) { mutableIntStateOf(0) }

    val orderedQuestions = remember(project, sessionSeed) {
        val valid = project.quizQuestions.filter {
            it.prompt.isNotBlank() && it.options.count { opt -> opt.isNotBlank() } >= 2
        }
        if (project.quizShuffle && sessionSeed > 0) valid.shuffled() else valid
    }

    LaunchedEffect(stage, questionIndex, pickedOption, project.quizTimerSeconds) {
        if (stage == "PLAY" && pickedOption == null && project.quizTimerSeconds > 0L) {
            remainingSec = project.quizTimerSeconds.toInt()
            while (remainingSec > 0 && pickedOption == null) {
                delay(1000L)
                remainingSec -= 1
            }
            if (remainingSec <= 0 && pickedOption == null) {
                pickedOption = -1 // Time up
            }
        }
    }

    fun startQuiz() {
        sessionSeed += 1
        questionIndex = 0
        pickedOption = null
        correctCount = 0
        score = 0
        remainingSec = project.quizTimerSeconds.toInt()
        stage = "PLAY"
    }

    if (orderedQuestions.isEmpty()) {
        Box(modifier = modifier.padding(20.dp)) {
            EmptyStateBox(
                emoji = "📝",
                title = "Savollar hali yo'q",
                subtitle = "Kamida bitta savol va ikkita javob variantini qo'shing."
            )
        }
        return
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = { fadeIn(spring()) togetherWith fadeOut(spring()) },
        label = "quiz_stage",
        modifier = modifier.fillMaxSize()
    ) { currentStage ->
        when (currentStage) {
            "START" -> {
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item { ProjectHeroHeader(project = project) }
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = buildString {
                                        append("Har bir to'g'ri javob: ${project.quizPointsPerCorrect} ball")
                                        append(" • ")
                                        if (project.quizTimerSeconds > 0L) {
                                            append("Taymer: ${project.quizTimerSeconds} soniya")
                                        } else {
                                            append("Vaqt cheklovsiz")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = ::startQuiz,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = theme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("start_quiz_btn")
                                ) {
                                    Text("O'yinni boshlash", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            "PLAY" -> {
                val q = orderedQuestions.getOrNull(questionIndex)
                if (q == null) {
                    stage = "RESULT"
                    return@AnimatedContent
                }
                val validOptions = q.options.filter { it.isNotBlank() }
                val progress = (questionIndex + 1).toFloat() / orderedQuestions.size.toFloat()

                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = theme.primary,
                                    trackColor = theme.soft,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${questionIndex + 1} / ${orderedQuestions.size}-savol",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (project.quizTimerSeconds > 0L) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (remainingSec <= 5) RoseContainer else theme.soft
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Timer,
                                                    contentDescription = null,
                                                    tint = if (remainingSec <= 5) RoseError else theme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "${remainingSec}s",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (remainingSec <= 5) RoseError else theme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = q.prompt,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(18.dp))

                                validOptions.forEachIndexed { idx, optText ->
                                    val isAnswered = pickedOption != null
                                    val isCorrectOpt = idx == q.correctIndex.coerceIn(0, validOptions.lastIndex)
                                    val isPickedWrong = pickedOption == idx && !isCorrectOpt

                                    val bg = when {
                                        isAnswered && isCorrectOpt -> SuccessContainer
                                        isAnswered && isPickedWrong -> RoseContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                    val border = when {
                                        isAnswered && isCorrectOpt -> SuccessGreen
                                        isAnswered && isPickedWrong -> RoseError
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                    val textColor = when {
                                        isAnswered && isCorrectOpt -> Color(0xFF14532D)
                                        isAnswered && isPickedWrong -> Color(0xFF7F1D1D)
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }

                                    Surface(
                                        onClick = {
                                            if (pickedOption == null) {
                                                pickedOption = idx
                                                if (isCorrectOpt) {
                                                    correctCount += 1
                                                    score += project.quizPointsPerCorrect.toInt()
                                                }
                                            }
                                        },
                                        enabled = !isAnswered,
                                        shape = RoundedCornerShape(14.dp),
                                        color = bg,
                                        border = BorderStroke(1.5.dp, border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp)
                                            .testTag("quiz_option_$idx")
                                    ) {
                                        Text(
                                            text = optText,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = textColor,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                        )
                                    }
                                }

                                if (pickedOption != null) {
                                    if (q.explanation.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = theme.soft,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = q.explanation,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            if (questionIndex + 1 < orderedQuestions.size) {
                                                questionIndex += 1
                                                pickedOption = null
                                            } else {
                                                stage = "RESULT"
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("quiz_next_btn")
                                    ) {
                                        Text(
                                            if (questionIndex + 1 < orderedQuestions.size) "Keyingi savol"
                                            else "Natijani ko'rish"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "RESULT" -> {
                val pct = ((correctCount.toFloat() / orderedQuestions.size.coerceAtLeast(1)) * 100).toInt()
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(theme.soft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = if (pct >= 70) "🏆" else "👏", fontSize = 36.sp)
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "$score ball",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = theme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "$correctCount / ${orderedQuestions.size} to'g'ri ($pct%)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(22.dp))
                                Button(
                                    onClick = ::startQuiz,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = theme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("quiz_replay_btn")
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Qayta o'ynash")
                                }
                                if (!isPreview && onShare != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = onShare,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Do'stlarga ulashish")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopPlayerContent(
    project: MakerProject,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val theme = project.theme
    val cart = remember(project) { mutableStateMapOf<Int, Int>() }
    var showOrderDialog by remember { mutableStateOf(false) }

    val products = project.shopProducts.filter { it.name.isNotBlank() }
    val totalCount = cart.values.sum()
    val totalSum = products.mapIndexed { idx, p ->
        (cart[idx] ?: 0) * p.price
    }.sum()

    fun buildOrderText(): String = buildString {
        append("Assalomu alaykum! Buyurtmam (")
        append(project.title)
        append("):\n")
        products.forEachIndexed { idx, p ->
            val qty = cart[idx] ?: 0
            if (qty > 0) {
                append("• ${p.name} × $qty = ${formatNumberSpaces(p.price * qty)} ${project.shopCurrency}\n")
            }
        }
        append("Jami: ${formatNumberSpaces(totalSum)} ${project.shopCurrency}")
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = if (totalCount > 0) 130.dp else 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ProjectHeroHeader(project = project) }

            if (products.isEmpty()) {
                item {
                    EmptyStateBox(
                        emoji = "🛍️",
                        title = "Mahsulotlar hali yo'q",
                        subtitle = "Do'koningizga kamida bitta mahsulot qo'shing."
                    )
                }
            } else {
                itemsIndexed(products) { idx, product ->
                    val qty = cart[idx] ?: 0
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(theme.soft),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = product.emoji.ifBlank { "📦" }, fontSize = 26.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (product.description.isNotBlank()) {
                                    Text(
                                        text = product.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${formatNumberSpaces(product.price)} ${project.shopCurrency}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = theme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable(enabled = qty > 0) {
                                            if (qty > 0) cart[idx] = qty - 1
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Remove,
                                        contentDescription = "Kamaytirish",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "$qty",
                                    style = MaterialTheme.typography.titleSmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(24.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(theme.soft)
                                        .clickable { cart[idx] = qty + 1 },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Add,
                                        contentDescription = "Qo'shish",
                                        tint = theme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (totalCount > 0) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, theme.primary),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Savatcha: $totalCount dona",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${formatNumberSpaces(totalSum)} ${project.shopCurrency}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showOrderDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("shop_checkout_btn")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(project.shopButtonLabel.ifBlank { "Buyurtma berish" })
                    }
                }
            }
        }
    }

    if (showOrderDialog) {
        val orderText = buildOrderText()
        val handle = project.shopContact.trim().removePrefix("@")
        val hasValidTelegram = handle.matches(Regex("^[a-zA-Z0-9_]{3,}$"))

        AlertDialog(
            onDismissRequest = { showOrderDialog = false },
            icon = {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = theme.primary)
            },
            title = { Text("Buyurtma tayyor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = orderText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    if (project.shopContact.isNotBlank()) {
                        Text(
                            text = "Aloqa: ${project.shopContact}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        HtmlExportEngine.copyText(context, "Buyurtma", orderText)
                        if (hasValidTelegram) {
                            val encoded = URLEncoder.encode(orderText, "UTF-8")
                            val tgIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://t.me/$handle?text=$encoded")
                            )
                            try {
                                context.startActivity(tgIntent)
                            } catch (_: Exception) {
                                onShowMessage("Buyurtma matni nusxalandi!")
                            }
                        } else {
                            onShowMessage("Buyurtma matni nusxalandi!")
                        }
                        showOrderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
                ) {
                    Icon(
                        if (hasValidTelegram) Icons.Rounded.Send else Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasValidTelegram) "Telegramda ochish" else "Nusxalash")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOrderDialog = false }) {
                    Text("Yopish")
                }
            }
        )
    }
}
