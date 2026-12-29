package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.signal.PhoneInfoLauncher
import com.example.ui.theme.SignalFair
import com.example.ui.theme.SignalFairContainer

private data class GuideStep(val title: String, val detail: String)

private data class NetworkOptionInfo(
    val code: String,
    val title: String,
    val summary: String,
    val callsNote: String,
    val recommended: Boolean = false,
)

private val LTE_STEPS = listOf(
    GuideStep(
        title = "افتح شاشة «معلومات الهاتف» المخفية",
        detail = "اضغط زر «تثبيت 4G فقط» في الرئيسية أو اطلب الرمز *#*#4636#*#* من لوحة الاتصال ثم اختر «معلومات الهاتف».",
    ),
    GuideStep(
        title = "اختر الشريحة الصحيحة (Phone 0 أو Phone 1)",
        detail = "من القائمة العلوية اختر Phone 0 للشريحة الأولى أو Phone 1 للشريحة الثانية حسب شريحة الإنترنت.",
    ),
    GuideStep(
        title = "اضبط نوع الشبكة المفضّل",
        detail = "انزل إلى «تعيين نوع الشبكة المفضّل» واختر LTE only لتثبيت الجيل الرابع ومنع الهبوط التلقائي إلى 3G.",
    ),
    GuideStep(
        title = "ارجع إلى LTE/WCDMA للمكالمات",
        detail = "إذا لم تصل المكالمات على شبكتك (عدم توفر VoLTE)، أعد الخيار إلى LTE/WCDMA أو LTE/WCDMA/PRL. استخدم بطاقة «ننتظر مكالمة؟» للتذكير بعد ساعة.",
    ),
)

private val NETWORK_OPTIONS = listOf(
    NetworkOptionInfo(
        code = "LTE only",
        title = "الجيل الرابع فقط",
        summary = "يثبّت الإنترنت على 4G بالكامل ويمنع الجهاز من النزول إلى 3G أو 2G حتى لو كانت الإشارة متوسطة.",
        callsNote = "تنبيه: قد يمنع استقبال المكالمات الصوتية العادية إذا لم تكن خدمة VoLTE مفعّلة على شريحتك.",
        recommended = true,
    ),
    NetworkOptionInfo(
        code = "LTE/WCDMA",
        title = "الجيل الرابع والثالث (متوازن)",
        summary = "الخيار الأفضل للاستخدام اليومي؛ يتصل بـ 4G عند توفره وينتقل تلقائياً إلى 3G لإجراء واستقبال المكالمات.",
        callsNote = "المكالمات تعمل بشكل طبيعي على جميع الشبكات.",
    ),
    NetworkOptionInfo(
        code = "NR/LTE/WCDMA",
        title = "5G مع 4G و3G",
        summary = "مناسب للهواتف الداعمة للجيل الخامس في مناطق تغطية 5G الجيدة.",
        callsNote = "المكالمات تعمل بشكل طبيعي، وقد يزيد استهلاك البطارية في مناطق التغطية الضعيفة.",
    ),
    NetworkOptionInfo(
        code = "WCDMA only",
        title = "الجيل الثالث فقط (3G)",
        summary = "يُستخدم فقط عند ضعف تغطية 4G بالكامل والرغبة في استقرار المكالمات الصوتية.",
        callsNote = "المكالمات مستقرة لكن سرعة الإنترنت أبطأ بكثير.",
    ),
    NetworkOptionInfo(
        code = "GSM only",
        title = "الجيل الثاني فقط (2G)",
        summary = "لتوفير البطارية أو استقبال المكالمات في مناطق نائية جداً.",
        callsNote = "غير مناسب لتصفح الإنترنت الحديث.",
    ),
)

@Composable
fun GuideScreen(
    onOpenPhoneInfoDirect: () -> Unit,
    onCopyDialCode: () -> Unit,
    onOpenDialer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.guide_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.guide_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Prominent *#*#4636#*#* Dial Code Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primary,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.guide_dial_code_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = PhoneInfoLauncher.RADIO_INFO_DIAL_CODE,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                letterSpacing = 2.sp,
                            ),
                            color = MaterialTheme.colorScheme.onPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onCopyDialCode,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_dial_code_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.guide_copy_code),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        Button(
                            onClick = onOpenDialer,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_dialer_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = "لوحة الاتصال",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    TextButtonCompat(
                        label = stringResource(R.string.guide_open_direct),
                        onClick = onOpenPhoneInfoDirect,
                    )
                }
            }
        }

        // Steps header
        item {
            Text(
                text = stringResource(R.string.guide_steps_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            )
        }

        itemsIndexed(LTE_STEPS) { index, step ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = step.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Network options explanation
        item {
            Text(
                text = stringResource(R.string.guide_options_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(top = 4.dp),
            )
        }

        items(NETWORK_OPTIONS, key = { it.code }) { option ->
            ExpandableOptionCard(
                option = option,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            )
        }

        // Privacy pledge card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.guide_privacy_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.guide_privacy_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun TextButtonCompat(
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
        modifier = Modifier
            .height(48.dp)
            .testTag("guide_direct_open_button"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun ExpandableOptionCard(
    option: NetworkOptionInfo,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(option.recommended) }

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable { expanded = !expanded }
            .testTag("option_card_${option.code.replace("/", "_").replace(" ", "_")}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.code,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = option.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = option.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (option.recommended) SignalFairContainer
                        else MaterialTheme.colorScheme.background,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PrivacyTip,
                                contentDescription = null,
                                tint = if (option.recommended) SignalFair
                                else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = option.callsNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
