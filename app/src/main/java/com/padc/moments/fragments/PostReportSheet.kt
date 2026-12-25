package com.padc.moments.fragments

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.padc.moments.R

internal const val COMMUNITY_SUPPORT_EMAIL = "chinlonedroid@gmail.com"

class PostReportSheet : BottomSheetDialogFragment() {
    companion object {
        const val EDIT_REQUEST = "365.editPost"
        const val DELETE_REQUEST = "365.confirmDelete"
        const val POST_ID = "postId"
        private const val TAG = "365.postReport"

        fun open(manager: FragmentManager, postId: String, feed: String, canDelete: Boolean = false) {
            if (manager.isStateSaved || manager.findFragmentByTag(TAG) != null) return
            PostReportSheet().apply {
                arguments = Bundle().apply {
                    putString(POST_ID, postId)
                    putString("feed", feed)
                    putBoolean("canDelete", canDelete)
                }
            }.show(manager, TAG)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        val args = requireArguments()
        val postId = args.getString(POST_ID).orEmpty()
        val feed = args.getString("feed").orEmpty()
        val canDelete = args.getBoolean("canDelete")
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val night = isSystemInDarkTheme()
                val colors = if (night) darkColors(primary = Color(0xff82ded2))
                    else lightColors(primary = Color(0xff007568))
                MaterialTheme(colors) {
                    ReportPanel(postId, feed, canDelete, close = { dismiss() }, edit = {
                        if (canDelete && postId.isNotBlank() && !parentFragmentManager.isStateSaved) {
                            parentFragmentManager.setFragmentResult(EDIT_REQUEST,
                                Bundle().apply { putString(POST_ID, postId) })
                            dismiss()
                        }
                    }, delete = {
                        if (canDelete && postId.isNotBlank() && !parentFragmentManager.isStateSaved) {
                            parentFragmentManager.setFragmentResult(DELETE_REQUEST,
                                Bundle().apply { putString(POST_ID, postId) })
                            dismiss()
                        }
                    })
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val sheet = dialog as? BottomSheetDialog ?: return
        sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }
}

private enum class ReportStep { OPTIONS, REPORT, DELETE }

private val reasons = listOf(
    "Spam or scam",
    "Harassment or abuse",
    "Misleading information",
    "Inappropriate content",
    "Something else"
)

@Composable
private fun ReportPanel(postId: String, feed: String, canDelete: Boolean,
                        close: () -> Unit, edit: () -> Unit, delete: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ink = colorResource(R.color.community_ink)
    val muted = colorResource(R.color.community_muted)
    val accent = MaterialTheme.colors.primary
    val danger = if (MaterialTheme.colors.isLight) Color(0xffb72e49) else Color(0xffff9caf)
    var step by rememberSaveable { mutableStateOf(if (canDelete) ReportStep.OPTIONS else ReportStep.REPORT) }
    var reason by rememberSaveable { mutableStateOf("") }
    var noEmail by rememberSaveable { mutableStateOf(false) }
    val subject = "365 post report · $postId"
    val body = "Reason: $reason\nFeed: $feed\nPost ID: $postId\n\nAdditional details (optional):\n"

    Surface(color = colorResource(R.color.community_background), contentColor = ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        key(step) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp)
                    .background(muted.copy(alpha = .32f), CircleShape))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val deleting = step == ReportStep.DELETE
                    val tint = if (deleting) danger else accent
                    Box(Modifier.size(44.dp).background(tint.copy(alpha = .12f), CircleShape),
                        contentAlignment = Alignment.Center) {
                        Icon(when (step) {
                            ReportStep.OPTIONS -> Icons.Default.MoreVert
                            ReportStep.REPORT -> Icons.Default.Warning
                            ReportStep.DELETE -> Icons.Default.Delete
                        }, null, tint = tint)
                    }
                    Text(when (step) {
                        ReportStep.OPTIONS -> "Post options"
                        ReportStep.REPORT -> "Report to admin"
                        ReportStep.DELETE -> "Delete this post?"
                    }, Modifier.weight(1f).padding(start = 12.dp), fontSize = 21.sp,
                        fontWeight = FontWeight.Bold)
                    IconButton(close) { Icon(Icons.Default.Close, "Close", tint = muted) }
                }
                when (step) {
                    ReportStep.OPTIONS -> {
                        OptionRow("Edit post", Icons.Default.Edit, accent) { edit() }
                        OptionRow("Report to admin", Icons.Default.Warning, accent) { step = ReportStep.REPORT }
                        OptionRow("Delete post", Icons.Default.Delete, danger) { step = ReportStep.DELETE }
                    }
                    ReportStep.DELETE -> {
                        Text("This removes the post for everyone. You can’t undo this action.", color = muted)
                        Button(delete, Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xffb72e49),
                                contentColor = Color.White), shape = CircleShape, elevation = null) {
                            Text("Delete post", fontWeight = FontWeight.Bold)
                        }
                        TextButton({ step = ReportStep.OPTIONS }, Modifier.fillMaxWidth()) { Text("Cancel") }
                    }
                    ReportStep.REPORT -> {
                        Text("What’s wrong with this post?", fontWeight = FontWeight.SemiBold)
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                            .background(colorResource(R.color.community_surface)).selectableGroup()) {
                            reasons.forEachIndexed { index, label ->
                                val selected = reason == label
                                Row(Modifier.fillMaxWidth()
                                    .background(if (selected) accent.copy(alpha = .10f) else Color.Transparent)
                                    .selectable(selected, role = Role.RadioButton) { reason = label }
                                    .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Text(label, Modifier.weight(1f).padding(end = 12.dp), fontSize = 15.sp,
                                        color = if (selected) accent else ink,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                    RadioButton(selected, onClick = null,
                                        colors = RadioButtonDefaults.colors(selectedColor = accent,
                                            unselectedColor = muted))
                                }
                                if (index < reasons.lastIndex) Divider(Modifier.padding(horizontal = 16.dp),
                                    color = muted.copy(alpha = .13f))
                            }
                        }
                        Text(if (noEmail) "No email app found. Copy the report and email it to $COMMUNITY_SUPPORT_EMAIL."
                            else "Your email app will open a draft with the reason and post ID. Review it and tap Send to contact $COMMUNITY_SUPPORT_EMAIL.",
                            fontSize = 13.sp, lineHeight = 19.sp, color = muted)
                        Button(onClick = {
                            if (noEmail) {
                                clipboard.setText(AnnotatedString("$COMMUNITY_SUPPORT_EMAIL\n$subject\n\n$body"))
                                if (android.os.Build.VERSION.SDK_INT < 33)
                                    Toast.makeText(context, "Report copied", Toast.LENGTH_SHORT).show()
                            } else {
                                val uri = Uri.parse("mailto:$COMMUNITY_SUPPORT_EMAIL?subject=" +
                                    Uri.encode(subject) + "&body=" + Uri.encode(body))
                                try {
                                    context.startActivity(Intent(Intent.ACTION_SENDTO, uri))
                                    close()
                                } catch (_: ActivityNotFoundException) {
                                    noEmail = true
                                }
                            }
                        }, enabled = reason.isNotBlank(), shape = CircleShape, elevation = null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xff07755f),
                                contentColor = Color.White, disabledBackgroundColor = muted.copy(alpha = .14f),
                                disabledContentColor = muted)) {
                            if (!noEmail) Icon(Icons.Default.Email, null, Modifier.padding(end = 10.dp).size(20.dp))
                            Text(if (noEmail) "Copy report" else "Open email draft", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(label: String, icon: ImageVector, tint: Color, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
        .background(colorResource(R.color.community_surface)).clickable(role = Role.Button, onClick = action)
        .heightIn(min = 58.dp).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint)
        Text(label, Modifier.weight(1f).padding(horizontal = 14.dp), color = tint,
            fontWeight = FontWeight.SemiBold)
        Icon(Icons.Default.KeyboardArrowRight, null, tint = tint)
    }
}
