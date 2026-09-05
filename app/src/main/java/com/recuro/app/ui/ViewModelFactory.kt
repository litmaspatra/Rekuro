package com.recuro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/** Wraps a plain lambda as a ViewModelProvider.Factory, so each screen doesn't
 *  need its own hand-written Factory class (RecuroApplication already provides
 *  the repositories these lambdas close over). */
class SimpleViewModelFactory<T : ViewModel>(private val create: () -> T) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = create() as VM
}
