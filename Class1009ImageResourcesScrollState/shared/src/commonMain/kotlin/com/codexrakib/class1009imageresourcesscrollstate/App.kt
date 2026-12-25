package com.codexrakib.class1009imageresourcesscrollstate

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource

import class1009imageresourcesscrollstate.shared.generated.resources.Res
import class1009imageresourcesscrollstate.shared.generated.resources.bangladesh

@Composable
@Preview
fun App() {
    MaterialTheme{ //---materaial theme start here

        Column (  //---column start here
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ){
            Text(
                text = "About-Rakib",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.size(20.dp))
            Image(
                painter = painterResource(Res.drawable.bangladesh),
                contentDescription = "Bangladesh Image",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(250.dp)
            )
            Spacer(modifier = Modifier.size(20.dp))
            Text(
                text = "বাংলাদেশ নদীমাতৃক দেশ। তাই বাংলাদেশের প্রাচীনতম যাতায়াত পথ হিসেবে গণ্য করা হয় নৌপথ বা জলপথকে। নৌপথের নদীপথ এবং সমুদ্রপথ উভয়ই সমান গুরুত্বপূর্ণ। নদীমাতৃক দেশ হিসেবে অভ্যন্তরীণ যাতায়াত ব্যবস্থায় নদীপথ গুরুত্বপূর্ণ, তবে বহির্বিশ্বের সাথে যাতায়াত ব্যবস্থায় সমুদ্রপথ ব্যবহৃত হয়। বাংলাদেশে প্রায় ৮৪০০ কিলোমিটার দীর্ঘ অভ্যন্তরীণ নাব্য জলপথ রয়েছে। এর মধ্যে ৫৪০০ কিলোমিটার সারা বছর নৌচলাচলের জন্য উন্মুক্ত রয়েছে। অবশিষ্ট প্রায় ৩০০০ কিলোমিটার শুধু বর্ষাকালে ব্যবহৃত হয়। সাধারণত দেশের দক্ষিণ ও পূর্বাঞ্চলের নদীগুলো নৌচলাচলের জন্য বেশি উপযোগী। এ অঞ্চলেই দেশের গুরুত্বপূর্ণ নদীবন্দরগুলো অবস্থিত: ঢাকা, নারায়ণগঞ্জ, চাঁদপুর, বরিশাল, ঝালকাঠি, খুলনা প্রভৃতি। নদীপথে চলাচলকারী যাত্রীদের মধ্যে অধিকাংশই (৯৪%) নৌকা ও লঞ্চে এবং বাকিরা (৬%) স্টিমারে যাতায়াত করেন। দেশের সমুদ্রপথ মূলত ব্যবসায়-বাণিজ্যের প্রয়োজনে ব্যবহৃত হয়। বাংলাদেশের প্রধান দুইটি সমুদ্র বন্দর, চট্টগ্রাম সমুদ্র বন্দর,মোংলা সমুদ্র বন্দর এবং পায়রা সমুদ্র বন্দর একাজে ব্যবহৃত হয়। "+ "\n বাংলাদেশের স্থল যোগাযোগের মধ্যে সড়কপথ উল্লেখযোগ্য। সড়কপথের অবকাঠামো নির্মাণ এদেশের ভৌগোলিক অবস্থান ও ভৌগোলিক অবকাঠামোর মধ্যে বেশ ব্যয়বহুল। ১৯৪৭ খ্রিস্টাব্দে দেশে পাকা রাস্তার পরিমাণ ছিলো ১৯৩১.১৭ কিলোমিটার, ১৯৯৬-১৯৯৭ সালের দিকে তা দাঁড়ায় ১৭৮৮৫৯ কিলোমিটারে। ২০১০ খ্রিস্টাব্দে দেশের জাতীয় মহাসড়ক ৩৪৭৮ কিলোমিটার, আঞ্চলিক মহাসড়ক ৪২২২ কিলোমিটার এবং ফিডার/জেলা রোড ১৩২৪৮ কিলোমিটার। দেশের সড়কপথের উন্নয়নের জন্য “বাংলাদেশ সড়ক পরিবহন কর্পোরেশন” (বিআরটিসি) নামে একটি সংস্থা গঠন করা হয়েছে। সড়কপথে প্রায় সব জেলার সাথে যোগাযোগ থাকলেও অনেক ক্ষেত্রেই প্রয়োজনীয় অবকাঠামো (ব্রিজ, কালভার্ট) নির্মিত না হওয়ায় ফেরি পারাপারের প্রয়োজন পরে। সড়কপথে জেলাভিত্তিক যোগাযোগের ক্ষেত্রে বড় বড় যানবাহন যেমন: ট্রাক, বাস ব্যবহৃত হলেও আঞ্চলিক বা স্থানীয় পর্যায়ে ট্যাক্সি, সিএনজি, মিনিবাস, ট্রাক ইত্যাদি যান্ত্রিক বাহন ব্যবহৃত হয়। এছাড়াও বহু পুরাতন আমলের অযান্ত্রিক বাহন যেমন: রিকশা, গরুর গাড়ি, ঠেলাগাড়িও ব্যবহৃত হয়।",
                fontSize = 20.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF032E8D)
            )

        }  //---column end here


    } //---materaial theme start here

}
