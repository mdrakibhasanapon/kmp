package com.codexrakib.class_1009_practice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource

import class1009practice.shared.generated.resources.Res
import class1009practice.shared.generated.resources.bangladesh
import class1009practice.shared.generated.resources.compose_multiplatform

@Composable
@Preview
fun App() {
    MaterialTheme {
        Column (
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ){
            Text(
                text = "About Bangladesh",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0E55EF)//color = Color.Red
            )

            Spacer(modifier = Modifier.size(10.dp))

            Image(
                painter = painterResource(Res.drawable.bangladesh),
                contentDescription = "Bangladesh",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(250.dp)
            )
             Spacer(modifier = Modifier.size(10.dp))
            Text(
                text = "বাংলাদেশ দক্ষিণ এশিয়ার একটি সুন্দর ও স্বাধীন সার্বভৌম রাষ্ট্র, যার সাংবিধানিক নাম গণপ্রজাতন্ত্রী বাংলাদেশ। ১৯৭১ সালে দীর্ঘ নয় মাসের মুক্তিযুদ্ধের মাধ্যমে আমরা স্বাধীনতা অর্জন করি এবং ১৬ ডিসেম্বর বিজয় লাভ করি। আমাদের মাতৃভাষা বাংলা, আর ১৯৫২ সালের ভাষা আন্দোলনের শহীদদের আত্মত্যাগের স্বীকৃতিস্বরূপ ২১ ফেব্রুয়ারি আজ আন্তর্জাতিক মাতৃভাষা দিবস হিসেবে পালিত হয়। এদেশের রাজধানী ঢাকা এবং দেশের আয়তন প্রায় ১ লক্ষ ৪৮ হাজার বর্গকিলোমিটার। পদ্মা, মেঘনা, যমুনা ও কর্ণফুলীসহ অসংখ্য নদ-নদী এদেশকে উর্বর করেছে এবং ছয়টি ঋতু বাংলাদেশকে দিয়েছে বৈচিত্র্যময় রূপ। বিশ্বের বৃহত্তম ম্যানগ্রোভ বন সুন্দরবন এবং দীর্ঘতম প্রাকৃতিক সমুদ্র সৈকত কক্সবাজার আমাদের গর্ব। কৃষিনির্ভর অর্থনীতির পাশাপাশি তৈরি পোশাক শিল্প, রেমিট্যান্স ও তথ্যপ্রযুক্তিতে বাংলাদেশ এগিয়ে চলেছে। নানা সীমাবদ্ধতা থাকলেও সহজ-সরল মানুষ, সমৃদ্ধ সংস্কৃতি আর সম্ভাবনায় ভরপুর এই বাংলাদেশ আমাদের পরম আপন।\n"+"দক্ষিণ এশিয়ার একটি স্বাধীন ও সার্বভৌম রাষ্ট্র বাংলাদেশ, যার সাংবিধানিক নাম গণপ্রজাতন্ত্রী বাংলাদেশ। ১৯৭১ সালের মহান মুক্তিযুদ্ধে ত্রিশ লক্ষ শহীদের আত্মত্যাগের বিনিময়ে আমরা এই স্বাধীনতা অর্জন করি এবং ১৬ ডিসেম্বর বিজয় লাভ করি। এর আগে ১৯৫২ সালের ভাষা আন্দোলনের মাধ্যমে বাংলা রাষ্ট্রভাষার মর্যাদা পায়, যার স্বীকৃতিস্বরূপ ২১ ফেব্রুয়ারি আজ আন্তর্জাতিক মাতৃভাষা দিবস হিসেবে বিশ্বব্যাপী পালিত হয়। প্রায় ১ লক্ষ ৪৮ হাজার ৪৬০ বর্গকিলোমিটার আয়তনের এই দেশে প্রায় ১৭ কোটি মানুষের বসবাস। পদ্মা, মেঘনা, যমুনা ও ব্রহ্মপুত্রসহ অসংখ্য নদ-নদী এদেশের মাটিকে সুজলা-সুফলা ও উর্বর করেছে। ছয়টি ঋতুর বৈচিত্র্যময় প্রকৃতি, পৃথিবীর বৃহত্তম ম্যানগ্রোভ বন সুন্দরবন, দীর্ঘতম প্রাকৃতিক সমুদ্রসৈকত কক্সবাজার এবং পার্বত্য চট্টগ্রামের সবুজ পাহাড় এদেশকে অপরূপ সৌন্দর্যে সাজিয়েছে। ঐতিহ্যগতভাবে কৃষিনির্ভর হলেও বর্তমানে তৈরি পোশাক শিল্প, প্রবাসী আয়, ওষুধ শিল্প এবং তথ্যপ্রযুক্তি খাতে বাংলাদেশ উল্লেখযোগ্য অগ্রগতি অর্জন করেছে। সাম্প্রদায়িক সম্প্রীতি, সমৃদ্ধ লোকসংস্কৃতি ও আতিথেয়তা এদেশের মানুষের অন্যতম বৈশিষ্ট্য। দারিদ্র্য, প্রাকৃতিক দুর্যোগ ও দুর্নীতির মতো কিছু চ্যালেঞ্জ থাকলেও অদম্য কর্মস্পৃহা ও তরুণ প্রজন্মের মেধাকে কাজে লাগিয়ে বাংলাদেশ একটি উন্নত ও সমৃদ্ধ রাষ্ট্র হিসেবে এগিয়ে যাওয়ার অপার সম্ভাবনা ধারণ করে।",
                fontSize = 15.sp,
                color = Color.Red
            )
        }
    }
}
