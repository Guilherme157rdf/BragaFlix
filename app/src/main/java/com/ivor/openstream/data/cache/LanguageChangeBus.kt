package com.ivor.openstream.data.cache

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Fires whenever the app language changes so cached metadata can be dropped. */
@Singleton
class LanguageChangeBus @Inject constructor() {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val events: SharedFlow<Unit> = _events

    fun notifyChanged() {
        _events.tryEmit(Unit)
    }
}
