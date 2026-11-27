package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LibraryTab
import com.example.data.settings.StatusDividerPosition
import com.example.ui.theme.LocalAppDesign

@Composable
fun UnderlineStatusTabs(
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier,
    dividerPosition: StatusDividerPosition = StatusDividerPosition.BOTTOM,
) {
    val design = LocalAppDesign.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(design.backgroundColor),
    ) {
        if (dividerPosition == StatusDividerPosition.TOP) {
            HorizontalDivider(
                thickness = 0.7.dp,
                color = design.dividerColor,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            LibraryTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val textColor = if (isSelected) design.accent else design.mutedTextColor

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(IntrinsicSize.Max)
                        .testTag("tab_${tab.name.lowercase()}")
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 10.dp),
                ) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.2.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isSelected) design.accent else design.backgroundColor),
                    )
                }
            }
        }
        if (dividerPosition == StatusDividerPosition.BOTTOM) {
            HorizontalDivider(
                thickness = 0.7.dp,
                color = design.dividerColor,
            )
        }
    }
}
