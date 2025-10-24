package com.example.checklist_budi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.checklist_budi.model.Task
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                TodoApp()
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TodoApp() {
    val db = FirebaseFirestore.getInstance()
    var taskList by remember { mutableStateOf<List<Task>>(emptyList()) }

    // Ambil data dari Firestore secara realtime
    LaunchedEffect(Unit) {
        db.collection("tasks").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                taskList = snapshot.documents.map { doc ->
                    Task(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        date = doc.getString("date") ?: "",
                        done = doc.getBoolean("done") ?: false
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text("Checklist Budi") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                val newTask = hashMapOf(
                    "name" to "Kegiatan Baru",
                    "date" to "dd:mm:yyyy - 00:00",
                    "done" to false
                )
                db.collection("tasks").add(newTask)
            }) {
                Text("+")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
        ) {
            items(taskList) { task ->
                TaskCard(
                    task = task,
                    onCheckedChange = { checked ->
                        db.collection("tasks").document(task.id)
                            .update("done", checked)
                    },
                    onEdit = { newName, newDate ->
                        db.collection("tasks").document(task.id)
                            .update(mapOf("name" to newName, "date" to newDate))
                    },
                    onDelete = {
                        db.collection("tasks").document(task.id).delete()
                    }
                )
            }
        }
    }
}

@Composable
fun TaskCard(
    task: Task,
    onCheckedChange: (Boolean) -> Unit,
    onEdit: (String, String) -> Unit,
    onDelete: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(task.name, style = MaterialTheme.typography.titleMedium)
                Text(task.date, style = MaterialTheme.typography.bodySmall)
            }
            Row {
                Checkbox(checked = task.done, onCheckedChange = onCheckedChange)
                IconButton(onClick = { showDialog = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                }
            }
        }
    }

    if (showDialog) {
        EditTaskDialog(
            task = task,
            onEdit = onEdit,
            onDelete = onDelete,
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
fun EditTaskDialog(
    task: Task,
    onEdit: (String, String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf(TextFieldValue(task.name)) }
    var newDate by remember { mutableStateOf(TextFieldValue(task.date)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Kegiatan") },
        text = {
            Column {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nama Kegiatan") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newDate,
                    onValueChange = { newDate = it },
                    label = { Text("Tanggal & Waktu") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onEdit(newName.text, newDate.text)
                onDismiss()
            }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    onDelete()
                    onDismiss()
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        }
    )
}
