package com.jbrglobal.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import coil.compose.AsyncImage
import com.jbrglobal.app.core.Fmt
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.data.Product

/* ------------------------------- factories ------------------------------- */

inline fun <reified T : ViewModel> vmFactory(crossinline create: () -> T): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = create() as VM
    }

/* -------------------------------- buttons -------------------------------- */

enum class JbrButtonStyle { Primary, Secondary, Dark, Green, Danger }

@Composable
fun JbrButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: JbrButtonStyle = JbrButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
) {
    val container = when (style) {
        JbrButtonStyle.Primary -> JbrColors.Orange
        JbrButtonStyle.Secondary -> Color.White
        JbrButtonStyle.Dark -> JbrColors.Navy
        JbrButtonStyle.Green -> JbrColors.Green
        JbrButtonStyle.Danger -> JbrColors.Danger
    }
    val contentColor = if (style == JbrButtonStyle.Secondary) JbrColors.Navy else Color.White
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(11.dp),
        contentPadding = contentPadding,
        border = if (style == JbrButtonStyle.Secondary) BorderStroke(1.dp, JbrColors.Line) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = contentColor,
            disabledContainerColor = container.copy(alpha = 0.45f),
            disabledContentColor = contentColor.copy(alpha = 0.8f),
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = contentColor,
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/* --------------------------------- layout -------------------------------- */

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy)
            if (subtitle != null) {
                Text(subtitle, fontSize = 12.sp, color = JbrColors.Muted)
            }
        }
        action?.invoke()
    }
}

@Composable
fun ScreenTitle(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = JbrColors.Navy)
                }
                Spacer(Modifier.width(4.dp))
            }
            Text(
                title,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = JbrColors.Navy,
                modifier = Modifier.weight(1f),
            )
            trailing?.invoke()
        }
        if (subtitle != null) {
            Text(subtitle, fontSize = 13.sp, color = JbrColors.Muted, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
fun LoadingBox(message: String = "Loading...") {
    Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = JbrColors.Orange, strokeWidth = 3.dp)
            Spacer(Modifier.height(10.dp))
            Text(message, fontSize = 13.sp, color = JbrColors.Muted)
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    icon: ImageVector = Icons.Filled.Image,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(56.dp).background(JbrColors.Cream, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = JbrColors.Muted, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(message, fontSize = 13.sp, color = JbrColors.Muted, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            JbrButton(actionLabel, onAction, style = JbrButtonStyle.Primary)
        }
    }
}

@Composable
fun ErrorBox(message: String, onRetry: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Something went wrong", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = JbrColors.Danger)
        Spacer(Modifier.height(6.dp))
        Text(message, fontSize = 13.sp, color = JbrColors.Muted, textAlign = TextAlign.Center)
        if (onRetry != null) {
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onRetry) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Try again", color = JbrColors.Orange)
            }
        }
    }
}

/* --------------------------------- inputs -------------------------------- */

@Composable
fun JbrTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isPassword: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    prefix: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { if (placeholder.isNotBlank()) Text(placeholder, fontSize = 13.sp) },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(11.dp),
        prefix = prefix?.let { { Text(it, fontSize = 14.sp, color = JbrColors.Muted) } },
        trailingIcon = trailingIcon,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = JbrColors.Orange,
            unfocusedBorderColor = JbrColors.Line,
            focusedLabelColor = JbrColors.Orange,
        ),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
    )
}

/* --------------------------------- images -------------------------------- */

@Composable
fun ProductImage(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (url.isNullOrBlank()) {
        Box(
            modifier.background(JbrColors.Cream),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Image, contentDescription = contentDescription, tint = JbrColors.Muted, modifier = Modifier.size(28.dp))
        }
    } else {
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
    }
}

/* --------------------------------- prices -------------------------------- */

@Composable
fun PriceRow(product: Product, big: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            Fmt.money(product.effectivePrice),
            fontSize = if (big) 24.sp else 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = JbrColors.Navy,
        )
        if (product.hasDiscount) {
            Spacer(Modifier.width(6.dp))
            Text(
                Fmt.money(product.price),
                fontSize = if (big) 14.sp else 12.sp,
                color = Color(0xFF9299A6),
                textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "${product.discountPercent}% off",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = JbrColors.Green,
            )
        }
    }
}

@Composable
fun Badge(text: String, background: Color, textColor: Color = Color.White) {
    Box(
        Modifier.background(background, RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textColor)
    }
}
