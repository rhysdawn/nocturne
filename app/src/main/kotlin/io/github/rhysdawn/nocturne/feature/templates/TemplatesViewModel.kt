package io.github.rhysdawn.nocturne.feature.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.rhysdawn.nocturne.AppContainer
import io.github.rhysdawn.nocturne.domain.model.RepeatType
import io.github.rhysdawn.nocturne.domain.model.Template
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TemplatesViewModel(private val c: AppContainer) : ViewModel() {
    val templates: StateFlow<List<Template>> = c.templates.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(
        id: Long,
        title: String,
        subject: String?,
        repeatType: RepeatType,
        weekdays: Set<Int>,
        estimateMinutes: Int?,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            c.templates.save(
                Template(
                    id = id,
                    title = title.trim(),
                    subject = subject,
                    repeatType = repeatType,
                    weekdays = weekdays,
                    estimateMinutes = estimateMinutes,
                    archived = false,
                ),
            )
        }
    }

    fun archive(id: Long) = viewModelScope.launch { c.templates.archive(id) }

    fun delete(id: Long) = viewModelScope.launch { c.templates.delete(id) }
}
