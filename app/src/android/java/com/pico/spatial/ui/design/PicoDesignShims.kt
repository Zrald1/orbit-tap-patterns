package com.pico.spatial.ui.design

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button as MaterialButton
import androidx.compose.material3.ButtonDefaults as MaterialButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.TextField as MaterialTextField
import androidx.compose.material3.TextFieldDefaults as MaterialTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit

class PicoTypography {
    val titleLarge: TextStyle = TextStyle.Default
    val bodyMedium: TextStyle = TextStyle.Default
}

object PicoTheme {
    val typography = PicoTypography()
}

data class PicoButtonColors(
    val containerColor: Color,
    val contentColor: Color,
)

object ButtonDefaults {
    val Regular = Any()

    fun buttonColors(
        containerColor: Color,
        contentColor: Color,
    ): PicoButtonColors = PicoButtonColors(containerColor, contentColor)
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Any? = null,
    shape: Shape = androidx.compose.ui.graphics.RectangleShape,
    colors: PicoButtonColors = PicoButtonColors(Color(0xFF277DA1), Color.White),
    content: @Composable RowScope.() -> Unit,
) {
    MaterialButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = MaterialButtonDefaults.buttonColors(
            containerColor = colors.containerColor,
            contentColor = colors.contentColor,
            disabledContainerColor = colors.containerColor.copy(alpha = 0.38f),
            disabledContentColor = colors.contentColor.copy(alpha = 0.55f),
        ),
        content = content,
    )
}

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    style: TextStyle = TextStyle.Default,
) {
    MaterialText(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        style = style,
    )
}

data class PicoTextFieldColors(
    val backgroundColor: Color,
    val focusedColor: Color,
    val textColor: Color,
    val placeholderColor: Color,
)

object TextFieldDefaults {
    fun textFieldColors(
        backgroundColor: Color,
        focusedColor: Color,
        textColor: Color,
        placeholderColor: Color,
    ): PicoTextFieldColors = PicoTextFieldColors(backgroundColor, focusedColor, textColor, placeholderColor)
}

@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    colors: PicoTextFieldColors? = null,
) {
    MaterialTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        supportingText = supportingText,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        colors = if (colors == null) {
            MaterialTextFieldDefaults.colors()
        } else {
            MaterialTextFieldDefaults.colors(
                focusedContainerColor = colors.backgroundColor,
                unfocusedContainerColor = colors.backgroundColor,
                focusedTextColor = colors.textColor,
                unfocusedTextColor = colors.textColor,
                focusedPlaceholderColor = colors.placeholderColor,
                unfocusedPlaceholderColor = colors.placeholderColor,
            )
        },
    )
}
