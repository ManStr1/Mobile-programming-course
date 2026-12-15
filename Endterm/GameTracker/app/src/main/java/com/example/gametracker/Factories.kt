package com.example.gametracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

inline fun <reified VM : ViewModel> appVmFactory(crossinline create: (GameTrackerApp) -> VM) =
    viewModelFactory {
        initializer {
            create(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as GameTrackerApp)
        }
    }
