package com.dibs.netherttc

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Source
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.dibs.netherttc.ui.theme.NetherTTCTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NetherTTCTheme {
                var hasPermission by remember { mutableStateOf(checkFileAccess()) }

                DisposableEffect(this) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            hasPermission = checkFileAccess()
                        }
                    }
                    lifecycle.addObserver(observer)
                    onDispose {
                        lifecycle.removeObserver(observer)
                    }
                }

                if (hasPermission) {
                    ConverterScreen(viewModel)
                } else {
                    PermissionRequestScreen {
                        requestFileAccess()
                    }
                }
            }
        }
    }

    private fun checkFileAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val permissions = arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
            permissions.all {
                ContextCompat.checkSelfPermission(
                    this,
                    it
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    private fun requestFileAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = "package:$packageName".toUri()
                startActivity(intent)
            } catch (_: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                startActivity(intent)
            }
        } else {
            val permissions = arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
            ActivityCompat.requestPermissions(this, permissions, 100)
        }
    }
}

@Composable
fun PermissionRequestScreen(onGrantClick: () -> Unit) {
    val scrollState = rememberScrollState()
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(32.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "File Access Required",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Please tap the button below and enable the access in the settings screen.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 24.sp
            )
            Spacer(modifier = Modifier.height(48.dp))
            Button(
                onClick = onGrantClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Grant Access", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConverterScreen(viewModel: MainViewModel) {
    var isPickerVisible by remember { mutableStateOf(false) }
    var isSelectingSource by remember { mutableStateOf(true) }
    val animatedProgress by animateFloatAsState(targetValue = viewModel.progress, label = "")
    val scrollState = rememberScrollState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Nether Texture Converter",
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp
                    )
                },
                actions = {
                    if (viewModel.isFinished) {
                        IconButton(onClick = {
                            viewModel.isFinished = false
                            viewModel.status = "Select folders to begin."
                        }) {
                            Icon(Icons.Default.Refresh, null)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                DirectorySelectorCard(
                    "Source",
                    viewModel.sourcePath?.absolutePath,
                    Icons.Default.Source,
                    {
                        isSelectingSource = true
                        viewModel.navigateTo(Environment.getExternalStorageDirectory())
                        isPickerVisible = true
                    },
                    !viewModel.isProcessing
                )
                Spacer(modifier = Modifier.height(12.dp))
                DirectorySelectorCard(
                    "Destination",
                    viewModel.destPath?.absolutePath,
                    Icons.Default.Source,
                    {
                        isSelectingSource = false
                        viewModel.navigateTo(Environment.getExternalStorageDirectory())
                        isPickerVisible = true
                    },
                    !viewModel.isProcessing
                )
                Spacer(modifier = Modifier.height(32.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AnimatedContent(viewModel.isProcessing, label = "") { processing ->
                        if (processing) ProgressIndicatorView(
                            animatedProgress,
                            viewModel.currentFileProcessing
                        )
                        else StatusDisplayView(viewModel.status, viewModel.isFinished)
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
            if (viewModel.isProcessing) {
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(bottom = 8.dp),
                    onClick = { viewModel.stopConversion() },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("STOP CONVERSION", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(bottom = 8.dp),
                    onClick = { viewModel.startConversion() },
                    shape = RoundedCornerShape(16.dp),
                    enabled = viewModel.sourcePath != null && viewModel.destPath != null
                ) {
                    Text("START", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (isPickerVisible) {
            DirectoryPicker(viewModel, {
                if (isSelectingSource) viewModel.setSourceDirectory(it) else viewModel.setDestinationDirectory(
                    it
                )
                isPickerVisible = false
            }, { isPickerVisible = false })
        }
    }
}

@Composable
fun DirectorySelectorCard(
    label: String,
    path: String?,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    path ?: "Select folder",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (path != null) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun ProgressIndicatorView(progress: Float, currentFile: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(200.dp)) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 12.dp,
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            Text(
                "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            currentFile,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@Composable
fun StatusDisplayView(status: String, isFinished: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            if (isFinished) Icons.Default.CheckCircle else Icons.Default.AutoMode,
            null,
            modifier = Modifier.size(80.dp),
            tint = if (isFinished) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary.copy(
                0.2f
            )
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            status,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryPicker(
    viewModel: MainViewModel,
    onDirectorySelected: (File) -> Unit,
    onDismiss: () -> Unit
) {
    var isCreateFolderVisible by remember { mutableStateOf(false) }
    var folderNameInput by remember { mutableStateOf("") }
    val rootPath = remember { Environment.getExternalStorageDirectory().canonicalPath }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false)
    ) {
        BackHandler(enabled = true) {
            val current = viewModel.currentPickerDir.canonicalPath
            if (current != rootPath) {
                val parent = viewModel.currentPickerDir.parentFile
                if (parent != null) viewModel.navigateTo(parent)
            } else {
                onDismiss()
            }
        }

        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Scaffold(
                topBar = {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    null
                                )
                            }
                            Text(
                                "Select Directory",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                isCreateFolderVisible = true
                            }) {
                                Icon(
                                    Icons.Default.CreateNewFolder,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(0.3f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                viewModel.currentPickerDir.absolutePath,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                bottomBar = {
                    Surface(tonalElevation = 2.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .navigationBarsPadding()
                        ) {
                            OutlinedButton(
                                modifier = Modifier.weight(1f),
                                onClick = onDismiss
                            ) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(16.dp))
                            Button(
                                modifier = Modifier.weight(1f),
                                onClick = { onDirectorySelected(viewModel.currentPickerDir) }) {
                                Text(
                                    "Select Folder"
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()) {
                    if (viewModel.isLoadingFiles) CircularProgressIndicator(
                        modifier = Modifier.align(
                            Alignment.Center
                        )
                    )
                    else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            if (viewModel.currentPickerDir.parentFile != null && viewModel.currentPickerDir.canonicalPath != rootPath) {
                                item {
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                "..",
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        leadingContent = {
                                            Icon(
                                                Icons.AutoMirrored.Filled.DriveFileMove,
                                                null
                                            )
                                        },
                                        modifier = Modifier.clickable {
                                            viewModel.navigateTo(
                                                viewModel.currentPickerDir.parentFile!!
                                            )
                                        }
                                    )
                                }
                            }
                            items(viewModel.pickerFiles, key = { it.absolutePath }) { file ->
                                ListItem(
                                    headlineContent = { Text(file.name) },
                                    leadingContent = {
                                        Icon(
                                            if (file.isDirectory) Icons.Default.Folder else Icons.AutoMirrored.Filled.InsertDriveFile,
                                            null,
                                            tint = if (file.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        )
                                    },
                                    modifier = Modifier.clickable {
                                        if (file.isDirectory) viewModel.navigateTo(
                                            file
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (isCreateFolderVisible) {
        AlertDialog(
            onDismissRequest = { isCreateFolderVisible = false },
            title = { Text("New Folder") },
            text = {
                OutlinedTextField(
                    value = folderNameInput,
                    onValueChange = { folderNameInput = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (folderNameInput.isNotBlank()) {
                        viewModel.createFolder(folderNameInput)
                        isCreateFolderVisible = false
                        folderNameInput = ""
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { isCreateFolderVisible = false }) { Text("Cancel") }
            }
        )
    }
}
