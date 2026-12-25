package com.codexrakib.webscraping.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberUserDataStore(): UserDataStore = remember { InMemoryUserDataStore() }
