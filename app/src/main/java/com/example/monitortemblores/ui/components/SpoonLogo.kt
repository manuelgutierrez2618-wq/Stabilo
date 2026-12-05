package com.example.monitortemblores.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.monitortemblores.R

/**
 * Displays the official spoon logo image without tint or color filter.
 */
@Composable
fun SpoonHeadLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    animateWaves: Boolean = true
) {
    Image(
        painter = painterResource(id = R.drawable.logo_cuchara),
        contentDescription = "Logo Cuchara",
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit
    )
}

/**
 * Top Bar Header combining official spoon logo image with brand title.
 */
@Composable
fun SpoonHeaderBrand(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_cuchara),
            contentDescription = "Logo",
            modifier = Modifier.size(36.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "Stabilo",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
