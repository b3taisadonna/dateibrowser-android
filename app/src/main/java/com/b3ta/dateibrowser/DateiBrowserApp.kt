package com.b3ta.dateibrowser

import android.app.Application
import com.b3ta.dateibrowser.core.data.SettingsRepository
import com.b3ta.dateibrowser.core.fs.ArchiveManager
import com.b3ta.dateibrowser.core.fs.FileRepository
import com.b3ta.dateibrowser.core.fs.TrashManager

class DateiBrowserApp : Application() {

    lateinit var settings: SettingsRepository
        private set
    lateinit var files: FileRepository
        private set
    lateinit var trash: TrashManager
        private set
    lateinit var archives: ArchiveManager
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepository(this)
        files = FileRepository(this)
        trash = TrashManager(this)
        archives = ArchiveManager(files)
    }
}
