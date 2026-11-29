package com.hostelcare.presentation.common.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hostelcare.presentation.common.theme.ButtonShape
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.ErrorLight
import com.hostelcare.presentation.common.theme.PrimaryBlue

enum class HcButtonVariant {
    PRIMARY,
    SECONDARY,
    OUTLINED,
    DANGER,
    TEXT
}

@Composable
fun HcButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: HcButtonVariant = HcButtonVariant.PRIMARY,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    height: Dp = Dimens.ButtonHeight
) {
    val isButtonEnabled = enabled && !isLoading

    when (variant) {
        HcButtonVariant.PRIMARY -> {
            Button(
                onClick = onClick,
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = height),
                enabled = isButtonEnabled,
                shape = ButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    disabledContainerColor = PrimaryBlue.copy(alpha = 0.4f),
                    disabledContentColor = Color.White.copy(alpha = 0.7f)
                ),
                contentPadding = PaddingValues(horizontal = Dimens.SpacingMedium)
            ) {
                ButtonContent(
                    text = text,
                    isLoading = isLoading,
                    indicatorColor = Color.White,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon
                )
            }
        }
        HcButtonVariant.SECONDARY -> {
            Button(
                onClick = onClick,
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = height),
                enabled = isButtonEnabled,
                shape = ButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    disabledContentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                ),
                contentPadding = PaddingValues(horizontal = Dimens.SpacingMedium)
            ) {
                ButtonContent(
                    text = text,
                    isLoading = isLoading,
                    indicatorColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon
                )
            }
        }
        HcButtonVariant.OUTLINED -> {
            OutlinedButton(
                onClick = onClick,
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = height),
                enabled = isButtonEnabled,
                shape = ButtonShape,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isButtonEnabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                    disabledContentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                ),
                contentPadding = PaddingValues(horizontal = Dimens.SpacingMedium)
            ) {
                ButtonContent(
                    text = text,
                    isLoading = isLoading,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon
                )
            }
        }
        HcButtonVariant.DANGER -> {
            Button(
                onClick = onClick,
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = height),
                enabled = isButtonEnabled,
                shape = ButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ErrorLight,
                    contentColor = Color.White,
                    disabledContainerColor = ErrorLight.copy(alpha = 0.4f),
                    disabledContentColor = Color.White.copy(alpha = 0.7f)
                ),
                contentPadding = PaddingValues(horizontal = Dimens.SpacingMedium)
            ) {
                ButtonContent(
                    text = text,
                    isLoading = isLoading,
                    indicatorColor = Color.White,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon
                )
            }
        }
        HcButtonVariant.TEXT -> {
            TextButton(
                onClick = onClick,
                modifier = modifier.heightIn(min = height),
                enabled = isButtonEnabled,
                shape = ButtonShape
            ) {
                ButtonContent(
                    text = text,
                    isLoading = isLoading,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon
                )
            }
        }
    }
}

@Composable
private fun ButtonContent(
    text: String,
    isLoading: Boolean,
    indicatorColor: Color,
    leadingIcon: (@Composable () -> Unit)?,
    trailingIcon: (@Composable () -> Unit)?
) {
    if (isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = indicatorColor
        )
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                trailingIcon()
            }
        }
    }
}
