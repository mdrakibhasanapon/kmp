package com.codexrakib.cardandfunctionpractice

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cardandfunctionpractice.shared.generated.resources.Res
import cardandfunctionpractice.shared.generated.resources.compose_multiplatform
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
@Preview
fun myCard(
    title: String = "Title",
    subTitle: String = "subTitle",
    image: DrawableResource = Res.drawable.compose_multiplatform,
    modifier: Modifier= Modifier,
){

    ElevatedCard(
        modifier=modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = Color.White,

        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 5.dp
        )

    ) {

        Row(

            modifier= Modifier.padding(5.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically

        ) {

            Image(
                painter = painterResource(image),
                contentDescription = "Image",
                modifier = Modifier.size(70.dp)
            )

            mySpacer()

            Column(
                modifier = Modifier.padding(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                )
                mySpacer()

                Text(
                    text = subTitle,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                )
            }


        }

    }
}

@Composable
fun mySpacer(

){
    Spacer(modifier = Modifier.size(5.dp))
}

@Composable
@Preview
fun App() {
    MaterialTheme {

        Column (
            modifier = Modifier.fillMaxSize().padding(0.dp).statusBarsPadding()
        ){
            myCard(
                title = "Shosi",
                subTitle = "KMP Developer",

            )
            mySpacer()
            myCard(
                title = "Rakib",
                subTitle = "I love You Shosi"
            )
        }

    }
}



