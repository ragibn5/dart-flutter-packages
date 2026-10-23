package com.ragibn5.media.provider.media_provider_android.features.media.models

import android.annotation.SuppressLint
import android.os.ParcelFileDescriptor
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

    /**
     * Experimental: the descriptor opened for [directPath].
     */
    @Transient
    var descriptor: ParcelFileDescriptor? = null

    /**
     * Experimental: `/proc/self/fd/<n>` of [descriptor], for the Dart side to
     * open and read directly, bypassing the channel.
     *
     * Only valid in this process, and only while the session is open.
     */
    var directPath: String? = null

    /**
     * Experimental: the number of [descriptor], for the Dart side to read with
     * `pread` over FFI, without reopening the file.
     *
     * Only valid in this process, and only while the session is open.
     */
    var descriptorFd: Int? = null
}