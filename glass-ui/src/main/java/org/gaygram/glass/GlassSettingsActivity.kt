package org.gaygram.glass

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioSwitch

/**
 * GayGramPro Liquid Glass settings page, hosted by the standalone glass-ui module.
 * Only launched on Android 12+ (API 31) by the extension center.
 */
class GlassSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            finish()
            return
        }
        val prefs = getSharedPreferences("gaygram_glass", MODE_PRIVATE)
        setContent {
            var darkPreview by remember { mutableStateOf(prefs.getBoolean("dark_preview", false)) }
            GlasmioTheme(isDark = darkPreview) {
                val colors = GlasmioTheme.colors
                GlasmioBackdropHost(
                    modifier = Modifier.fillMaxSize(),
                    sampledContent = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF0B1E3F),
                                            Color(0xFF5B2C83),
                                            Color(0xFF0F766E),
                                            Color(0xFFB45309)
                                        )
                                    )
                                )
                        )
                    },
                    overlayContent = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .systemBarsPadding()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "GayGramPro 液态玻璃",
                                color = colors.content,
                                style = GlasmioTheme.typography.headlineLarge
                            )
                            Text(
                                text = "Glasmio · iOS 27 Liquid Glass 渲染演示",
                                color = colors.secondaryContent,
                                style = GlasmioTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(8.dp))
                            GlasmioCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "深色外观预览",
                                            color = colors.content,
                                            style = GlasmioTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = "切换后立即应用 Glasmio 深色主题",
                                            color = colors.secondaryContent,
                                            style = GlasmioTheme.typography.bodySmall
                                        )
                                    }
                                    Spacer(Modifier.padding(start = 12.dp))
                                    GlasmioSwitch(
                                        checked = darkPreview,
                                        onCheckedChange = { enabled ->
                                            darkPreview = enabled
                                            prefs.edit().putBoolean("dark_preview", enabled).apply()
                                        }
                                    )
                                }
                            }
                            GlasmioCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "液态玻璃材质",
                                        color = colors.content,
                                        style = GlasmioTheme.typography.bodyLarge
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "背景采样、模糊、折射与高光由 Glasmio 在设备端实时渲染。Android 12 使用模糊简化渲染，Android 13 及以上启用 AGSL 折射。",
                                        color = colors.secondaryContent,
                                        style = GlasmioTheme.typography.bodyMedium
                                    )
                                }
                            }
                            GlasmioButton(
                                onClick = { finish() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = "返回 GayGramPro", color = colors.content)
                            }
                        }
                    }
                )
            }
        }
    }
}