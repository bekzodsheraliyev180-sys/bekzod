package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.MakerProject
import com.example.model.ShareCodeGenerator
import com.example.model.UiState
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ProjectListCard

@Composable
fun HomeScreen(
    userName: String,
    myProjectsState: UiState<List<MakerProject>>,
    isLookingUpCode: Boolean,
    onCreateQuiz: () -> Unit,
    onCreateShop: () -> Unit,
    onLookupCode: (String) -> Unit,
    onOpenProject: (MakerProject) -> Unit,
    onEditProject: (MakerProject) -> Unit,
    onShareProject: (MakerProject) -> Unit,
    onSeeAllMyProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    var codeInput by remember { mutableStateOf("") }
    val firstName = userName.trim().substringBefore(" ").ifBlank { "Ijodkor" }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Salom, $firstName 👋",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Bugun qanday o'yin yoki ilova yasaymiz?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Open by 6-char share code card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Do'stingiz yuborgan kodni ochish",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = ShareCodeGenerator.normalize(it) },
                            placeholder = { Text("Masalan: K7M9P2") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    if (ShareCodeGenerator.isValid(codeInput)) {
                                        onLookupCode(codeInput)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_code_input")
                        )
                        Button(
                            onClick = { onLookupCode(codeInput) },
                            enabled = ShareCodeGenerator.isValid(codeInput) && !isLookingUpCode,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("open_by_code_button")
                        ) {
                            if (isLookingUpCode) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text("Ochish")
                            }
                        }
                    }
                }
            }
        }

        // Templates section header
        item {
            Text(
                text = "Tayyor shablonlar",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Quiz template card
        item {
            TemplateCard(
                title = "Viktorina (Test o'yini)",
                subtitle = "Savollar, taymer, ball va tushuntirishlar bilan qiziqarli viktorina yarating.",
                badge = "Mashhur",
                imageRes = R.drawable.img_template_quiz,
                imageDescription = stringResource(R.string.cd_template_quiz),
                accentColor = MaterialTheme.colorScheme.primary,
                accentSoft = MaterialTheme.colorScheme.primaryContainer,
                testTag = "template_quiz_card",
                onClick = onCreateQuiz
            )
        }

        // Mini Shop template card
        item {
            TemplateCard(
                title = "Mini do'kon sahifasi",
                subtitle = "Mahsulotlar, savatcha va Telegramga tayyor buyurtma matni bilan vitrina yasang.",
                badge = "Yangi",
                imageRes = R.drawable.img_template_shop,
                imageDescription = stringResource(R.string.cd_template_shop),
                accentColor = MaterialTheme.colorScheme.secondary,
                accentSoft = MaterialTheme.colorScheme.secondaryContainer,
                testTag = "template_shop_card",
                onClick = onCreateShop
            )
        }

        // Recent projects section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Oxirgi loyihalaringiz",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = onSeeAllMyProjects,
                    modifier = Modifier.testTag("see_all_projects_btn")
                ) {
                    Text("Hammasi")
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        when (myProjectsState) {
            is UiState.Loading -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(24.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Yuklanmoqda...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStateBox(
                        emoji = "⚠️",
                        title = "Yuklab bo'lmadi",
                        subtitle = myProjectsState.message
                    )
                }
            }
            is UiState.Success -> {
                val recent = myProjectsState.data.take(3)
                if (recent.isEmpty()) {
                    item {
                        EmptyStateBox(
                            emoji = "✨",
                            title = "Hali loyiha yo'q",
                            subtitle = "Yuqoridagi shablonlardan birini tanlab, birinchi loyihangizni 2 daqiqada yarating."
                        )
                    }
                } else {
                    items(recent, key = { it.id }) { project ->
                        ProjectListCard(
                            project = project,
                            onOpen = { onOpenProject(project) },
                            onEdit = { onEditProject(project) },
                            onShare = { onShareProject(project) },
                            showCode = true
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun TemplateCard(
    title: String,
    subtitle: String,
    badge: String,
    imageRes: Int,
    imageDescription: String,
    accentColor: Color,
    accentSoft: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(imageRes) else null
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column {
            AsyncImage(
                model = imageRes,
                contentDescription = imageDescription,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentSoft
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Boshlash", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
