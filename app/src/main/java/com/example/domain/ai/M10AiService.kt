package com.example.domain.ai

import com.example.domain.model.AiGenerationResult
import com.example.domain.model.AiPromptContext
import kotlinx.coroutines.flow.Flow

/**
 * Clean provider-agnostic AI service interface.
 * Allows swapping between Firebase AI Logic, on-device models, or custom M10 Windows LLM bridges.
 */
interface M10AiService {
    val providerName: String

    sealed interface StreamChunk {
        data class Delta(val accumulatedText: String) : StreamChunk
        data class Completed(val result: AiGenerationResult) : StreamChunk
        data class Error(val message: String) : StreamChunk
    }

    fun streamAssist(context: AiPromptContext): Flow<StreamChunk>
}
