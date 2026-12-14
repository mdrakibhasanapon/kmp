package com.codexrakib.hellokotlin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource

import hellokotlin.shared.generated.resources.Res
import hellokotlin.shared.generated.resources.compose_multiplatform

@Composable
@Preview
fun App() {

    Column (
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()

    ){
        Text(
            text = "Hello World!",
            fontSize = 30.sp,
            fontWeight = FontWeight.Normal

        )

        Text(
            text = "I am Rakib Hasan Apon",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,


        )
        Row {

        }
    }

}
