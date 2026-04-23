package com.dibs.netherttc

import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class MainViewModel : ViewModel() {

    var sourcePath by mutableStateOf<File?>(null)
    var destPath by mutableStateOf<File?>(null)
    var isProcessing by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var status by mutableStateOf("Select Texture folder to begin.")
    var currentFileProcessing by mutableStateOf("")
    var isFinished by mutableStateOf(false)

    private var conversionJob: Job? = null

    fun setSourceDirectory(file: File) {
        sourcePath = file
        val currentDestParent = destPath?.parentFile ?: file.parentFile
        updateDestination(currentDestParent)
        status = "Source: ${file.name}"
        isFinished = false
    }

    fun setDestinationDirectory(parentFolder: File) {
        updateDestination(parentFolder)
    }

    private fun updateDestination(parentFolder: File?) {
        val source = sourcePath
        if (source != null && parentFolder != null) {
            destPath = File(parentFolder, "${source.name}_Nether")
        } else if (parentFolder != null) {
            destPath = parentFolder
        }
    }

    fun startConversion() {
        val source = sourcePath ?: return
        val dest = destPath ?: return

        isProcessing = true
        isFinished = false
        progress = 0f
        status = "Analyzing..."

        conversionJob = viewModelScope.launch {
            try {
                val (total, converted) = executeConversion(source, dest)
                isFinished = true
                status = if (converted > 0) {
                    "Successfully mirrored $total files ($converted converted)"
                } else if (total > 0) {
                    "All $total textures were already NetherSX2 compatible!"
                } else {
                    "Couldn't find textures to convert!"
                }
            } catch (e: CancellationException) {
                status = "Conversion stopped by user"
                isFinished = false
            } finally {
                isProcessing = false
                currentFileProcessing = ""
                conversionJob = null
            }
        }
    }

    fun stopConversion() {
        conversionJob?.cancel()
    }

    private suspend fun executeConversion(source: File, dest: File): Pair<Int, Int> =
        withContext(Dispatchers.IO) {
            val allFiles = source.walkTopDown().filter { it.isFile }.toList()
            if (allFiles.isEmpty()) return@withContext 0 to 0

            val total = allFiles.size
            val counter = AtomicInteger(0)
            val convertedCounter = AtomicInteger(0)
            val pattern = Regex("-([0-9a-fA-F]{8})(\\.(?:png|dds))$")

            val createdDirs = ConcurrentHashMap<String, Boolean>()
            val sourcePathLen = source.absolutePath.length

            coroutineScope {
                val cores = Runtime.getRuntime().availableProcessors()
                val dispatcher = Dispatchers.IO.limitedParallelism(cores * 2)

                allFiles.chunked(maxOf(1, total / (cores * 2))).forEach { chunk ->
                    launch(dispatcher) {
                        for (file in chunk) {
                            if (!isActive) break

                            val relativePath = file.absolutePath.substring(sourcePathLen)
                            val fileName = file.name

                            val match = pattern.find(fileName)
                            var newName = fileName

                            if (match != null) {
                                val hex = match.groupValues[1]
                                val ext = match.groupValues[2]
                                val originalVal = hex.toLong(16)

                                if (((originalVal shr 12) and 0xFL) <= 2) {
                                    val newVal = (originalVal + 0x4000) and 0xFFFFFFFFL
                                    val matchEnd = match.range.last + 1
                                    newName = fileName.replaceRange(
                                        match.range.first + 1,
                                        matchEnd - ext.length,
                                        newVal.toString(16).padStart(8, '0')
                                    )
                                    convertedCounter.incrementAndGet()
                                }
                            }

                            val targetFile =
                                File(dest, relativePath.replaceAfterLast(File.separator, newName))

                            targetFile.parentFile?.let { parent ->
                                val path = parent.absolutePath
                                if (createdDirs.putIfAbsent(path, true) == null) {
                                    parent.mkdirs()
                                }
                            }

                            try {
                                FileInputStream(file).use { fis ->
                                    FileOutputStream(targetFile).use { fos ->
                                        val inChannel = fis.channel
                                        val outChannel = fos.channel
                                        inChannel.transferTo(0, inChannel.size(), outChannel)
                                    }
                                }
                            } catch (_: Exception) {
                            } finally {
                                val curr = counter.incrementAndGet()
                                if (curr % 25 == 0 || curr == total) {
                                    withContext(Dispatchers.Main) {
                                        progress = curr.toFloat() / total
                                        currentFileProcessing = fileName
                                    }
                                }
                            }
                        }
                    }
                }
            }
            total to convertedCounter.get()
        }

    var currentPickerDir: File by mutableStateOf(Environment.getExternalStorageDirectory())
    var pickerFiles by mutableStateOf<List<File>>(emptyList())
    var isLoadingFiles by mutableStateOf(false)

    fun navigateTo(newDir: File) {
        currentPickerDir = newDir
        refreshFiles()
    }

    fun createFolder(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val newFolder = File(currentPickerDir, name)
            if (!newFolder.exists()) {
                newFolder.mkdirs()
                refreshFiles()
            }
        }
    }

    private fun refreshFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            isLoadingFiles = true
            val files = currentPickerDir.listFiles()
                ?.sortedWith(compareBy({ !it.isDirectory }, { it.name })) ?: emptyList()
            withContext(Dispatchers.Main) {
                pickerFiles = files
                isLoadingFiles = false
            }
        }
    }
}
