package com.tyson.milio.features.reading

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.data.entities.Book
import com.tyson.milio.data.entities.BookStatus
import com.tyson.milio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingScreen(
    viewModel: ReadingViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedBook by remember { mutableStateOf<Book?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reading") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = CategoryPersonal
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Book")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // Reading goal card
            item {
                ReadingGoalCard(
                    pagesReadToday = uiState.pagesReadToday,
                    dailyGoal = uiState.dailyPageGoal,
                    currentStreak = uiState.currentStreak,
                    booksThisYear = uiState.booksFinishedThisYear,
                    yearlyGoal = uiState.yearlyBooksGoal
                )
            }

            // Currently reading
            if (uiState.currentlyReading.isNotEmpty()) {
                item {
                    Text(
                        text = "Currently Reading",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(uiState.currentlyReading) { book ->
                    BookCard(
                        book = book,
                        onLogReading = { selectedBook = book },
                        onFinish = { viewModel.finishBook(book.id) }
                    )
                }
            }

            // Want to read
            val wantToRead = uiState.allBooks.filter { it.status == BookStatus.WANT_TO_READ }
            if (wantToRead.isNotEmpty()) {
                item {
                    Text(
                        text = "Want to Read",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(wantToRead) { book ->
                    BookCard(
                        book = book,
                        onStartReading = { viewModel.startReading(book.id) }
                    )
                }
            }

            // Finished books
            val finished = uiState.allBooks.filter { it.status == BookStatus.FINISHED }
            if (finished.isNotEmpty()) {
                item {
                    var showFinished by remember { mutableStateOf(false) }
                    Column {
                        TextButton(onClick = { showFinished = !showFinished }) {
                            Icon(
                                if (showFinished) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                            Text("${finished.size} Finished Books")
                        }
                        if (showFinished) {
                            finished.forEach { book ->
                                BookCard(book = book, isFinished = true)
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }

        // Add book dialog
        if (showAddDialog) {
            AddBookDialog(
                onDismiss = { showAddDialog = false },
                onAdd = { title, author, pages, status ->
                    viewModel.addBook(title, author, pages, status)
                    showAddDialog = false
                }
            )
        }

        // Log reading dialog
        selectedBook?.let { book ->
            LogReadingDialog(
                book = book,
                onDismiss = { selectedBook = null },
                onLog = { pagesRead, notes ->
                    viewModel.logReading(book.id, pagesRead, notes)
                    selectedBook = null
                }
            )
        }
    }
}

@Composable
private fun ReadingGoalCard(
    pagesReadToday: Int,
    dailyGoal: Int,
    currentStreak: Int,
    booksThisYear: Int,
    yearlyGoal: Int
) {
    val progress = if (dailyGoal > 0) (pagesReadToday.toFloat() / dailyGoal).coerceIn(0f, 1f) else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = CategoryPersonal.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Today's Reading",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$pagesReadToday / $dailyGoal pages",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$currentStreak",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = StreakFire
                        )
                        Text(
                            text = "Streak",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$booksThisYear/$yearlyGoal",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = CategoryPersonal
                        )
                        Text(
                            text = "Books",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (progress >= 1f) StatusCompleted else CategoryPersonal,
            )
        }
    }
}

@Composable
private fun BookCard(
    book: Book,
    onLogReading: (() -> Unit)? = null,
    onStartReading: (() -> Unit)? = null,
    onFinish: (() -> Unit)? = null,
    isFinished: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isFinished)
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "by ${book.author}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (book.rating != null) {
                    Row {
                        repeat(book.rating) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = CategoryMoney,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (book.status == BookStatus.READING) {
                Spacer(modifier = Modifier.height(12.dp))

                // Progress bar
                val progress = book.progressPercent / 100f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = CategoryPersonal,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${book.progressPercent.toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = CategoryPersonal
                    )
                }

                Text(
                    text = "Page ${book.currentPage} of ${book.totalPages} (${book.pagesRemaining} left)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (book.estimatedDaysToFinish > 0) {
                    Text(
                        text = "~${book.estimatedDaysToFinish} days to finish at ${book.dailyPageGoal} pages/day",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    onLogReading?.let {
                        Button(
                            onClick = it,
                            colors = ButtonDefaults.buttonColors(containerColor = CategoryPersonal)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Log Reading")
                        }
                    }
                    onFinish?.let {
                        OutlinedButton(onClick = it) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Finish")
                        }
                    }
                }
            }

            if (book.status == BookStatus.WANT_TO_READ) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${book.totalPages} pages",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                onStartReading?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = it,
                        colors = ButtonDefaults.buttonColors(containerColor = CategoryPersonal)
                    ) {
                        Text("Start Reading")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBookDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, Int, BookStatus) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var pages by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(BookStatus.READING) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Book") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("Author") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = pages,
                    onValueChange = { pages = it.filter { c -> c.isDigit() } },
                    label = { Text("Total Pages") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = status == BookStatus.READING,
                        onClick = { status = BookStatus.READING },
                        label = { Text("Reading Now") }
                    )
                    FilterChip(
                        selected = status == BookStatus.WANT_TO_READ,
                        onClick = { status = BookStatus.WANT_TO_READ },
                        label = { Text("Want to Read") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, author, pages.toIntOrNull() ?: 0, status) },
                enabled = title.isNotBlank() && author.isNotBlank() && pages.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun LogReadingDialog(
    book: Book,
    onDismiss: () -> Unit,
    onLog: (Int, String?) -> Unit
) {
    var pagesRead by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Reading - ${book.title}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Currently on page ${book.currentPage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = pagesRead,
                    onValueChange = { pagesRead = it.filter { c -> c.isDigit() } },
                    label = { Text("Pages Read") },
                    placeholder = { Text("${book.dailyPageGoal}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onLog(pagesRead.toIntOrNull() ?: 0, notes.ifBlank { null }) },
                enabled = pagesRead.isNotBlank() && (pagesRead.toIntOrNull() ?: 0) > 0
            ) {
                Text("Log")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
