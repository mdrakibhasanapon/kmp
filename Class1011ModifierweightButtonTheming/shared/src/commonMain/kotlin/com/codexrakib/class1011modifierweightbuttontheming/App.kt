package com.codexrakib.class1011modifierweightbuttontheming

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource

import class1011modifierweightbuttontheming.shared.generated.resources.Res
import class1011modifierweightbuttontheming.shared.generated.resources.compose_multiplatform
import class1011modifierweightbuttontheming.shared.generated.resources.hiconctf

@Composable
@Preview
fun App() {
    MaterialTheme {
        Column( //------->Column Start Here<------------
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(10.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally

        ) {//------->Column Element<----------
            Text( //----->Text start<---------
                text = "About Bangladesh",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Green,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Yellow)


            )//----->Text start<--------------

            Spacer(modifier = Modifier.size(10.dp))


            Image(
                painter = painterResource(Res.drawable.hiconctf),
                contentDescription = "Bangladesh Image",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(15.dp))
            )
            Spacer(modifier = Modifier.size(10.dp))

            Row( //--------->Row Start Here<---------------
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.LightGray)
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)



            ) {

                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ){
                    Icon(
                        painter = painterResource(Res.drawable.compose_multiplatform),
                        contentDescription = "logo",
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(modifier = Modifier.size(5.dp))
                    Text("Button")

                }

                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Unspecified,
                        contentColor = Color.White

                    ),

                    modifier = Modifier.weight(1f)

                ){
                    Icon(
                        painter = painterResource(Res.drawable.compose_multiplatform),
                        contentDescription ="Logo",
                        modifier = Modifier.size(ButtonDefaults.IconSize),

                    )
                    Spacer(modifier = Modifier.size(5.dp))
                    Text("Button")
                }

                Button(
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        contentColor = Color.White,
                        containerColor = Color.Red
                    )
                ){
                    Icon(
                        painter = painterResource(Res.drawable.compose_multiplatform),
                        contentDescription = "logo",
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.size(5.dp))
                    Text("Button")

                }



            } //--------->Row End Here<---------------

            Spacer(modifier = Modifier.size(10.dp))
            Text(
                text = """
                    |দক্ষিণ এশিয়ার একটি স্বাধীন, সার্বভৌম ও অপার সম্ভাবনাময় রাষ্ট্র বাংলাদেশ, যার সাংবিধানিক নাম গণপ্রজাতন্ত্রী বাংলাদেশ। ১৯৭১ সালের মহান মুক্তিযুদ্ধে দীর্ঘ নয় মাস রক্তক্ষয়ী সংগ্রাম, ত্রিশ লক্ষ শহীদের আত্মত্যাগ এবং দুই লক্ষ মা-বোনের সম্ভ্রমের বিনিময়ে আমরা এই স্বাধীনতা অর্জন করি এবং ১৬ ডিসেম্বর চূড়ান্ত বিজয় লাভ করি। এর পূর্বে ১৯৫২ সালের ভাষা আন্দোলনের শহীদদের আত্মত্যাগের বিনিময়ে বাংলা রাষ্ট্রভাষার মর্যাদা লাভ করে, যার আন্তর্জাতিক স্বীকৃতিস্বরূপ ২১ ফেব্রুয়ারি আজ বিশ্বব্যাপী আন্তর্জাতিক মাতৃভাষা দিবস হিসেবে পালিত হয়। প্রায় ১ লক্ষ ৪৮ হাজার ৪৬০ বর্গকিলোমিটার আয়তনের এই দেশে প্রায় ১৭ কোটি মানুষের বসবাস এবং দেশের রাজধানী ঢাকা। ভৌগোলিকভাবে বাংলাদেশ একটি উর্বর ব-দ্বীপ অঞ্চল, যার বুক চিরে বয়ে গেছে পদ্মা, মেঘনা, যমুনা, ব্রহ্মপুত্র ও কর্ণফুলীসহ অসংখ্য নদ-নদী।
                    |এই নদীগুলো এদেশের মাটিকে সুজলা-সুফলা ও শস্য-শ্যামলা করে তুলেছে এবং মানুষের জীবন ও জীবিকার সঙ্গে ওতপ্রোতভাবে জড়িয়ে আছে। গ্রীষ্ম, বর্ষা, শরৎ, হেমন্ত, শীত ও বসন্ত—এই ছয়টি ঋতুর বৈচিত্র্যময় পালাবদল বাংলাদেশকে দিয়েছে এক অনন্য প্রাকৃতিক সৌন্দর্য। পৃথিবীর বৃহত্তম ম্যানগ্রোভ বন সুন্দরবন এবং এর রয়্যাল বেঙ্গল টাইগার, বিশ্বের দীর্ঘতম প্রাকৃতিক সমুদ্রসৈকত কক্সবাজার, কুয়াকাটা, সেন্ট মার্টিন দ্বীপ, পার্বত্য চট্টগ্রামের সবুজ পাহাড় এবং সিলেটের চা-বাগান এদেশকে বিশ্বপর্যটকদের কাছে আকর্ষণীয় করে তুলেছে। ঐতিহ্যগতভাবে কৃষিপ্রধান দেশ হওয়ায় ধান, পাট, চা, আলু ও নানারকম ফলমূল এদেশের অর্থনীতির মূল ভিত্তি হিসেবে কাজ করে। তবে সময়ের সাথে সাথে বাংলাদেশ শিল্প ও সেবা খাতেও ব্যাপক উন্নতি সাধন করেছে।
                    |বর্তমানে তৈরি পোশাক শিল্প রপ্তানিতে বাংলাদেশ বিশ্বে অন্যতম শীর্ষ অবস্থানে রয়েছে, যা দেশের বৈদেশিক মুদ্রা অর্জনের প্রধান উৎস। এর পাশাপাশি প্রবাসী বাংলাদেশিদের পাঠানো রেমিট্যান্স, ওষুধ শিল্প, চামড়া শিল্প, জাহাজ নির্মাণ এবং তথ্যপ্রযুক্তি খাতে দেশ উল্লেখযোগ্য অগ্রগতি অর্জন করেছে। পদ্মা বহুমুখী সেতু, ঢাকার মেট্রোরেল, কর্ণফুলী টানেল এবং রূপপুর পারমাণবিক বিদ্যুৎ কেন্দ্রের মতো মেগা প্রকল্পগুলো দেশের অবকাঠামোগত উন্নয়ন ও অর্থনৈতিক প্রবৃদ্ধিতে নতুন মাত্রা যোগ করেছে। সাংস্কৃতিক দিক থেকেও বাংলাদেশ অত্যন্ত সমৃদ্ধ ও বৈচিত্র্যময়। পহেলা বৈশাখ, নবান্ন উৎসব, বসন্ত বরণ এবং ঈদ, দুর্গাপূজা, বুদ্ধ পূর্ণিমা ও বড়দিনের মতো ধর্মীয় উৎসবগুলো এদেশের মানুষের মধ্যে সাম্প্রদায়িক সম্প্রীতি ও ভ্রাতৃত্ববোধ সুদৃঢ় করে।
                    |রবীন্দ্রনাথ ঠাকুর, কাজী নজরুল ইসলাম, জীবনানন্দ দাশ এবং জসীমউদ্‌দীনের মতো কালজয়ী সাহিত্যিকদের সৃষ্টি বাংলা সাহিত্য ও সংস্কৃতিকে বিশ্বদরবারে মহিমান্বিত করেছে। এদেশের মানুষ অত্যন্ত সহজ-সরল, পরিশ্রমী এবং অতিথিপরায়ণ, যারা যেকোনো সংকটে একে অপরের পাশে দাঁড়ায়। অবশ্য আমাদের দেশে অতিরিক্ত জনসংখ্যা, দারিদ্র্য, বেকারত্ব, দুর্নীতি এবং জলবায়ু পরিবর্তনজনিত প্রাকৃতিক দুর্যোগের মতো কিছু গুরুতর চ্যালেঞ্জ রয়েছে। বিশেষ করে বৈশ্বিক উষ্ণায়নের ফলে ঘূর্ণিঝড়, বন্যা ও নদীভাঙন এদেশের মানুষের জীবনযাত্রায় নেতিবাচক প্রভাব ফেলছে। তবুও এদেশের অদম্য কর্মস্পৃহা, শিক্ষার প্রসার, নারীর ক্ষমতায়ন এবং তরুণ প্রজন্মের মেধা ও সৃজনশীলতাকে কাজে লাগিয়ে সকল বাধা অতিক্রম করা সম্ভব। পরিশেষে বলা যায়, প্রাকৃতিক সৌন্দর্য, গৌরবময় ইতিহাস ও মানুষের অসীম সম্ভাবনায় ভরপুর এই বাংলাদেশ আমাদের পরম গর্ব ও ভালোবাসার স্থান, যাকে একটি উন্নত, সুখী ও সমৃদ্ধ রাষ্ট্র হিসেবে গড়ে তোলা প্রতিটি নাগরিকের পবিত্র দায়িত্ব।
                """.trimMargin(),

                fontSize = 15.sp,
                textAlign = TextAlign.Justify,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.Yellow).padding(10.dp)
            )

        } //------->Column end Here<------------
    }
}
