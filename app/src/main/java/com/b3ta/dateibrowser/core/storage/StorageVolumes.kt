package com.b3ta.dateibrowser.core.storage

import android.content.Context
import android.os.Environment
import android.os.storage.StorageManager

data class StorageVolumeInfo(
    val label: String,
    val uuid: String?,
    val isRemovable: Boolean,
    val isMounted: Boolean,
    val isPrimary: Boolean
)

/** All storage volumes the system knows about (internal, SD card, USB OTG). */
fun listStorageVolumes(context: Context): List<StorageVolumeInfo> {
    val manager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager ?: return emptyList()
    return manager.storageVolumes.mapNotNull { volume ->
        runCatching {
            StorageVolumeInfo(
                label = volume.getDescription(context),
                uuid = volume.uuid,
                isRemovable = volume.isRemovable,
                isMounted = volume.state == Environment.MEDIA_MOUNTED,
                isPrimary = volume.isPrimary
            )
        }.getOrNull()
    }
}

/** Removable, mounted volumes – USB sticks and SD cards. */
fun listRemovableVolumes(context: Context): List<StorageVolumeInfo> =
    listStorageVolumes(context).filter { it.isRemovable && it.isMounted }
