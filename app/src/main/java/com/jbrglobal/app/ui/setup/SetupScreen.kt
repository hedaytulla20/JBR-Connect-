package com.jbrglobal.app.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jbrglobal.app.core.JbrColors

/**
 * Shown when the APK was built without the real Firebase configuration. The app never
 * pretends to be live: it explains exactly what to do instead of showing fake products.
 */
@Composable
fun SetupScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .background(JbrColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(JbrColors.Orange),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp)) }
            Spacer(Modifier.width(9.dp))
            Text("JBR GLOBAL", fontSize = 20.sp, fontWeight = FontWeight.Black, color = JbrColors.Navy)
        }

        Spacer(Modifier.height(20.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(18.dp)
        ) {
            Text("Firebase is not connected yet", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy)
            Spacer(Modifier.height(8.dp))
            Text(
                "This build was compiled without your google-services.json, so the app cannot load your real products, orders or pages. No demo data is shown on purpose.",
                fontSize = 13.sp,
                color = JbrColors.Muted,
                lineHeight = 19.sp,
            )
            Spacer(Modifier.height(16.dp))
            Text("Connect your existing Firebase project", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
            Spacer(Modifier.height(8.dp))
            Step("1", "Open the Firebase Console and select your existing JBR GLOBAL project.")
            Step("2", "Project settings > Your apps > Add app > Android. Package name: com.jbrglobal.app")
            Step("3", "Download google-services.json from that screen.")
            Step("4", "Put the file at app/google-services.json in the repository, or paste its full JSON into the GOOGLE_SERVICES_JSON GitHub secret.")
            Step("5", "Re-run the Build APK workflow and install the new APK.")
            Spacer(Modifier.height(10.dp))
            Text(
                "Full walkthrough: SETUP_FIREBASE.md in the repository (includes doing this from an Android phone).",
                fontSize = 12.sp,
                color = JbrColors.Muted,
            )
        }
    }
}

@Composable
private fun Step(number: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        androidx.compose.foundation.layout.Box(
            Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(JbrColors.Cream),
            contentAlignment = Alignment.Center,
        ) { Text(number, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = JbrColors.Orange) }
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 13.sp, color = JbrColors.Navy, lineHeight = 18.sp)
    }
}
