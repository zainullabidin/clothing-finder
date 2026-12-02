package com.clothingfinder.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.clothingfinder.app.ui.navigation.AppNavigation
import com.clothingfinder.app.ui.theme.ClothingFinderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.clothingfinder.app.data.AppContainer.initialize(applicationContext)
        setContent { ClothingFinderTheme { AppNavigation() } }
    }
}
