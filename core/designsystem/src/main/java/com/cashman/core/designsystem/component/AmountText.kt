package com.cashman.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.cashman.core.designsystem.CashmanTextStyles
import com.cashman.core.designsystem.cashmanColors
import com.cashman.core.designsystem.text.formatMinor
import com.cashman.core.designsystem.text.formatSignedMinor
import com.cashman.core.designsystem.text.fractionDigitsOf

/**
 * One amount, formatted from integer minor units. Pass [showCurrency] to keep
 * the design's small currency suffix; [signed] adds the +/− prefix.
 */
@Composable
fun AmountText(
    amountMinor: Long,
    currencyCode: String,
    modifier: Modifier = Modifier,
    fractionDigits: Int = fractionDigitsOf(currencyCode),
    style: TextStyle = CashmanTextStyles.money,
    color: Color = Color.Unspecified,
    signed: Boolean = false,
    showCurrency: Boolean = false,
) {
    val text = if (signed) {
        formatSignedMinor(amountMinor, fractionDigits)
    } else {
        formatMinor(amountMinor, fractionDigits)
    }
    if (!showCurrency) {
        Text(text = text, modifier = modifier, style = style, color = color)
        return
    }
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        Text(text = text, style = style, color = color)
        Text(
            text = currencyCode,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.cashmanColors.textFaint,
            modifier = Modifier.padding(start = 6.dp, bottom = 4.dp),
        )
    }
}
