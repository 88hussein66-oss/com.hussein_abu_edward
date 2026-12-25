package com.example.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val quickArabicMarks = listOf(
    "َ" to "فتحة",
    "ُ" to "ضمة",
    "ِ" to "كسرة",
    "ْ" to "سكون",
    "ّ" to "شدة",
    "ً" to "تنوين فتح",
    "ٌ" to "تنوين ضم",
    "ٍ" to "تنوين كسر",
    "،" to "،",
    "؛" to "؛",
    "؟" to "؟",
    "×" to "×",
    "÷" to "÷",
    "=" to "=",
    "±" to "±",
    "°" to "°"
)

@Composable
fun TextEditorDialog(
    initialText: String,
    isNew: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "إضافة نص" else "تعديل النص", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 7,
                    label = { Text("اكتب السؤال أو النص هنا") },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        textDirection = if (ExamCanvasDefaults.hasArabic(text)) TextDirection.Rtl else TextDirection.Ltr
                    )
                )
                Text(
                    text = "الحركات والفواصل والرموز السريعة:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickArabicMarks.forEach { (sym, label) ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .widthIn(min = 44.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { text += sym }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (label.length > 2) "ب$sym" else sym,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(text) }) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun FractionEditorDialog(
    initialNumerator: String,
    initialDenominator: String,
    onInsert: (numerator: String, denominator: String) -> Unit,
    onDismiss: () -> Unit
) {
    var num by remember(initialNumerator) { mutableStateOf(initialNumerator) }
    var den by remember(initialDenominator) { mutableStateOf(initialDenominator) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إدراج كسر", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = num,
                    onValueChange = { num = it },
                    label = { Text("البسط (الأعلى)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = den,
                    onValueChange = { den = it },
                    label = { Text("المقام (الأسفل)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onInsert(num, den) }) { Text("إدراج") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun AngleEditorDialog(
    initialDegree: String,
    onInsert: (degree: String) -> Unit,
    onDismiss: () -> Unit
) {
    var degree by remember(initialDegree) { mutableStateOf(initialDegree) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إدراج قياس زاوية", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = degree,
                onValueChange = { degree = it },
                label = { Text("الدرجة (مثل: ٤٥ أو 45)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onInsert(degree) }) { Text("إدراج") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun RootEditorDialog(
    initialRadicand: String,
    initialIndex: String,
    initialArabicRtl: Boolean,
    onInsert: (radicand: String, index: String, isArabicRtl: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var radicand by remember(initialRadicand) { mutableStateOf(initialRadicand) }
    var index by remember(initialIndex) { mutableStateOf(initialIndex) }
    var isArabicRtl by remember(initialArabicRtl) { mutableStateOf(initialArabicRtl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إدراج جذر تربيعي", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = radicand,
                    onValueChange = { radicand = it },
                    label = { Text("العدد داخل الجذر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = index,
                    onValueChange = { index = it },
                    label = { Text("دليل الجذر (اختياري، مثل: ٣)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isArabicRtl,
                        onClick = { isArabicRtl = true },
                        label = { Text("جذر عربي") }
                    )
                    FilterChip(
                        selected = !isArabicRtl,
                        onClick = { isArabicRtl = false },
                        label = { Text("جذر قياسي") }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onInsert(radicand, index, isArabicRtl) }) { Text("إدراج") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun ImageOptionsDialog(
    item: ExamItem,
    onReplaceImage: () -> Unit,
    onApplyStyle: (widthFraction: Float, alpha: Float) -> Unit,
    onSendBehind: () -> Unit,
    onBringToFront: () -> Unit,
    onDismiss: () -> Unit
) {
    var widthFrac by remember(item.id) { mutableFloatStateOf(item.imageWidthFraction) }
    var alpha by remember(item.id) { mutableFloatStateOf(item.imageAlpha) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تنسيق الصورة", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onReplaceImage()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استبدال الصورة")
                }

                Text("الحجم: ${(widthFrac * 100).roundToInt()}%", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Slider(
                    value = widthFrac,
                    onValueChange = {
                        widthFrac = it
                        onApplyStyle(widthFrac, alpha)
                    },
                    valueRange = 0.08f..0.95f
                )

                Text("الشفافية: ${(alpha * 100).roundToInt()}%", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Slider(
                    value = alpha,
                    onValueChange = {
                        alpha = it
                        onApplyStyle(widthFrac, alpha)
                    },
                    valueRange = 0.15f..1f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSendBehind,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FlipToBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("خلف النص", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onBringToFront,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FlipToFront, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("أمام النص", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("تم") }
        }
    )
}

@Composable
fun SavedExamsDialog(
    activeDocId: String,
    activeTitle: String,
    savedDocs: List<ExamDocument>,
    onRenameCurrent: (String) -> Unit,
    onCreateNew: (String) -> Unit,
    onOpen: (ExamDocument) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var titleInput by remember(activeTitle) { mutableStateOf(activeTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("المستندات المحفوظة", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("عنوان المستند الحالي") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onRenameCurrent(titleInput) }) {
                        Text("حفظ")
                    }
                }

                OutlinedButton(
                    onClick = {
                        onCreateNew("ورقة أسئلة جديدة")
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إنشاء ورقة أسئلة جديدة")
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(savedDocs, key = { it.id }) { doc ->
                        val isCurrent = doc.id == activeDocId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onOpen(doc)
                                    onDismiss()
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${doc.pages.size} صفحة",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDelete(doc.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "حذف المستند",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
fun AboutExamAppDialog(
    versionName: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("طباعة الاسئلة الامتحانية", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                text = "محرر حر لأوراق الأسئلة الامتحانية (عربي وإنجليزي) بحجم A4 مع دعم السحب والتحريك، الكسور العمودية، الجذور، الزوايا، الصور المرنة، الطباعة المباشرة، وتصدير ملفات PDF.\n\nالإصدار: $versionName"
            )
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("موافق") }
        }
    )
}
