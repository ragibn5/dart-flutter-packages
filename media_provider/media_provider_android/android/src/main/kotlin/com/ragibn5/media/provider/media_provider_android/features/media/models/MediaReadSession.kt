package com.ragibn5.media.provider.media_provider_android.features.media.models

import android.annotation.SuppressLint
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.io.BufferedInputStream
import java.nio.channels.FileChannel

@SuppressLint("UnsafeOptInUsageError")
@Serializable
internal class MediaReadSession(
    val sessionId: String,
    val contentUri: String,
    val sizeInBytes: Long?,
    val isSeekable: Boolean,
) {
    @Transient
    var channel: FileChannel? = null
    @Transient
    var stream: BufferedInputStream? = null
}