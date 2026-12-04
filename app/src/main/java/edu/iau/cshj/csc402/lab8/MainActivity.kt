
package edu.iau.cshj.csc402.lab8

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import edu.iau.cshj.csc402.lab8.ui.theme.Lab8Theme
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TodayUiState(
    val isLoading: Boolean = true,
    val tasks: List<TaskEntity> = emptyList(),
    val message: String? = null
)

class TodayViewModel(application: Application) : AndroidViewModel(application) {

    private val database = StudyDatabase.getDatabase(application)
    private val repository = TaskRepository(database.taskDao())

    private val _uiState = MutableStateFlow(TodayUiState())
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.addInitialTasksIfEmpty()

            repository.getAllTasks().collect { tasks ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        tasks = tasks
                    )
                }
            }
        }
    }

    fun onTaskCheckedChange(task: TaskEntity, done: Boolean) {
        viewModelScope.launch {
            repository.updateTask(task.copy(isDone = done))

            _uiState.update {
                it.copy(
                    message = if (done) "Marked as done" else null
                )
            }
        }
    }

    fun onDeleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task.id)
        }
    }

    fun onMessageShown() {
        _uiState.update {
            it.copy(message = null)
        }
    }

    fun onRemindMe() {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(10, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(getApplication()).enqueue(request)

        _uiState.update {
            it.copy(message = "Reminder in 10 seconds. Close the app!")
        }
    }
}

@Composable
fun TodayRoute(viewModel: TodayViewModel = viewModel()) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isFocusMode = rememberAirplaneModeOn()

    AskNotificationPermission()

    TodayScreen(
        uiState = uiState,
        isFocusMode = isFocusMode,
        onRemindMe = {
            viewModel.onRemindMe()
        },
        onTaskCheckedChange = { task, done ->
            viewModel.onTaskCheckedChange(task, done)
        },
        onDeleteTask = { task ->
            viewModel.onDeleteTask(task)
        },
        onMessageShown = {
            viewModel.onMessageShown()
        }
    )
}

@Composable
fun TaskRow(
    task: TaskEntity,
    onCheckedChange: (TaskEntity, Boolean) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {

        Checkbox(
            checked = task.isDone,
            onCheckedChange = { done ->
                onCheckedChange(task, done)
            }
        )

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(task.title)

            Text(
                task.course,
                style = MaterialTheme.typography.bodySmall
            )
        }

        TextButton(
            onClick = {
                onDeleteTask(task)
            }
        ) {
            Text("Delete")
        }
    }
}

@Composable
fun TodayScreen(
    uiState: TodayUiState,
    isFocusMode: Boolean,
    onRemindMe: () -> Unit,
    onTaskCheckedChange: (TaskEntity, Boolean) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onMessageShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.message) {
        val message = uiState.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState)
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {

            // Today title and Help button
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Today",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium
                )

                TextButton(
                    onClick = {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Tick a task when you finish it"
                            )
                        }
                    }
                ) {
                    Text("Help")
                }
            }

            // Focus Mode card
            if (isFocusMode) {
                Card(
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Text(
                        text = "Focus mode: airplane mode is on. No distractions!",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // Remind Me button
            Button(
                onClick = onRemindMe
            ) {
                Text("Remind me")
            }

            // Tasks
            if (uiState.isLoading) {
                CircularProgressIndicator()
            } else {
                uiState.tasks.forEach { task ->
                    TaskRow(
                        task = task,
                        onCheckedChange = onTaskCheckedChange,
                        onDeleteTask = onDeleteTask
                    )
                }
            }
        }
    }
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createReminderChannel(this)
        scheduleDailyReminder(this)

        enableEdgeToEdge()

        setContent {
            Lab8Theme {
                TodayRoute()
            }
        }
    }
}
