package com.codexrakib.class1015placeholdererror

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource

import class1015placeholdererror.shared.generated.resources.Res
import class1015placeholdererror.shared.generated.resources.compose_multiplatform
import class1015placeholdererror.shared.generated.resources.img
import class1015placeholdererror.shared.generated.resources.img_1
import coil3.compose.AsyncImage

@Composable
@Preview
fun App() {
    MaterialTheme {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .fillMaxSize()
                .padding(10.dp)
        ) {

            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                elevation = CardDefaults.elevatedCardElevation(
                    defaultElevation = 5.dp
                ),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = Color.White
                )
            ) {

                Box(
                    modifier = Modifier.fillMaxSize()
                ){
                    AsyncImage(
                        modifier = Modifier.fillMaxSize(),
                        model = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcT4W5se-3sXcI-CuvSm5GbPoSk655stnvqEeWyX1M79KA&s=10",
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        error = painterResource(Res.drawable.img),
                        placeholder = painterResource(Res.drawable.img_1),

                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.6f)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(15.dp)

                    ) {

                        Text(
                            text = "Layered Composition",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = """The frame is divided into three distinct visual planes—darknsmooth rolling foothills in the foreground, jagged snow-covered alpine peaks in the midground, and an expansive sky occupying the upper half."""",

                            textAlign = TextAlign.Justify,
                            color = Color.White
                        )

                    }
                }

            }

        }
    }
}
