package com.neopulsar.pic2pdf.features.help

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.neopulsar.pic2pdf.ui.navigation.Screen
import androidx.core.net.toUri

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(navController: NavController) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Help & Feedback") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Common Questions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp)
            )

            FaqItem(
                question = "Where are my generated PDFs saved?",
                answer = "Your PDFs are saved in the public 'Downloads' folder on your device's internal storage. You can access them using any file manager app."
            )
            HorizontalDivider()
            FaqItem(
                question = "Can I reorder images after selecting them?",
                answer = "Yes! On the 'Reorder & Edit' screen, simply press and hold the drag handle on the left of an image and drag it to your desired position."
            )
            HorizontalDivider()
            FaqItem(
                question = "Is my data and are my photos secure?",
                answer = "Absolutely. Pic2PDF is an offline-first app. All your images and generated PDFs are processed and stored directly on your device. Nothing is ever uploaded to our servers or any third party."
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    sendFeedbackEmail(context)
                    navController.navigate(Screen.FeedbackSuccess.route)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(56.dp)
            ) {
                Text("Send Feedback")
            }
        }
    }
}

@Composable
private fun FaqItem(question: String, answer: String) {
    var isExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = question,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Default.ExpandMore,
                contentDescription = "Toggle answer",
                modifier = Modifier.rotate(if (isExpanded) 180f else 0f)
            )
        }
        AnimatedVisibility(visible = isExpanded) {
            Text(
                text = answer,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

private fun sendFeedbackEmail(context: Context) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:".toUri() // Only email apps should handle this
        putExtra(Intent.EXTRA_EMAIL, arrayOf("support@pic2pdf.app")) // TODO: Use real support email
        putExtra(Intent.EXTRA_SUBJECT, "Pic2PDF Feedback (Version 1.0.0)") // TODO: Use real version
    }
    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
    }
}