package com.cashman.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cashman.core.designsystem.CashmanTextStyles
import com.cashman.core.designsystem.CashmanTheme

@Preview(
    name = "Progress · dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
    backgroundColor = 0xFF0B1512,
)
@Preview(
    name = "Progress · light",
    showBackground = true,
    backgroundColor = 0xFFF7FAF8,
)
@Composable
private fun ProgressBarPreview() {
    PreviewColumn {
        ProgressBar(progress = 0.62f, contentDescription = "On track")
        ProgressBar(progress = 0.86f, tone = ProgressTone.Warning, contentDescription = "Near limit")
        ProgressBar(progress = 1f, tone = ProgressTone.Danger, contentDescription = "Over budget")
    }
}

@Preview(
    name = "Amounts · dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
    backgroundColor = 0xFF0B1512,
)
@Preview(
    name = "Amounts · light",
    showBackground = true,
    backgroundColor = 0xFFF7FAF8,
)
@Composable
private fun AmountTextPreview() {
    PreviewColumn {
        AmountText(amountMinor = 24_200_000L, currencyCode = "IRR", style = CashmanTextStyles.heroAmountCompact, showCurrency = true)
        AmountText(amountMinor = 1_250L, currencyCode = "USD", style = MaterialTheme.typography.titleMedium)
        AmountText(amountMinor = 2_000_000L, currencyCode = "IRR", signed = true)
        AmountText(amountMinor = -320_000L, currencyCode = "IRR", signed = true)
    }
}

@Preview(
    name = "Section headers · dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
    backgroundColor = 0xFF0B1512,
)
@Preview(
    name = "Section headers · light",
    showBackground = true,
    backgroundColor = 0xFFF7FAF8,
)
@Composable
private fun SectionHeaderPreview() {
    PreviewColumn {
        SectionHeader(title = "Categories", subtitle = "3 active")
        SectionHeader(title = "Recent", action = "See all", onAction = {})
        SectionHeader(title = "Budgets", subtitle = "This month", action = "See all", onAction = {})
    }
}

@Composable
private fun PreviewColumn(content: @Composable ColumnScope.() -> Unit) {
    CashmanTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}
