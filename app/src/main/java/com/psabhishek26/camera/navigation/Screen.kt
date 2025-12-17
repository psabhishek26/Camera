package com.psabhishek26.camera.navigation

sealed class Screen(val route: String) {
    object Camera : Screen("camera")
}