package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.IkarusBorder
import com.example.ui.theme.IkarusCardWhite
import com.example.ui.theme.IkarusInk
import com.example.ui.theme.IkarusNavy
import com.example.ui.theme.IkarusOrange
import com.example.ui.theme.IkarusOrangeSoft

@Composable
fun IkarusBrandBadge(
    modifier: Modifier = Modifier,
    darkText: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(11.dp),
            color = Color.White,
            shadowElevation = 2.dp
        ) {
            Canvas(modifier = Modifier.padding(7.dp)) {
                val w = size.width
                val h = size.height
                // Sun/planet accent circle like İkarus screenshot
                drawCircle(
                    color = IkarusOrange,
                    radius = w * 0.22f,
                    center = Offset(w * 0.72f, h * 0.28f)
                )
                // Sleek wing / paper rocket silhouette
                val wing = Path().apply {
                    moveTo(w * 0.10f, h * 0.78f)
                    lineTo(w * 0.85f, h * 0.22f)
                    lineTo(w * 0.54f, h * 0.84f)
                    lineTo(w * 0.42f, h * 0.62f)
                    close()
                }
                drawPath(path = wing, color = IkarusNavy)
                drawLine(
                    color = IkarusOrange,
                    start = Offset(w * 0.14f, h * 0.88f),
                    end = Offset(w * 0.45f, h * 0.64f),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = "İKARUS",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp
                ),
                color = if (darkText) IkarusInk else Color.White
            )
            Text(
                text = "EKİP PANELİ",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.1.sp,
                    fontSize = 10.sp
                ),
                color = if (darkText) Color(0xFF64748B) else Color(0xFF94A3B8)
            )
        }
    }
}

@Composable
fun MemberAvatar(
    fullName: String,
    size: Dp = 40.dp,
    backgroundColor: Color = IkarusOrange,
    contentColor: Color = Color.White
) {
    val initials = fullName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "İK" }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.36f).sp
        )
    }
}

@Composable
fun IkarusCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = IkarusCardWhite),
        border = BorderStroke(1.dp, IkarusBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        content()
    }
}

@Composable
fun PermissionBadge(
    text: String,
    active: Boolean = true
) {
    val bg = if (active) IkarusOrangeSoft else Color(0xFFF1F5F9)
    val fg = if (active) IkarusOrange else Color(0xFF64748B)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun Modifier.clearFocusOnTap(): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    this.pointerInput(Unit) {
        detectTapGestures(
            onTap = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
            }
        )
    }
}
