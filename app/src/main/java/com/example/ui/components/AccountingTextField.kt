package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun AccountingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Fixed Arabic label on top, bold and clear
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(PalGoldCalligraphy, androidx.compose.foundation.shape.CircleShape)
            )
            Text(
                text = label,
                color = PalWhitePure,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Right,
                modifier = Modifier.weight(1f)
            )
        }

        // Spacious and readable input field
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = if (placeholder.isNotEmpty()) {
                { Text(placeholder, color = PalWhiteMuted, fontSize = 12.sp, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) }
            } else null,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = TextStyle(
                color = if (enabled) PalWhitePure else PalWhiteMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Right,
                fontWeight = FontWeight.Medium
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PalGreenLight,
                unfocusedBorderColor = PalBlackLight,
                disabledBorderColor = PalBlackLight.copy(alpha = 0.5f),
                focusedContainerColor = PalBlackDark,
                unfocusedContainerColor = PalBlackDark,
                disabledContainerColor = PalBlackDark,
                focusedTextColor = PalWhitePure,
                unfocusedTextColor = PalWhiteSoft,
                disabledTextColor = PalWhiteMuted
            ),
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
        )
    }
}
