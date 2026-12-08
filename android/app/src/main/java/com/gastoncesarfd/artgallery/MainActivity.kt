package com.gastoncesarfd.artgallery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.gastoncesarfd.artgallery.ui.navigation.AppNavigation
import com.gastoncesarfd.artgallery.ui.theme.ArtGalleryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as ArtApplication).container
        setContent {
            ArtGalleryTheme {
                AppNavigation(container)
            }
        }
    }
}
