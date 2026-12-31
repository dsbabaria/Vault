package com.docvault.app

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

private val Ink = Color(0xFF202020)
private val SurfaceDark = Color(0xFF2B2B2B)
private val Cream = Color(0xFFF2F0E9)
private val Pastels = listOf(
    Color(0xFF9ADCE4), Color(0xFFA8E8D2), Color(0xFFFFE6A1),
    Color(0xFFEBC9DE), Color(0xFFEDEAE2)
)
private val Categories = listOf("Medical Documents", "Educational Documents", "Vehicle Documents", "Personal Documents", "Other Documents")
private val CategoryIcons = listOf(Icons.Default.MedicalServices, Icons.Default.School, Icons.Default.DirectionsCar, Icons.Default.Person, Icons.Default.Description)

data class Doc(val id: String, val name: String, val uri: String, val mime: String, val owner: String, val category: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DocVaultApp(this) }
    }
}

@Composable
fun DocVaultApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("docvault", Context.MODE_PRIVATE) }
    var pin by remember { mutableStateOf(prefs.getString("pin", null)) }
    var unlocked by remember { mutableStateOf(pin == null) }
    var pinInput by remember { mutableStateOf("") }
    var docs by remember { mutableStateOf(loadDocs(context)) }
    var owner by remember { mutableStateOf("Me") }
    var category by remember { mutableStateOf<String?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf(Categories.last()) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var status by remember { mutableStateOf("") }
    var showPinSetup by remember { mutableStateOf(pin == null) }
    var newPin by remember { mutableStateOf("") }
    var backupPassword by remember { mutableStateOf("") }
    var showBackupPassword by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }

    val pickDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        selectedUri = uri
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            newCategory = Categories.last()
            showAdd = true
        }
    }
    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            try {
                val bytes = makeBackup(context, backupPassword)
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                status = "Backup saved successfully."
            } catch (e: Exception) { status = "Backup failed: ${e.message}" }
        }
        backupPassword = ""
    }
    val chooseRestore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pendingRestore = uri; showBackupPassword = true }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = SurfaceDark, primary = Color(0xFF9ADCE4),
        onBackground = Cream, onSurface = Cream, onPrimary = Ink
    )) {
        if (!unlocked) {
            PinScreen(pinInput, { pinInput = it }, {
                if (pinInput == pin) { unlocked = true; pinInput = "" } else status = "Incorrect PIN"
            }, status)
            return@MaterialTheme
        }
        if (showPinSetup) {
            PinSetupScreen(newPin, { newPin = it }, {
                if (newPin.length >= 4) {
                    prefs.edit().putString("pin", newPin).apply()
                    pin = newPin; showPinSetup = false; status = "PIN saved"
                }
            })
            return@MaterialTheme
        }

        Scaffold(containerColor = Ink, topBar = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Family Documents", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Cream)
                    Text("${docs.size} Documents", color = Color.LightGray, fontSize = 12.sp)
                }
                IconButton(onClick = { showBackupPassword = true }) { Icon(Icons.Default.Backup, "Backup and restore", tint = Cream) }
            }
        }, floatingActionButton = {
            FloatingActionButton(onClick = { pickDoc.launch(arrayOf("application/pdf", "image/*")) }, containerColor = Color.Black, contentColor = Cream) {
                Icon(Icons.Default.Add, "Add document")
            }
        }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 90.dp)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf("Me", "Spouse", "Mum", "Dad", "Child", "Shared").forEach { person ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { owner = person }) {
                                Surface(shape = RoundedCornerShape(50), color = if (owner == person) Color(0xFF9ADCE4) else SurfaceDark, modifier = Modifier.size(48.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Text(person.take(1), color = if (owner == person) Ink else Cream, fontWeight = FontWeight.Bold) }
                                }
                                Text(person, fontSize = 11.sp, color = if (owner == person) Color(0xFF9ADCE4) else Cream)
                            }
                        }
                    }
                    Text("$owner's Documents", modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 12.dp), color = Cream, fontWeight = FontWeight.Medium)
                }
                items(Categories) { cat ->
                    val count = docs.count { it.owner == owner && it.category == cat }
                    val idx = Categories.indexOf(cat)
                    CategoryCard(cat, count, Pastels[idx], CategoryIcons[idx]) { category = cat }
                }
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { backupPassword = ""; showBackupPassword = true }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Backup, null); Spacer(Modifier.width(6.dp)); Text("Backup") }
                        OutlinedButton(onClick = { chooseRestore.launch(arrayOf("application/octet-stream", "*/*")) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Restore, null); Spacer(Modifier.width(6.dp)); Text("Restore") }
                    }
                }
            }
        }

        if (category != null) {
            val list = docs.filter { it.owner == owner && it.category == category }
            AlertDialog(onDismissRequest = { category = null }, containerColor = SurfaceDark,
                title = { Text(category ?: "", color = Cream) },
                text = {
                    if (list.isEmpty()) Text("No documents yet.", color = Cream)
                    else LazyColumn { items(list) { doc ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.InsertDriveFile, null, tint = Color(0xFF9ADCE4))
                            Text(doc.name, Modifier.weight(1f).padding(start = 8.dp), color = Cream)
                            IconButton(onClick = { openDocument(context, doc) }) { Icon(Icons.Default.OpenInNew, "Open", tint = Cream) }
                            IconButton(onClick = { shareDocument(context, doc) }) { Icon(Icons.Default.Share, "Share", tint = Cream) }
                            IconButton(onClick = { docs = docs.filterNot { it.id == doc.id }; saveDocs(context, docs) }) { Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFFFA0A0)) }
                        }
                    } }
                }, confirmButton = { TextButton(onClick = { category = null }) { Text("Close") } })
        }

        if (showAdd) {
            AlertDialog(onDismissRequest = { showAdd = false; selectedUri = null }, containerColor = SurfaceDark,
                title = { Text("Add document", color = Cream) },
                text = {
                    Column {
                        OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Document name") })
                        var expanded by remember { mutableStateOf(false) }
                        Spacer(Modifier.height(10.dp))
                        Box {
                            OutlinedButton(onClick = { expanded = true }) { Text(newCategory) }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                Categories.forEach { item ->
                                    DropdownMenuItem(text = { Text(item) }, onClick = { newCategory = item; expanded = false })
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = {
                    val uri = selectedUri
                    if (uri != null && newName.isNotBlank()) {
                        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                        docs = docs + Doc(UUID.randomUUID().toString(), newName.trim(), uri.toString(), mime, owner, newCategory)
                        saveDocs(context, docs); newName = ""; selectedUri = null; showAdd = false
                    }
                }) { Text("Save") } },
                dismissButton = { TextButton(onClick = { showAdd = false; selectedUri = null }) { Text("Cancel") } })
        }

        if (showBackupPassword && pendingRestore == null) {
            AlertDialog(onDismissRequest = { showBackupPassword = false; backupPassword = "" }, containerColor = SurfaceDark,
                title = { Text("Encrypted backup", color = Cream) },
                text = {
                    Column {
                        Text("Enter a backup password. Keep it safe: it is required to restore this file.", color = Cream, fontSize = 13.sp)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = backupPassword, onValueChange = { backupPassword = it }, label = { Text("Backup password") })
                    }
                },
                confirmButton = { TextButton(enabled = backupPassword.length >= 6, onClick = {
                    showBackupPassword = false
                    createBackup.launch("DocVault-backup.dvbackup")
                }) { Text("Create backup") } },
                dismissButton = { TextButton(onClick = { showBackupPassword = false; backupPassword = "" }) { Text("Cancel") } })
        }
        if (pendingRestore != null) {
            // Restore password is entered in the same dialog state; restore is explicit.
            AlertDialog(onDismissRequest = { pendingRestore = null; showBackupPassword = false }, containerColor = SurfaceDark,
                title = { Text("Restore backup", color = Cream) },
                text = { OutlinedTextField(value = backupPassword, onValueChange = { backupPassword = it }, label = { Text("Backup password") }) },
                confirmButton = { TextButton(onClick = {
                    try {
                        val input = context.contentResolver.openInputStream(pendingRestore!!)?.use { it.readBytes() } ?: error("Cannot read backup")
                        docs = restoreBackup(context, input, backupPassword)
                        pendingRestore = null; backupPassword = ""; showBackupPassword = false; status = "Backup restored"
                    } catch (_: Exception) { status = "Restore failed. Check the password and backup file." }
                }) { Text("Restore") } },
                dismissButton = { TextButton(onClick = { pendingRestore = null; backupPassword = "" }) { Text("Cancel") } })
        }
        if (status.isNotBlank()) {
            AlertDialog(onDismissRequest = { status = "" }, confirmButton = { TextButton(onClick = { status = "" }) { Text("OK") } }, text = { Text(status) })
        }
    }
}

@Composable
fun CategoryCard(title: String, count: Int, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp).height(88.dp)
        .background(color, RoundedCornerShape(topStart = 30.dp, bottomStart = 30.dp, topEnd = 22.dp, bottomEnd = 22.dp))
        .clickable(onClick = onClick).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = .9f), modifier = Modifier.size(46.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = Ink, modifier = Modifier.size(23.dp)) }
        }
        Column(Modifier.weight(1f).padding(start = 18.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text("$count Documents", color = Ink.copy(alpha = .75f), fontSize = 12.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = Ink)
    }
}

@Composable
fun PinScreen(value: String, onValue: (String) -> Unit, onUnlock: () -> Unit, status: String) {
    Box(Modifier.fillMaxSize().background(Ink), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Icon(Icons.Default.Lock, null, tint = Color(0xFF9ADCE4), modifier = Modifier.size(52.dp))
            Text("DocVault", color = Cream, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Enter your PIN", color = Color.LightGray)
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(value, onValue, label = { Text("PIN") }, singleLine = true)
            Button(onClick = onUnlock, modifier = Modifier.padding(top = 12.dp)) { Text("Unlock") }
            if (status.isNotBlank()) Text(status, color = Color(0xFFFFA0A0))
        }
    }
}

@Composable
fun PinSetupScreen(value: String, onValue: (String) -> Unit, onSave: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Ink), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Icon(Icons.Default.Shield, null, tint = Color(0xFF9ADCE4), modifier = Modifier.size(52.dp))
            Text("Set a PIN", color = Cream, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Use at least 4 digits to protect the app.", color = Color.LightGray)
            OutlinedTextField(value, onValue, label = { Text("New PIN") }, singleLine = true)
            Button(onClick = onSave, enabled = value.length >= 4, modifier = Modifier.padding(top = 12.dp)) { Text("Save PIN") }
        }
    }
}

private fun loadDocs(context: Context): List<Doc> = try {
    val arr = JSONArray(context.getSharedPreferences("docvault", Context.MODE_PRIVATE).getString("docs", "[]"))
    (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        Doc(o.getString("id"), o.getString("name"), o.getString("uri"), o.getString("mime"), o.getString("owner"), o.getString("category"))
    }
} catch (_: Exception) { emptyList() }

private fun saveDocs(context: Context, docs: List<Doc>) {
    val arr = JSONArray()
    docs.forEach { d -> arr.put(JSONObject().put("id", d.id).put("name", d.name).put("uri", d.uri).put("mime", d.mime).put("owner", d.owner).put("category", d.category)) }
    context.getSharedPreferences("docvault", Context.MODE_PRIVATE).edit().putString("docs", arr.toString()).apply()
}

private fun shareDocument(context: Context, doc: Doc) {
    try {
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = doc.mime
            putExtra(android.content.Intent.EXTRA_STREAM, Uri.parse(doc.uri))
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(intent, "Share document"))
    } catch (_: Exception) {}
}

private fun openDocument(context: Context, doc: Doc) {
    try {
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(doc.uri), doc.mime)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (_: Exception) {}
}

private fun makeBackup(context: Context, password: String): ByteArray {
    val data = JSONObject()
    val arr = JSONArray()
    loadDocs(context).forEach { d ->
        val bytes = context.contentResolver.openInputStream(Uri.parse(d.uri))?.use { it.readBytes() } ?: byteArrayOf()
        arr.put(JSONObject().put("id", d.id).put("name", d.name).put("mime", d.mime).put("owner", d.owner).put("category", d.category)
            .put("fileName", "${d.id}.bin").put("content", android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)))
    }
    data.put("documents", arr)
    val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
    val iv = ByteArray(12).also { java.security.SecureRandom().nextBytes(it) }
    val spec = PBEKeySpec(password.toCharArray(), salt, 120000, 256)
    val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
    val encrypted = cipher.doFinal(data.toString().toByteArray(Charsets.UTF_8))
    return "DVLT1".toByteArray() + salt + iv + encrypted
}

private fun restoreBackup(context: Context, bytes: ByteArray, password: String): List<Doc> {
    require(bytes.size > 33 && String(bytes.copyOfRange(0, 5)) == "DVLT1")
    val salt = bytes.copyOfRange(5, 21)
    val iv = bytes.copyOfRange(21, 33)
    val spec = PBEKeySpec(password.toCharArray(), salt, 120000, 256)
    val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
    val json = JSONObject(String(cipher.doFinal(bytes.copyOfRange(33, bytes.size)), Charsets.UTF_8))
    val arr = json.getJSONArray("documents")
    val restored = mutableListOf<Doc>()
    val dir = File(context.filesDir, "documents").apply { mkdirs() }
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        val id = o.getString("id")
        val file = File(dir, "$id.bin")
        file.writeBytes(android.util.Base64.decode(o.getString("content"), android.util.Base64.DEFAULT))
        val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
        restored.add(Doc(id, o.getString("name"), uri.toString(), o.getString("mime"), o.getString("owner"), o.getString("category")))
    }
    saveDocs(context, restored)
    return restored
}
