package com.michaelflisar.kmpdevtools

import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension

internal data class CompileSdkVersion(
    val apiLevel: Int,
    val minorApiLevel: Int?,
)

internal fun parseCompileSdkVersion(value: String): CompileSdkVersion {
    val match = COMPILE_SDK_VERSION_PATTERN.matchEntire(value)
        ?: throw IllegalArgumentException(
            "Invalid compileSdk value '$value'. Expected an API level such as '37' or '37.1'."
        )
    val apiLevel = match.groupValues[1].toIntOrNull()
        ?: throw IllegalArgumentException("Invalid compileSdk API level in '$value'.")
    require(apiLevel > 0) { "compileSdk API level must be greater than zero in '$value'." }

    val minorText = match.groupValues[2]
    val minorApiLevel = if (minorText.isEmpty()) {
        null
    } else {
        minorText.toIntOrNull()
            ?: throw IllegalArgumentException("Invalid compileSdk minor API level in '$value'.")
    }

    return CompileSdkVersion(apiLevel, minorApiLevel)
}

internal fun CommonExtension.configureCompileSdk(value: String) {
    val parsed = parseCompileSdkVersion(value)
    val minorApiLevel = parsed.minorApiLevel
    if (minorApiLevel == null) {
        compileSdk = parsed.apiLevel
    } else {
        compileSdk {
            version = release(parsed.apiLevel) {
                this.minorApiLevel = minorApiLevel
            }
        }
    }
}

internal fun KotlinMultiplatformAndroidLibraryExtension.configureCompileSdk(value: String) {
    val parsed = parseCompileSdkVersion(value)
    val minorApiLevel = parsed.minorApiLevel
    if (minorApiLevel == null) {
        compileSdk = parsed.apiLevel
    } else {
        compileSdk {
            version = release(parsed.apiLevel) {
                this.minorApiLevel = minorApiLevel
            }
        }
    }
}

private val COMPILE_SDK_VERSION_PATTERN = Regex("""(\d+)(?:\.(\d+))?""")
