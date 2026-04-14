package org.bezsahara.kittychat.ai

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class ImageTokenEstimateInput(
    val width: Int,
    val height: Int,
    val detail: String = "auto",
)

data class CompletedUsageEstimate(
    val textInputTokens: Int,
    val imageInputTokens: Int,
    val priorContextTokens: Int,
    val outputTokens: Int,
    val inputTokens: Int,
    val totalTokens: Int,
)

// This is a local estimator, not authoritative billing data. It uses OpenAI's published
// image-metering formulas where available and otherwise falls back to conservative defaults.
fun estimateCompletedUsage(
    model: String,
    turnText: String,
    expectedOutputTokens: Int,
    images: List<ImageTokenEstimateInput> = emptyList(),
    instructions: String? = null,
    extraInputTexts: List<String> = emptyList(),
    priorContextTokens: Int = 0,
): CompletedUsageEstimate {
    val textInputTokens = buildList {
        add(turnText)
        instructions?.let(::add)
        addAll(extraInputTexts)
    }.sumOf(::estimateTextTokens)

    val imageInputTokens = images.sumOf { image ->
        estimateImageTokens(
            model = model,
            width = image.width,
            height = image.height,
            detail = image.detail,
        )
    }

    val outputTokens = expectedOutputTokens.coerceAtLeast(0)
    val inputTokens = textInputTokens + imageInputTokens + priorContextTokens.coerceAtLeast(0)

    return CompletedUsageEstimate(
        textInputTokens = textInputTokens,
        imageInputTokens = imageInputTokens,
        priorContextTokens = priorContextTokens.coerceAtLeast(0),
        outputTokens = outputTokens,
        inputTokens = inputTokens,
        totalTokens = inputTokens + outputTokens,
    )
}

fun estimateTextTokens(text: String): Int {
    if (text.isBlank()) {
        return 0
    }
    return ceil(text.length / 4.0).toInt()
}

fun estimateImageTokens(
    model: String,
    width: Int,
    height: Int,
    detail: String = "auto",
): Int {
    require(width > 0) { "Image width must be positive" }
    require(height > 0) { "Image height must be positive" }

    val normalizedDetail = detail.lowercase()

    return when (val pricing = visionPricingFor(model)) {
        is VisionPricing.TileBased -> estimateTileBasedImageTokens(width, height, normalizedDetail, pricing)
        is VisionPricing.PatchBased -> estimatePatchBasedImageTokens(width, height, normalizedDetail, pricing)
    }
}

private sealed interface VisionPricing {
    data class TileBased(
        val baseTokens: Int,
        val tileTokens: Int,
    ) : VisionPricing

    data class PatchBased(
        val lowDetailPatches: Int,
        val highPatchBudget: Int,
        val highMaxDimension: Int,
        val originalPatchBudget: Int?,
        val originalMaxDimension: Int?,
        val multiplier: Double,
    ) : VisionPricing
}

private fun visionPricingFor(model: String): VisionPricing {
    val normalized = model.lowercase()
    return when {
        normalized.startsWith("gpt-5.4-mini") ||
            normalized.startsWith("gpt-5-mini") ||
            normalized.startsWith("gpt-5.2") ||
            normalized.startsWith("gpt-5.3-codex") ||
            normalized.startsWith("gpt-5-codex-mini") ||
            normalized.startsWith("gpt-5.1-codex-mini") ||
            normalized.startsWith("gpt-5.2-codex") ||
            normalized.startsWith("gpt-5.2-chat-latest") ||
            normalized.startsWith("gpt-4.1-mini") ->
            VisionPricing.PatchBased(
                lowDetailPatches = 256,
                highPatchBudget = 1536,
                highMaxDimension = 2048,
                originalPatchBudget = null,
                originalMaxDimension = null,
                multiplier = 1.62,
            )

        normalized.startsWith("gpt-5.4-nano") ||
            normalized.startsWith("gpt-5-nano") ||
            normalized.startsWith("gpt-4.1-nano") ->
            VisionPricing.PatchBased(
                lowDetailPatches = 256,
                highPatchBudget = 1536,
                highMaxDimension = 2048,
                originalPatchBudget = null,
                originalMaxDimension = null,
                multiplier = 2.46,
            )

        normalized.startsWith("o4-mini") ->
            VisionPricing.PatchBased(
                lowDetailPatches = 256,
                highPatchBudget = 1536,
                highMaxDimension = 2048,
                originalPatchBudget = null,
                originalMaxDimension = null,
                multiplier = 1.72,
            )

        normalized.startsWith("gpt-5.4") ->
            VisionPricing.PatchBased(
                lowDetailPatches = 256,
                highPatchBudget = 2500,
                highMaxDimension = 2048,
                originalPatchBudget = 10000,
                originalMaxDimension = 6000,
                multiplier = 1.0,
            )

        normalized.startsWith("gpt-5") || normalized.startsWith("gpt-5-chat-latest") ->
            VisionPricing.TileBased(baseTokens = 70, tileTokens = 140)

        normalized.startsWith("gpt-4o-mini") ->
            VisionPricing.TileBased(baseTokens = 2833, tileTokens = 5667)

        normalized.startsWith("gpt-4o") ||
            normalized.startsWith("gpt-4.1") ||
            normalized.startsWith("gpt-4.5") ->
            VisionPricing.TileBased(baseTokens = 85, tileTokens = 170)

        normalized.startsWith("o1") ||
            normalized.startsWith("o3") ->
            VisionPricing.TileBased(baseTokens = 75, tileTokens = 150)

        normalized.startsWith("computer-use-preview") ->
            VisionPricing.TileBased(baseTokens = 65, tileTokens = 129)

        else -> VisionPricing.TileBased(baseTokens = 70, tileTokens = 140)
    }
}

private fun estimateTileBasedImageTokens(
    width: Int,
    height: Int,
    detail: String,
    pricing: VisionPricing.TileBased,
): Int {
    if (detail == "low") {
        return pricing.baseTokens
    }

    val squareFitted = fitWithin(width.toDouble(), height.toDouble(), 2048.0)
    val shortestSide = min(squareFitted.first, squareFitted.second)
    val scaleToShortest = 768.0 / shortestSide
    val resizedWidth = squareFitted.first * scaleToShortest
    val resizedHeight = squareFitted.second * scaleToShortest
    val tiles = ceil(resizedWidth / 512.0).toInt() * ceil(resizedHeight / 512.0).toInt()
    return pricing.baseTokens + tiles * pricing.tileTokens
}

private fun estimatePatchBasedImageTokens(
    width: Int,
    height: Int,
    detail: String,
    pricing: VisionPricing.PatchBased,
): Int {
    if (detail == "low") {
        return (pricing.lowDetailPatches * pricing.multiplier).roundToInt()
    }

    val wantsOriginal = detail == "original" && pricing.originalPatchBudget != null && pricing.originalMaxDimension != null
    val patchBudget = if (wantsOriginal) pricing.originalPatchBudget else pricing.highPatchBudget
    val maxDimension = if (wantsOriginal) pricing.originalMaxDimension else pricing.highMaxDimension

    val bounded = fitWithin(width.toDouble(), height.toDouble(), maxDimension.toDouble())
    val boundedWidth = bounded.first
    val boundedHeight = bounded.second

    val originalPatchCount = ceil(boundedWidth / 32.0).toInt() * ceil(boundedHeight / 32.0).toInt()
    val patchCount = if (originalPatchCount <= patchBudget) {
        originalPatchCount
    } else {
        val shrinkFactor = sqrt((32.0 * 32.0 * patchBudget) / (boundedWidth * boundedHeight))
        val widthFactor = floor(boundedWidth * shrinkFactor / 32.0) / (boundedWidth * shrinkFactor / 32.0)
        val heightFactor = floor(boundedHeight * shrinkFactor / 32.0) / (boundedHeight * shrinkFactor / 32.0)
        val adjustedShrinkFactor = shrinkFactor * min(widthFactor, heightFactor)
        val resizedWidth = floor(boundedWidth * adjustedShrinkFactor).toInt().coerceAtLeast(32)
        val resizedHeight = floor(boundedHeight * adjustedShrinkFactor).toInt().coerceAtLeast(32)
        ceil(resizedWidth / 32.0).toInt() * ceil(resizedHeight / 32.0).toInt()
    }

    return (patchCount.coerceAtMost(patchBudget) * pricing.multiplier).roundToInt()
}

private fun fitWithin(width: Double, height: Double, maxDimension: Double): Pair<Double, Double> {
    val largestSide = maxOf(width, height)
    if (largestSide <= maxDimension) {
        return width to height
    }

    val scale = maxDimension / largestSide
    return width * scale to height * scale
}
