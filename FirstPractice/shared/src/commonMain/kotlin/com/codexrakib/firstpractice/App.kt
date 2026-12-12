package com.codexrakib.firstpractice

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource

import firstpractice.shared.generated.resources.Res
import firstpractice.shared.generated.resources.compose_multiplatform

@Composable
@Preview
fun App() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)

    ) {
        Column(

            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),

            ) {
            Text(
                text = "About Rakib Hasan Apon",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()


                )

            Text(
                modifier = Modifier.fillMaxWidth(),
                text = "My name is MD RAKIB HASAN APON. I am a student of Computer Science and Engineering at daffodil International University",
                fontSize = 15.sp,

                )
        }

        Column  (
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)

        ){
            Text(
                text = "Programing Language Know : \n",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()

            )
            Row (
                modifier = Modifier.fillMaxWidth(),


            ){
                Text(
                    text = "1. Java \n2.C\n3.C++\n4.Kotlin\n5.Assembly",
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "1. Java \n2.C\n3.C++\n4.Kotlin\n5.Assembly",
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "1. Java \n2.C\n3.C++\n4.Kotlin\n5.Assembly",
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f)
                )

            }
        }
    }
}
