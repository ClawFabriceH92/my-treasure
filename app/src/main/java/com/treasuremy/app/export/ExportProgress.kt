package com.treasuremy.app.export

import com.treasuremy.app.model.ExportResult

sealed class ExportProgress {
    data class Running(
        val stage: String,
        val currentSource: String?,
        val itemsProcessed: Int,
        val currentSizeBytes: Long
    ) : ExportProgress()

    data class Done(val result: ExportResult) : ExportProgress()
    data class Failed(val message: String) : ExportProgress()
    data object Cancelled : ExportProgress()
}
