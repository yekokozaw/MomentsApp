package com.padc.moments.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import com.padc.moments.R
import com.padc.moments.utils.AppReview
import com.padc.moments.network.storage.CloudFireStoreFirebaseApiImpl

class SettingFragment : Fragment() {
    override fun onResume() {
        super.onResume()
        AppReview(requireContext()).requestIfEligible(this)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val dark = isSystemInDarkTheme()
                val colors = if (dark) darkColors(surface = androidx.compose.ui.res.colorResource(R.color.community_background), primary = Color(0xff82ded2))
                    else lightColors(surface = androidx.compose.ui.res.colorResource(R.color.community_background), onSurface = androidx.compose.ui.res.colorResource(R.color.community_ink), primary = Color(0xff007568))
                MaterialTheme(colors) { CommunitySettings() }
            }
        }
}

@Composable
private fun Modifier.raised(radius: Int = 24): Modifier {
    val colors = MaterialTheme.colors
    val highlight = if (colors.isLight) Color.White else Color(0xff46536b)
    val shade = if (colors.isLight) Color(0xff91a4be) else Color.Black
    return drawBehind {
        val corner = CornerRadius(radius.dp.toPx())
        for (i in 12 downTo 1) {
            val offset = Offset(i.dp.toPx() * .75f, i.dp.toPx())
            val alpha = (13 - i) / 150f
            drawRoundRect(shade, offset, size, corner, alpha = alpha)
            drawRoundRect(highlight, -offset, size, corner, alpha = alpha * if (colors.isLight) 2.5f else .8f)
        }
    }.clip(RoundedCornerShape(radius.dp)).background(colors.surface)
}

@Composable
private fun CommunitySettings() {
    var showHelp by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val policyUrl = stringResource(R.string.privacy_policy_url)
    var phone by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val colors = MaterialTheme.colors
    LaunchedEffect(attempt) {
        phone = null
        CloudFireStoreFirebaseApiImpl.fetchShowTelegram(
            onSuccess = { phone = it.contactPhone.orEmpty().trim() },
            onFailure = { phone = "" }
        )
    }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(22.dp)) {
                Text("Settings", fontWeight = FontWeight.Bold, fontSize = 29.sp, letterSpacing = (-.8).sp)
                Column(Modifier.fillMaxWidth().raised().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.raised(60).padding(6.dp)) {
                        Image(painterResource(R.drawable.app_logo), null, Modifier.size(78.dp).clip(CircleShape))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("ဘတ် 365 Community", fontWeight = FontWeight.Bold, fontSize = 19.sp,
                        textAlign = TextAlign.Center)
                    Text("Connect, share, and grow together.", fontSize = 13.sp,
                        color = colors.onSurface.copy(alpha = .7f), textAlign = TextAlign.Center)
                }
                Column(Modifier.fillMaxWidth().raised().padding(vertical = 6.dp)) {
                    SettingItem(Icons.Default.Star, stringResource(R.string.rate_app),
                        if (colors.isLight) Color(0xffaa6400) else Color(0xffffce73)) {
                        AppReview(context).openListing()
                    }
                    Divider(Modifier.padding(start = 72.dp, end = 18.dp), color = colors.onSurface.copy(alpha = .1f))
                    SettingItem(Icons.Default.Lock, stringResource(R.string.lbl_privacy_policy), colors.primary) {
                        try {
                            uriHandler.openUri(policyUrl)
                        } catch (_: IllegalArgumentException) {
                            Toast.makeText(context, R.string.policy_open_error, Toast.LENGTH_LONG).show()
                        }
                    }
                    Divider(Modifier.padding(start = 72.dp, end = 18.dp), color = colors.onSurface.copy(alpha = .1f))
                    SettingItem(Icons.Default.Info, stringResource(R.string.lbl_help_amp_feedback),
                        if (colors.isLight) Color(0xff455ac1) else Color(0xffb0bcff)) {
                        showHelp = true
                    }
                }
                Row(Modifier.fillMaxWidth().raised().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Contact us", color = colors.onSurface.copy(alpha = .7f), fontSize = 13.sp)
                        val number = phone
                        when {
                            number == null -> LinearProgressIndicator(Modifier.padding(top = 12.dp).width(96.dp))
                            number.isBlank() -> ActionRetry { attempt++ }
                            else -> Text(number, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (!phone.isNullOrBlank()) {
                        IconButton({
                            clipboard.setText(AnnotatedString(phone.orEmpty()))
                            if (android.os.Build.VERSION.SDK_INT < 33)
                                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                        }, Modifier.size(48.dp).background(colors.primary.copy(alpha = .1f), CircleShape)) {
                            Icon(painterResource(R.drawable.copy_clipboard), "Copy phone number",
                                Modifier.size(22.dp), tint = colors.primary)
                        }
                    }
                }
                val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
                Text("365  ·  Version $version", Modifier.align(Alignment.CenterHorizontally),
                    color = colors.onSurface.copy(alpha = .65f), fontSize = 12.sp)
            }
        }
    }
    if (showHelp) {
        AlertDialog(onDismissRequest = { showHelp = false }, shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.help_and_support)) },
            text = {
                val content = "Tell us what happened, any error messages, and what you tried. Include your device model and Android version for technical issues.\n\n$COMMUNITY_SUPPORT_EMAIL"
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(content, Modifier.verticalScroll(rememberScrollState()))
                }
            },
            confirmButton = { TextButton({ showHelp = false }) { Text(stringResource(R.string.lbl_close)) } })
    }
}

@Composable
private fun ActionRetry(retry: () -> Unit) {
    TextButton(retry) { Text("Unavailable · Retry") }
}

@Composable
private fun SettingItem(icon: ImageVector, label: String, tint: Color, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = action)
        .padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).background(tint.copy(alpha = .1f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(21.dp), tint = tint)
        }
        Text(label, Modifier.weight(1f).padding(horizontal = 15.dp), fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Icon(Icons.Default.KeyboardArrowRight, null, tint = MaterialTheme.colors.onSurface.copy(alpha = .55f))
    }
}
