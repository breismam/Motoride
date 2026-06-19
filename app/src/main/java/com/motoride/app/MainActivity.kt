package com.motoride.app

import android.Manifest
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.*
import androidx.work.*
import coil.compose.AsyncImage
import com.motoride.app.ui.theme.*
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonSerializer
import com.google.gson.JsonDeserializer
import com.google.gson.JsonPrimitive
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.*
import java.util.concurrent.TimeUnit
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import androidx.compose.material.icons.automirrored.filled.ArrowBack

// Firebase & Google Auth
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider

// Maps & Location
import com.google.maps.android.compose.*
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.location.LocationServices
import androidx.compose.material.icons.automirrored.filled.Send
import android.provider.CalendarContract

@Preview(showBackground = true)
@Composable
fun MaintenanceAppPreview() {
    MotorideTheme {
        MaintenanceApp()
    }
}

// --- MODELOS ---

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val brand: String = "",
    val model: String = "",
    val year: String = "",
    val odometer: Int = 0,
    val plate: String = "",
    val imageBase64: String? = null,
    val imageScale: Float = 1f,
    val imageOffsetX: Float = 0f,
    val imageOffsetY: Float = 0f,
    val manualUrl: String = "",
    val manualPdfUri: String? = null,
    val insuranceName: String = "",
    val insurancePhone: String = "",
    val insurancePdfUri: String? = null,
    val oilType: String = "",
    val octane: String = "",
    val tirePressureFrontSolo: String = "",
    val tirePressureFrontLoad: String = "",
    val tirePressureRearSolo: String = "",
    val tirePressureRearLoad: String = "",
    val frontTireDot: String = "", // Formato WWYY
    val rearTireDot: String = ""   // Formato WWYY
)

data class ServiceRecord(
    val id: String = UUID.randomUUID().toString(),
    val date: LocalDate = LocalDate.now(),
    val mileage: Int,
    val brand: String = "",
    val model: String = "",
    val notes: String = "",
    val partCost: String = "0",
    val laborCost: String = "0",
    val photos: List<String> = emptyList()
)

@Entity(tableName = "fuel_logs")
data class FuelLog(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vehicleId: String = "default",
    val date: LocalDate = LocalDate.now(),
    val mileage: Int,
    val liters: Double,
    val totalCost: Double,
    val brand: String = ""
)

@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vehicleId: String = "default",
    val date: LocalDate = LocalDate.now(),
    val origin: String,
    val destination: String,
    val distanceKm: Double = 0.0,
    val durationMinutes: Int = 0
)

@Entity(tableName = "trusted_workshops")
data class TrustedWorkshop(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String = "",
    val address: String = "",
    val notes: String = ""
)

@Entity(tableName = "legal_documents")
data class LegalDocument(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vehicleId: String = "default",
    val name: String,
    val issueDate: LocalDate,
    val validityYears: Long = 1,
    val isEnabled: Boolean = true,
    val pdfUri: String? = null // Nuevo: Soporte para PDF de póliza
) {
    @Ignore val expiryDate: LocalDate = issueDate.plusYears(validityYears)
    @Ignore val daysRemaining: Long = ChronoUnit.DAYS.between(LocalDate.now(), expiryDate)
    @get:Ignore val statusColor: Color
        get() = when {
            !isEnabled -> Color.Gray
            daysRemaining <= 0 -> StatusRed
            daysRemaining <= 30 -> StatusOrange
            else -> StatusGreen
        }
}

@Entity(tableName = "maintenance_tasks")
data class MaintenanceTask(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vehicleId: String = "default",
    val name: String,
    val intervalKm: Int = 0,
    val intervalMonths: Int = 6, // Frecuencia configurable por el usuario
    val lastMileage: Int = 0,
    val currentMileage: Int = 0,
    val nextCheckDate: LocalDate? = null,
    val history: List<ServiceRecord> = emptyList()
) {
    @Ignore val nextServiceAt: Int = lastMileage + intervalKm
    @Ignore val remainingKm: Int = nextServiceAt - currentMileage
    
    @get:Ignore val statusColor: Color
        get() {
            val dateColor = nextCheckDate?.let {
                val days = ChronoUnit.DAYS.between(LocalDate.now(), it)
                if (days <= 0) StatusRed else if (days <= 15) StatusOrange else StatusGreen
            } ?: StatusGreen

            val kmColor = if (intervalKm > 0) {
                if (remainingKm <= 0) StatusRed else if (remainingKm <= 300) StatusOrange else StatusGreen
            } else StatusGreen

            return when {
                dateColor == StatusRed || kmColor == StatusRed -> StatusRed
                dateColor == StatusOrange || kmColor == StatusOrange -> StatusOrange
                else -> StatusGreen
            }
        }
}

// --- ROOM DATABASE ---

class Converters {
    private val gson = GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, JsonSerializer<LocalDate> { src, _, _ -> JsonPrimitive(src.toString()) })
        .registerTypeAdapter(LocalDate::class.java, JsonDeserializer { json, _, _ -> LocalDate.parse(json.asString) })
        .create()

    @TypeConverter fun fromLocalDate(value: String?): LocalDate = try { 
        if (value.isNullOrBlank() || value == "null") LocalDate.now() else LocalDate.parse(value) 
    } catch (e: Exception) { 
        LocalDate.now() 
    }
    @TypeConverter fun dateToTimestamp(date: LocalDate?): String? = date?.toString()
    @TypeConverter fun fromServiceRecordList(value: String?): List<ServiceRecord> {
        val listType = object : TypeToken<List<ServiceRecord>>() {}.type
        return try { 
            if (value.isNullOrBlank() || value == "null") emptyList() else gson.fromJson(value, listType) 
        } catch (e: Exception) { 
            emptyList() 
        }
    }
    @TypeConverter fun serviceRecordListToString(list: List<ServiceRecord>?): String? = gson.toJson(list ?: emptyList<ServiceRecord>())
}

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM vehicles") fun getAllVehicles(): Flow<List<Vehicle>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertVehicle(vehicle: Vehicle): Long
    @Delete suspend fun deleteVehicle(vehicle: Vehicle): Int

    @Query("SELECT * FROM maintenance_tasks WHERE vehicleId = :vehicleId") fun getTasksForVehicle(vehicleId: String): Flow<List<MaintenanceTask>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertTask(task: MaintenanceTask): Long
    @Delete suspend fun deleteTask(task: MaintenanceTask): Int
    
    @Query("SELECT * FROM legal_documents WHERE vehicleId = :vehicleId") fun getDocumentsForVehicle(vehicleId: String): Flow<List<LegalDocument>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertDocument(doc: LegalDocument): Long
    @Delete suspend fun deleteDocument(doc: LegalDocument): Int

    @Query("SELECT * FROM fuel_logs WHERE vehicleId = :vehicleId ORDER BY date DESC") fun getFuelLogsForVehicle(vehicleId: String): Flow<List<FuelLog>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertFuelLog(log: FuelLog): Long
    @Delete suspend fun deleteFuelLog(log: FuelLog): Int

    @Query("SELECT * FROM trips WHERE vehicleId = :vehicleId ORDER BY date DESC") fun getTripsForVehicle(vehicleId: String): Flow<List<Trip>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertTrip(trip: Trip): Long
    @Delete suspend fun deleteTrip(trip: Trip): Int

    @Query("SELECT * FROM trusted_workshops ORDER BY name ASC") fun getAllWorkshops(): Flow<List<TrustedWorkshop>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertWorkshop(workshop: TrustedWorkshop): Long
    @Delete suspend fun deleteWorkshop(workshop: TrustedWorkshop): Int
}

@Database(entities = [Vehicle::class, MaintenanceTask::class, LegalDocument::class, FuelLog::class, Trip::class, TrustedWorkshop::class], version = 12, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun maintenanceDao(): MaintenanceDao
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "motoride_db")
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// --- BACKGROUND WORKER ---

class MaintenanceWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val dao = database.maintenanceDao()
        val notificationHelper = NotificationHelper(applicationContext)
        val today = LocalDate.now()
        
        val vehicles = dao.getAllVehicles().first()
        vehicles.forEach { vehicle ->
            val tasks = dao.getTasksForVehicle(vehicle.id).first()
            tasks.forEach { task ->
                task.nextCheckDate?.let { date ->
                    val days = ChronoUnit.DAYS.between(today, date)
                    if (days == 3L) notificationHelper.showGenericAlert("Motoride: Recordatorio", "En 3 días vence la revisión de ${task.name}")
                    else if (days == 0L) notificationHelper.showGenericAlert("Motoride: ¡HOY VENCE!", "Hoy debes realizar la revisión de ${task.name}")
                }
                if (task.statusColor == StatusRed || task.statusColor == StatusOrange) {
                    notificationHelper.showMaintenanceAlert(task.name, task.remainingKm)
                }
            }
            
            val docs = dao.getDocumentsForVehicle(vehicle.id).first()
            docs.forEach { doc ->
                if (doc.isEnabled) {
                    val days = doc.daysRemaining
                    if (days == 3L) notificationHelper.showGenericAlert("Motoride: Trámite Legal", "En 3 días vence tu ${doc.name}")
                    else if (days == 0L) notificationHelper.showGenericAlert("Motoride: ¡HOY VENCE!", "Hoy vence tu ${doc.name}. ¡Evita multas!")
                }
            }
        }
        return Result.success()
    }
}

// --- VIEWMODEL ---

class NotificationHelper(private val context: Context) {
    private val channelId = "maintenance_alerts"
    
    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Alertas de Mantenimiento"
            val descriptionText = "Notificaciones para revisiones de la moto"
            val importance = android.app.NotificationManager.IMPORTANCE_DEFAULT
            val channel = android.app.NotificationChannel(channelId, name, importance).apply {
                description = descriptionText
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showMaintenanceAlert(taskName: String, remainingKm: Int) {
        val okIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = "ACTION_MARK_OK"
            putExtra("task_name", taskName)
        }
        val okPendingIntent = android.app.PendingIntent.getBroadcast(context, taskName.hashCode(), okIntent, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)

        val builder = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("¡Alerta Motoride!")
            .setContentText("A tu $taskName le faltan $remainingKm km para revisión.")
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .addAction(android.R.drawable.ic_input_add, "Todo Bien ✅", okPendingIntent)

        with(androidx.core.app.NotificationManagerCompat.from(context)) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                notify(taskName.hashCode(), builder.build())
            }
        }
    }

    fun showGenericAlert(title: String, message: String) {
        val builder = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        with(androidx.core.app.NotificationManagerCompat.from(context)) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                notify(title.hashCode(), builder.build())
            }
        }
    }
}

class NotificationActionReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "ACTION_MARK_OK") {
            val taskName = intent.getStringExtra("task_name") ?: return
            // Lógica para marcar como inspeccionado via DB (requiere acceso a repo/dao)
            androidx.core.app.NotificationManagerCompat.from(context).cancel(taskName.hashCode())
            Toast.makeText(context, "$taskName: Inspección registrada", Toast.LENGTH_SHORT).show()
        }
    }
}

sealed class Screen(val route: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: String) {
    object MyBike : Screen("my_bike", Icons.Default.TwoWheeler, "Mi Moto")
    object Ruta : Screen("ruta", Icons.Default.Explore, "Ruta") // Renombrado
    object Finance : Screen("finance", Icons.Default.Payments, "Finanzas")
}

class MaintenanceViewModel : ViewModel() {
    private var database: AppDatabase? = null
    private val dao get() = database?.maintenanceDao()
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val cloudGson = GsonBuilder().registerTypeAdapter(LocalDate::class.java, JsonSerializer<LocalDate> { src, _, _ -> JsonPrimitive(src.toString()) }).registerTypeAdapter(LocalDate::class.java, JsonDeserializer<LocalDate> { json, _, _ -> LocalDate.parse(json.asString) }).create()

    private var notificationHelper: NotificationHelper? = null

    var currentScreen by mutableStateOf<Screen>(Screen.MyBike)
    var currentUser by mutableStateOf<FirebaseUser?>(auth.currentUser)
    var isSyncing by mutableStateOf(false)
    var isRestoring by mutableStateOf(false)
    
    // Garage State
    val vehicles = mutableStateListOf<Vehicle>()
    var selectedVehicleId by mutableStateOf<String?>(null)
    val selectedVehicle get() = vehicles.find { it.id == selectedVehicleId }

    // User Global Settings
    var profileImageUri by mutableStateOf<Uri?>(null)
    var profileScale by mutableFloatStateOf(1f)
    var profileOffset by mutableStateOf(Offset.Zero)
    var appThemeColor by mutableStateOf(PrimarySlate)
    var streakDays by mutableIntStateOf(1) 
    var parkingLocation by mutableStateOf<LatLng?>(null)
    var activePdfPath by mutableStateOf<String?>(null) // Para el visor interno

    val tasks = mutableStateListOf<MaintenanceTask>()
    val documents = mutableStateListOf<LegalDocument>()
    val fuelLogs = mutableStateListOf<FuelLog>()
    val trips = mutableStateListOf<Trip>()
    val trustedWorkshops = mutableStateListOf<TrustedWorkshop>()

    private var tasksJob: kotlinx.coroutines.Job? = null
    private var docsJob: kotlinx.coroutines.Job? = null
    private var logsJob: kotlinx.coroutines.Job? = null
    private var tripsJob: kotlinx.coroutines.Job? = null
    private var workshopsJob: kotlinx.coroutines.Job? = null

    val bikeHealthScore: Float? get() {
        if (tasks.isEmpty() && documents.isEmpty()) return null
        
        // --- Cálculo de Salud de Tareas ---
        val validTasks = tasks.filter { it.intervalKm > 0 || it.nextCheckDate != null }
        val taskScore = if (validTasks.isEmpty()) 1f else {
            validTasks.map { task ->
                if (task.nextCheckDate != null) {
                    val days = ChronoUnit.DAYS.between(LocalDate.now(), task.nextCheckDate).toFloat()
                    when { days > 30 -> 1f; days > 15 -> 0.8f; days > 0 -> 0.6f; else -> 0f }
                } else {
                    val rem = task.remainingKm.toFloat()
                    val avgUsage = getAverageKmPerMonth()
                    val predictionDays = if (avgUsage > 0) (rem / (avgUsage / 30.0)).toInt() else 365
                    
                    when {
                        rem > 500 && predictionDays > 15 -> 1f
                        rem > 300 || predictionDays > 7 -> 0.8f
                        rem > 0 -> 0.6f
                        else -> 0f
                    }
                }
            }.average().toFloat()
        }

        // --- Cálculo de Salud de Trámites ---
        val enabledDocs = documents.filter { it.isEnabled }
        val docScore = if (enabledDocs.isEmpty()) 1f else {
            if (enabledDocs.any { it.daysRemaining <= 0 }) 0f else 1f
        }

        // --- Cálculo de Salud de Llantas (DOT > 3 años) ---
        var tireScore = 1f
        selectedVehicle?.let { v ->
            fun isExpired(dot: String): Boolean {
                if (dot.length != 4) return false
                return try {
                    val year = 2000 + dot.substring(2).toInt()
                    val week = dot.substring(0, 2).toInt()
                    val manufactureDate = LocalDate.of(year, 1, 1).plusWeeks(week.toLong())
                    manufactureDate.plusYears(3).isBefore(LocalDate.now())
                } catch (e: Exception) { false }
            }
            if (isExpired(v.frontTireDot) || isExpired(v.rearTireDot)) tireScore = 0.5f
        }

        // --- Cálculo de Eficiencia de Combustible (Anomalías) ---
        var efficiencyScore = 1f
        if (fuelLogs.size >= 3) {
            val lastLogs = fuelLogs.take(3)
            val latestEff = (lastLogs[0].mileage - lastLogs[1].mileage) / lastLogs[0].liters
            val prevEff = (lastLogs[1].mileage - lastLogs[2].mileage) / lastLogs[1].liters
            if (latestEff < prevEff * 0.85) efficiencyScore = 0.7f // Caída de > 15%
        }

        return (taskScore * 0.5f) + (docScore * 0.2f) + (tireScore * 0.15f) + (efficiencyScore * 0.15f)
    }

    val level: String get() = bikeHealthScore?.let {
        when {
            it >= 0.9f -> "Piloto Pro"
            it >= 0.7f -> "Entusiasta"
            else -> "Novato"
        }
    } ?: "Iniciado"

    fun getGasEfficiencyRanking(): List<Pair<String, Double>> {
        if (fuelLogs.size < 4) return emptyList()
        
        // Agrupar por marca y calcular rendimiento km/L
        return fuelLogs.asReversed().zipWithNext()
            .filter { it.first.brand.isNotBlank() }
            .groupBy { it.first.brand }
            .mapValues { entry ->
                val totalKm = entry.value.sumOf { it.first.mileage - it.second.mileage }.toDouble()
                val totalLiters = entry.value.sumOf { it.second.liters }
                if (totalLiters > 0) totalKm / totalLiters else 0.0
            }
            .toList()
            .sortedByDescending { it.second }
    }

    fun getFuelAnomaly(): String? {
        if (fuelLogs.size < 3) return null
        
        val lastLog = fuelLogs[0]
        val prevLog = fuelLogs[1]
        val historicalLogs = fuelLogs.drop(1)
        
        val currentEff = (lastLog.mileage - prevLog.mileage) / lastLog.liters
        
        val totalHistoricalKm = historicalLogs.first().mileage - historicalLogs.last().mileage
        val totalHistoricalLiters = historicalLogs.drop(1).sumOf { it.liters }
        
        if (totalHistoricalLiters <= 0) return null
        val avgHistoricalEff = totalHistoricalKm / totalHistoricalLiters
        
        return if (currentEff < avgHistoricalEff * 0.85) {
            "¡Consumo elevado! Tu moto está gastando más de lo normal. Revisa el filtro de aire o la presión de las llantas."
        } else null
    }

    fun init(ctx: Context) {
        if (database != null) return
        notificationHelper = NotificationHelper(ctx)
        database = AppDatabase.getDatabase(ctx)
        val prefs = ctx.getSharedPreferences("motoride_prefs", Context.MODE_PRIVATE)
        
        prefs.getString("profile_uri", null)?.let { profileImageUri = Uri.parse(it) }
        profileScale = prefs.getFloat("profile_scale", 1f)
        profileOffset = Offset(prefs.getFloat("profile_ox", 0f), prefs.getFloat("profile_oy", 0f))
        
        val colorVal = prefs.getLong("theme_color", PrimarySlate.value.toLong())
        appThemeColor = Color(colorVal.toULong())
        streakDays = prefs.getInt("streak_days", 1)
        selectedVehicleId = prefs.getString("last_vehicle_id", null)
        val initialVehicleId = selectedVehicleId

        val lat = prefs.getFloat("park_lat", 0f)
        val lon = prefs.getFloat("park_lon", 0f)
        if (lat != 0f) parkingLocation = LatLng(lat.toDouble(), lon.toDouble())

        // Collect Workshops
        workshopsJob?.cancel(); workshopsJob = viewModelScope.launch { dao?.getAllWorkshops()?.collect { trustedWorkshops.clear(); trustedWorkshops.addAll(it) } }

        // Collect Vehicles
        viewModelScope.launch { 
            dao?.getAllVehicles()?.collect { list ->
                vehicles.clear(); vehicles.addAll(list)
                if (list.isNotEmpty()) {
                    val targetId = initialVehicleId ?: list.first().id
                    if (selectedVehicleId == null || tasksJob == null) selectVehicle(targetId, ctx)
                }
            } 
        }

        if (currentUser != null) {
            // Si no hay vehículos locales, mostramos la animación de restauración
            val silentRestore = vehicles.isNotEmpty()
            restoreFromCloud(ctx, silent = silentRestore)
        }

        // Programar trabajo en segundo plano para notificaciones
        val maintenanceRequest = PeriodicWorkRequestBuilder<MaintenanceWorker>(12, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
            .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("maintenance_check", ExistingPeriodicWorkPolicy.KEEP, maintenanceRequest)
    }

    fun selectVehicle(id: String, ctx: Context) {
        selectedVehicleId = id
        ctx.getSharedPreferences("motoride_prefs", Context.MODE_PRIVATE).edit().putString("last_vehicle_id", id).apply()
        
        // Refresh vehicle-specific data listeners
        tasksJob?.cancel(); tasksJob = viewModelScope.launch { dao?.getTasksForVehicle(id)?.collect { tasks.clear(); tasks.addAll(it) } }
        docsJob?.cancel(); docsJob = viewModelScope.launch { 
            dao?.getDocumentsForVehicle(id)?.collect { currentDocs ->
                documents.clear(); documents.addAll(currentDocs)
                if (currentDocs.isEmpty()) {
                    dao?.insertDocument(LegalDocument(vehicleId = id, id = "soat_$id", name = "SOAT", issueDate = LocalDate.now()))
                    dao?.insertDocument(LegalDocument(vehicleId = id, id = "tecno_$id", name = "Técnico-Mecánica", issueDate = LocalDate.now()))
                    dao?.insertDocument(LegalDocument(vehicleId = id, id = "todo_$id", name = "Todo Riesgo", issueDate = LocalDate.now(), isEnabled = false))
                }
            } 
        }
        logsJob?.cancel(); logsJob = viewModelScope.launch { dao?.getFuelLogsForVehicle(id)?.collect { fuelLogs.clear(); fuelLogs.addAll(it) } }
        tripsJob?.cancel(); tripsJob = viewModelScope.launch { dao?.getTripsForVehicle(id)?.collect { trips.clear(); trips.addAll(it) } }
    }

    fun addVehicle(name: String, ctx: Context, brand: String = "", model: String = "", year: String = "", odometer: Int = 0, plate: String = "", id: String = UUID.randomUUID().toString(), oil: String = "", octane: String = "", pfs: String = "", pfl: String = "", prs: String = "", prl: String = "", dotF: String = "", dotR: String = "") {
        if (vehicles.size >= 2) { Toast.makeText(ctx, "Límite máximo de 2 motos alcanzado", Toast.LENGTH_SHORT).show(); return }
        viewModelScope.launch {
            val v = Vehicle(id = id, name = name.uppercase(), brand = brand.uppercase(), model = model.uppercase(), year = year, odometer = odometer, plate = plate.uppercase(), oilType = oil.uppercase(), octane = octane.uppercase(), tirePressureFrontSolo = pfs, tirePressureFrontLoad = pfl, tirePressureRearSolo = prs, tirePressureRearLoad = prl, frontTireDot = dotF, rearTireDot = dotR)
            dao?.insertVehicle(v)
            selectVehicle(v.id, ctx)
            autoSync(ctx)
        }
    }

    fun updateVehicle(vehicle: Vehicle, ctx: Context) { 
        viewModelScope.launch { 
            // Si hay una imagen, nos aseguramos de que no sea pesada para Firestore
            val optimizedVehicle = if (vehicle.imageBase64 != null && vehicle.imageBase64.length > 200000) {
                try {
                    val bytes = android.util.Base64.decode(vehicle.imageBase64, android.util.Base64.DEFAULT)
                    val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    val out = java.io.ByteArrayOutputStream()
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 40, out)
                    val newBase64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.DEFAULT)
                    vehicle.copy(imageBase64 = newBase64)
                } catch (e: Exception) { vehicle }
            } else vehicle

            dao?.insertVehicle(
                optimizedVehicle.copy(
                    name = optimizedVehicle.name.uppercase(),
                    brand = optimizedVehicle.brand.uppercase(),
                    model = optimizedVehicle.model.uppercase(),
                    plate = optimizedVehicle.plate.uppercase(),
                    oilType = optimizedVehicle.oilType.uppercase(),
                    octane = optimizedVehicle.octane.uppercase()
                )
            )
            autoSync(ctx) 
        } 
    }
    fun deleteVehicle(vehicle: Vehicle, ctx: Context) { 
        if (vehicles.size <= 1) { Toast.makeText(ctx, "Debes tener al menos un vehículo", Toast.LENGTH_SHORT).show(); return }
        viewModelScope.launch { dao?.deleteVehicle(vehicle); if (selectedVehicleId == vehicle.id) selectVehicle(vehicles.first { it.id != vehicle.id }.id, ctx); autoSync(ctx) } 
    }

    fun logout(context: Context) { 
        viewModelScope.launch {
            backupToCloud(context, silent = true)
            auth.signOut()
            currentUser = null 
        }
    }
    fun autoSync(context: Context) { if (currentUser != null) backupToCloud(context, silent = true) }

    fun backupToCloud(context: Context, silent: Boolean = false) {
        val user = currentUser ?: return
        if (!silent) isSyncing = true
        
        viewModelScope.launch {
            try {
                val profileBase64 = profileImageUri?.let { uri ->
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                    val out = java.io.ByteArrayOutputStream()
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, out)
                    android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.DEFAULT)
                }
                
                // Backup Global User Data
                val userData = hashMapOf(
                    "streakDays" to streakDays,
                    "themeColor" to appThemeColor.value.toLong(),
                    "profileBase64" to profileBase64,
                    "profileScale" to profileScale,
                    "profileX" to profileOffset.x,
                    "profileY" to profileOffset.y,
                    "vehicles" to cloudGson.toJson(vehicles.toList()),
                    "trustedWorkshops" to cloudGson.toJson(trustedWorkshops.toList())
                )
                
                kotlinx.coroutines.withTimeout(30000) {
                    db.collection("users").document(user.uid).set(userData).await()
                    
                    // Backup each vehicle's data in a subcollection
                    vehicles.forEach { vehicle ->
                        val vehicleTasks = dao?.getTasksForVehicle(vehicle.id)?.first() ?: emptyList()
                        val vehicleDocs = dao?.getDocumentsForVehicle(vehicle.id)?.first() ?: emptyList()
                        val vehicleLogs = dao?.getFuelLogsForVehicle(vehicle.id)?.first() ?: emptyList()
                        val vehicleTrips = dao?.getTripsForVehicle(vehicle.id)?.first() ?: emptyList()
                        
                        val vehicleData = hashMapOf(
                            "vehicleJson" to cloudGson.toJson(vehicle), // Guardar el vehículo completo aquí (con imagen)
                            "tasks" to cloudGson.toJson(vehicleTasks),
                            "documents" to cloudGson.toJson(vehicleDocs),
                            "fuelLogs" to cloudGson.toJson(vehicleLogs),
                            "trips" to cloudGson.toJson(vehicleTrips)
                        )
                        db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).set(vehicleData).await()
                    }
                    
                    isSyncing = false
                    if (!silent) Toast.makeText(context, "Garaje Sincronizado ✅", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                isSyncing = false
                if (!silent) Toast.makeText(context, "Error en sincronización", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun restoreFromCloud(context: Context, silent: Boolean = false) {
        val user = currentUser ?: return
        if (!silent) { isSyncing = true; isRestoring = true }
        viewModelScope.launch {
            try {
                kotlinx.coroutines.withTimeout(60000) {
                    val userDoc = db.collection("users").document(user.uid).get().await()
                    if (userDoc.exists()) {
                        // ... existing restore logic ...
                        streakDays = (userDoc.getLong("streakDays") ?: 1).toInt()
                        userDoc.getLong("themeColor")?.let { appThemeColor = Color(it.toULong()) }
                        userDoc.getString("profileBase64")?.let { base64 ->
                            try {
                                val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
                                val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                val path = android.provider.MediaStore.Images.Media.insertImage(context.contentResolver, bitmap, "profile", null)
                                profileImageUri = Uri.parse(path)
                            } catch (e: Exception) {}
                        }
                        profileScale = userDoc.getDouble("profileScale")?.toFloat() ?: 1f
                        profileOffset = Offset(userDoc.getDouble("profileX")?.toFloat() ?: 0f, userDoc.getDouble("profileY")?.toFloat() ?: 0f)

                        // Restore Workshops
                        userDoc.getString("trustedWorkshops")?.let { json ->
                            try {
                                val list: List<TrustedWorkshop> = cloudGson.fromJson(json, object : TypeToken<List<TrustedWorkshop>>() {}.type)
                                list.forEach { dao?.insertWorkshop(it) }
                            } catch (e: Exception) {}
                        }

                        // Restore Vehicles Metadata
                        userDoc.getString("vehicles")?.let { json -> 
                            try { 
                                val list: List<Vehicle> = cloudGson.fromJson(json, object : TypeToken<List<Vehicle>>() {}.type)
                                list.forEach { vehicle ->
                                    dao?.insertVehicle(vehicle)
                                    
                                    // Restore specific vehicle data from subcollection
                                    val vDoc = db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).get().await()
                                    if (vDoc.exists()) {
                                        // Restaurar el vehículo completo (incluyendo imagen) si existe en la subcolección
                                        vDoc.getString("vehicleJson")?.let { vJson ->
                                            val fullVehicle: Vehicle = cloudGson.fromJson(vJson, Vehicle::class.java)
                                            dao?.insertVehicle(fullVehicle)
                                        }
                                        vDoc.getString("tasks")?.let { tJson -> val tasks: List<MaintenanceTask> = cloudGson.fromJson(tJson, object : TypeToken<List<MaintenanceTask>>() {}.type); tasks.forEach { dao?.insertTask(it) } }
                                        vDoc.getString("documents")?.let { dJson -> val docs: List<LegalDocument> = cloudGson.fromJson(dJson, object : TypeToken<List<LegalDocument>>() {}.type); docs.forEach { dao?.insertDocument(it) } }
                                        vDoc.getString("fuelLogs")?.let { fJson -> val logs: List<FuelLog> = cloudGson.fromJson(fJson, object : TypeToken<List<FuelLog>>() {}.type); logs.forEach { dao?.insertFuelLog(it) } }
                                        vDoc.getString("trips")?.let { trJson -> val trips: List<Trip> = cloudGson.fromJson(trJson, object : TypeToken<List<Trip>>() {}.type); trips.forEach { dao?.insertTrip(it) } }
                                    }
                                }
                            } catch (e: Exception) {} 
                        }
                        
                        if (!silent) Toast.makeText(context, "Garaje Restaurado ✅", Toast.LENGTH_SHORT).show()
                    }
                    isSyncing = false
                    isRestoring = false
                }
            } catch (e: Exception) { isSyncing = false; isRestoring = false }
        }
    }

    fun updateOdometer(newKm: Int, context: Context) {
        val vehicle = selectedVehicle ?: return
        if (newKm < vehicle.odometer) return
        updateVehicle(vehicle.copy(odometer = newKm), context)
        
        viewModelScope.launch {
            tasks.forEach { task ->
                val updatedTask = task.copy(currentMileage = newKm)
                dao?.insertTask(updatedTask)
                if (updatedTask.remainingKm in 1..100) { notificationHelper?.showMaintenanceAlert(updatedTask.name, updatedTask.remainingKm) }
            }
        }
    }

    fun savePrefs(ctx: Context) {
        val prefs = ctx.getSharedPreferences("motoride_prefs", Context.MODE_PRIVATE).edit()
        prefs.putString("profile_uri", profileImageUri?.toString())
        prefs.putFloat("profile_scale", profileScale); prefs.putFloat("profile_ox", profileOffset.x); prefs.putFloat("profile_oy", profileOffset.y)
        prefs.putLong("theme_color", appThemeColor.value.toLong())
        prefs.putInt("streak_days", streakDays)
        parkingLocation?.let { prefs.putFloat("park_lat", it.latitude.toFloat()); prefs.putFloat("park_lon", it.longitude.toFloat()) }
        prefs.apply()
    }

    fun addTask(name: String, intervalKm: Int, lastKm: Int, intervalMonths: Int = 6) { 
        selectedVehicleId?.let { vid -> 
            viewModelScope.launch { 
                val currentOdometer = selectedVehicle?.odometer ?: 0
                val taskToInsert = MaintenanceTask(
                    vehicleId = vid, 
                    name = name, 
                    intervalKm = intervalKm, 
                    intervalMonths = intervalMonths, 
                    lastMileage = lastKm, 
                    currentMileage = currentOdometer
                )
                dao?.insertTask(taskToInsert) 
            } 
        } 
    }
    fun addTaskTime(name: String, date: LocalDate, intervalMonths: Int = 6) { 
        selectedVehicleId?.let { vid -> 
            viewModelScope.launch { 
                val taskToInsert = MaintenanceTask(vehicleId=vid, name=name, nextCheckDate=date, intervalMonths=intervalMonths)
                dao?.insertTask(taskToInsert)
            } 
        } 
    }
    fun updateTask(task: MaintenanceTask) { viewModelScope.launch { dao?.insertTask(task) } }
    fun removeTask(task: MaintenanceTask, context: Context) { viewModelScope.launch { dao?.deleteTask(task); autoSync(context) } }
    fun addFuelLog(log: FuelLog, context: Context) { selectedVehicleId?.let { vid -> viewModelScope.launch { dao?.insertFuelLog(log.copy(vehicleId = vid)); autoSync(context) } } }
    fun removeFuelLog(log: FuelLog, context: Context) { viewModelScope.launch { dao?.deleteFuelLog(log); autoSync(context) } }
    fun addTrip(trip: Trip, context: Context) { selectedVehicleId?.let { vid -> viewModelScope.launch { dao?.insertTrip(trip.copy(vehicleId = vid)); autoSync(context) } } }
    fun removeTrip(trip: Trip, context: Context) { viewModelScope.launch { dao?.deleteTrip(trip); autoSync(context) } }
    
    fun addWorkshop(workshop: TrustedWorkshop, context: Context) { viewModelScope.launch { dao?.insertWorkshop(workshop); autoSync(context) } }
    fun removeWorkshop(workshop: TrustedWorkshop, context: Context) { viewModelScope.launch { dao?.deleteWorkshop(workshop); autoSync(context) } }

    fun updateDocument(doc: LegalDocument, date: LocalDate, context: Context) { viewModelScope.launch { dao?.insertDocument(doc.copy(issueDate = date)); autoSync(context) } }
    fun updateDocumentPdf(doc: LegalDocument, uri: Uri, context: Context) { 
        viewModelScope.launch { 
            val localPath = copyUriToInternal(uri, context, "doc_${doc.id}.pdf")
            dao?.insertDocument(doc.copy(pdfUri = localPath))
            autoSync(context) 
        } 
    }

    suspend fun copyUriToInternal(uri: Uri, context: Context, fileName: String): String? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output -> input.copyTo(output) }
            }
            file.absolutePath
        } catch (e: Exception) { null }
    }

    fun downloadManual(vehicle: Vehicle, urlStr: String, context: Context, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val localPath = withContext(Dispatchers.IO) {
                try {
                    val url = URL(urlStr)
                    val connection = url.openConnection() as HttpURLConnection
                    connection.requestMethod = "GET"
                    connection.connect()
                    
                    if (connection.contentType != "application/pdf" && !urlStr.lowercase().endsWith(".pdf")) {
                        return@withContext "INVALID"
                    }

                    val file = File(context.filesDir, "manual_${vehicle.id}.pdf")
                    connection.inputStream.use { input ->
                        FileOutputStream(file).use { output -> input.copyTo(output) }
                    }
                    file.absolutePath
                } catch (e: Exception) { null }
            }

            when (localPath) {
                "INVALID" -> Toast.makeText(context, "Enlace inválido: Solo se admiten archivos PDF", Toast.LENGTH_LONG).show()
                null -> Toast.makeText(context, "Error al descargar el manual", Toast.LENGTH_SHORT).show()
                else -> {
                    updateVehicle(vehicle.copy(manualPdfUri = localPath, manualUrl = urlStr), context)
                    onSuccess()
                }
            }
        }
    }
    fun toggleDocument(doc: LegalDocument, context: Context) { 
        if (doc.name == "SOAT" || doc.name == "Técnico-Mecánica") { Toast.makeText(context, "Este trámite no se puede desactivar", Toast.LENGTH_SHORT).show(); return }
        viewModelScope.launch { dao?.insertDocument(doc.copy(isEnabled = !doc.isEnabled)); autoSync(context) } 
    }
    fun markAsDone(task: MaintenanceTask, record: ServiceRecord, context: Context): Boolean {
        if (task.nextCheckDate == null && record.mileage < task.currentMileage) { Toast.makeText(context, "Kilometraje inválido", Toast.LENGTH_SHORT).show(); return false }
        viewModelScope.launch { 
            val updatedTask = task.copy(
                lastMileage = record.mileage,
                currentMileage = record.mileage,
                nextCheckDate = if (task.intervalMonths > 0) record.date.plusMonths(task.intervalMonths.toLong()) else null,
                history = task.history + record
            )
            dao?.insertTask(updatedTask)
            if (record.mileage > (selectedVehicle?.odometer ?: 0)) updateOdometer(record.mileage, context)
            autoSync(context) 
        }
        return true
    }

    fun getAverageKmPerMonth(): Double {
        if (fuelLogs.size < 2) return 0.0
        val oldest = fuelLogs.last()
        val newest = fuelLogs.first()
        val totalKm = newest.mileage - oldest.mileage
        val days = ChronoUnit.DAYS.between(oldest.date, newest.date).coerceAtLeast(1)
        return (totalKm.toDouble() / days.toDouble()) * 30.0
    }

    fun getMonthlyExpenses(): Map<Int, Double> {
        val expenses = mutableMapOf<Int, Double>()
        val currentYear = LocalDate.now().year
        for (i in 1..12) expenses[i] = 0.0
        tasks.forEach { task -> task.history.filter { it.date.year == currentYear }.forEach { record -> val cost = (record.partCost.toDoubleOrNull() ?: 0.0) + (record.laborCost.toDoubleOrNull() ?: 0.0); val month = record.date.monthValue; expenses[month] = (expenses[month] ?: 0.0) + cost } }
        fuelLogs.filter { it.date.year == currentYear }.forEach { log -> val month = log.date.monthValue; expenses[month] = (expenses[month] ?: 0.0) + log.totalCost }
        return expenses
    }
}

// --- UI COMPONENTS ---

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MotorideTheme {
                val viewModel: MaintenanceViewModel = viewModel()
                val context = LocalContext.current
                viewModel.init(context)
                val permissionsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
                LaunchedEffect(Unit) { 
                    permissionsLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    
                    // Solicitar ignorar optimización de batería para notificaciones confiables
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        val intent = Intent()
                        val packageName = context.packageName
                        val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                            intent.action = android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                            intent.data = Uri.parse("package:$packageName")
                            context.startActivity(intent)
                        }
                    }
                }
                if (viewModel.currentUser == null) LoginScreen(onLoginSuccess = { viewModel.currentUser = it; viewModel.restoreFromCloud(context) })
                else MainScreen(viewModel)
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: MaintenanceViewModel) {
    var showInsuranceEdit by remember { mutableStateOf(false) }
    val hasVehicles = viewModel.vehicles.isNotEmpty()

    // Force screen to MyBike if no vehicles
    LaunchedEffect(hasVehicles) {
        if (!hasVehicles) {
            viewModel.currentScreen = Screen.MyBike
        }
    }
    
    Scaffold(
        bottomBar = {
            if (hasVehicles) {
                NavigationBar(containerColor = Color.White) {
                    val screens = listOf(Screen.MyBike, Screen.Ruta, Screen.Finance)
                    screens.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, null) }, label = { Text(screen.label) },
                            selected = viewModel.currentScreen == screen, onClick = { viewModel.currentScreen = screen },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = viewModel.appThemeColor, selectedTextColor = viewModel.appThemeColor, unselectedIconColor = Color.Gray)
                        )
                    }
                }
            }
        }
    ) { innerPadding -> 
        Box(modifier = Modifier.padding(innerPadding)) { 
            when (viewModel.currentScreen) { 
                Screen.MyBike -> MaintenanceApp(viewModel)
                Screen.Ruta -> if (hasVehicles) TouringScreen(viewModel, onEditInsurance = { showInsuranceEdit = true })
                Screen.Finance -> if (hasVehicles) FinanceScreen(viewModel) 
            } 

            viewModel.activePdfPath?.let { path ->
                InternalPdfViewer(pdfPath = path, onDismiss = { viewModel.activePdfPath = null })
            }

            if (viewModel.isRestoring) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)).clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.padding(32.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val infiniteTransition = rememberInfiniteTransition(label = "")
                            val rotation by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(animation = tween(1500, easing = LinearEasing), repeatMode = RepeatMode.Restart), label = ""
                            )
                            
                            Box(modifier = Modifier.size(80.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    modifier = Modifier.fillMaxSize(),
                                    color = viewModel.appThemeColor,
                                    strokeWidth = 6.dp,
                                    trackColor = viewModel.appThemeColor.copy(alpha = 0.1f)
                                )
                                Icon(
                                    Icons.Default.CloudDownload, 
                                    null, 
                                    modifier = Modifier.size(40.dp).graphicsLayer(rotationZ = rotation),
                                    tint = viewModel.appThemeColor
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(24.dp))
                            Text("Recuperando Motoride", fontWeight = FontWeight.Black, fontSize = 20.sp, color = PrimarySlate)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Estamos trayendo tu garaje desde la nube. Esto tomará solo unos segundos...",
                                textAlign = TextAlign.Center,
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        } 
    }
    
    if (showInsuranceEdit) {
        val context = LocalContext.current
        InsuranceEditDialog(
            onDismiss = { showInsuranceEdit = false },
            currentName = viewModel.selectedVehicle?.insuranceName ?: "",
            currentPhone = viewModel.selectedVehicle?.insurancePhone ?: "",
            currentPdf = viewModel.selectedVehicle?.insurancePdfUri?.let { Uri.parse(it) },
            onConfirm = { n, p, pdf -> 
                viewModel.selectedVehicle?.let { vehicle ->
                    viewModel.viewModelScope.launch {
                        val localPath = pdf?.let { viewModel.copyUriToInternal(it, context, "insurance_${vehicle.id}.pdf") }
                        viewModel.updateVehicle(vehicle.copy(insuranceName = n, insurancePhone = p, insurancePdfUri = localPath), context) 
                    }
                }
                showInsuranceEdit = false 
            }
        )
    }
}

@Composable
fun LoginScreen(onLoginSuccess: (FirebaseUser) -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = CredentialManager.create(context)

    Box(modifier = Modifier.fillMaxSize().background(PrimarySlate)) {
        // Decorative background elements
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(color = Color.White.copy(alpha = 0.05f), radius = 400f, center = Offset(size.width * 0.1f, size.height * 0.1f))
            drawCircle(color = Color.White.copy(alpha = 0.03f), radius = 600f, center = Offset(size.width * 0.9f, size.height * 0.9f))
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(180.dp).shadow(24.dp, CircleShape),
                shape = CircleShape,
                color = Color.White,
                tonalElevation = 8.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier.padding(24.dp).fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                "MOTORIDE",
                color = Color.White,
                fontSize = 42.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp
            )
            Text(
                "BITÁCORA DE RUTA PROFESIONAL",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(64.dp))

            Button(
                onClick = {
                    coroutineScope.launch {
                        try {
                            val googleIdOption = GetGoogleIdOption.Builder()
                                .setFilterByAuthorizedAccounts(false)
                                .setServerClientId("701130681283-5nk9or506pfvmr87enfn9jcolked9ka8.apps.googleusercontent.com")
                                .setAutoSelectEnabled(true)
                                .build()
                            val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
                            val result = credentialManager.getCredential(context = context, request = request)
                            handleSignIn(result, onLoginSuccess)
                        } catch (e: Exception) {
                            FirebaseAuth.getInstance().signInAnonymously().addOnSuccessListener { onLoginSuccess(it.user!!) }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(64.dp).shadow(12.dp, RoundedCornerShape(20.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Default.Login, null, tint = PrimarySlate)
                Spacer(modifier = Modifier.width(16.dp))
                Text("Entrar con Google", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = PrimarySlate)
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CloudDone, null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sincronización en tiempo real", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Desarrollado por Xiua Electronics S.A.S", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        
        Row(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LabelChip("MANTENIMIENTO")
            LabelChip("TOURING")
            LabelChip("FINANZAS")
        }
    }
}

@Composable
fun LabelChip(text: String) {
    Text(text, color = Color.White.copy(alpha = 0.3f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
}

private fun handleSignIn(result: GetCredentialResponse, onLoginSuccess: (FirebaseUser) -> Unit) {
    val credential = result.credential
    if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data); val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null); FirebaseAuth.getInstance().signInWithCredential(authCredential).addOnSuccessListener { onLoginSuccess(it.user!!) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceApp(viewModel: MaintenanceViewModel = viewModel()) {
    var showAddDialog by remember { mutableStateOf(false) }; var showSettings by remember { mutableStateOf(false) }; var showInsuranceEdit by remember { mutableStateOf(false) }; var showManualEdit by remember { mutableStateOf(false) }; var showHelp by remember { mutableStateOf(false) }; var menuExpanded by remember { mutableStateOf(false) }; var adjustImageUri by remember { mutableStateOf<Uri?>(null) }; var adjustingProfile by remember { mutableStateOf(false) }; var adjustingBike by remember { mutableStateOf(false) }; var showOdometerEdit by remember { mutableStateOf(false) }; var showGarage by remember { mutableStateOf(false) }
    var showEditVehicle by remember { mutableStateOf(false) }
    var showDataPrivacy by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showHealthDetails by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<MaintenanceTask?>(null) }
    var showAddWorkshop by remember { mutableStateOf(false) }
    val context = LocalContext.current
    
    val profilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                adjustImageUri = uri; adjustingProfile = true
            } catch (e: Exception) { adjustImageUri = uri; adjustingProfile = true }
        }
    }
    
    val bikePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                adjustImageUri = uri; adjustingBike = true
            } catch (e: Exception) { adjustImageUri = uri; adjustingBike = true }
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) { 
                        Surface(
                            modifier = Modifier.size(42.dp).shadow(4.dp, CircleShape),
                            shape = CircleShape,
                            color = Color.White
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logo), 
                                contentDescription = null,
                                modifier = Modifier.padding(1.dp).fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.clickable { showGarage = true }) { 
                            Text(viewModel.selectedVehicle?.name?.uppercase() ?: "MOTORIDE", fontWeight = FontWeight.Black, letterSpacing = 1.sp, fontSize = 18.sp)
                            Text("${viewModel.selectedVehicle?.odometer ?: 0} km", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.8f)) 
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.3f))) { 
                            if (viewModel.profileImageUri != null) AsyncImage(model = viewModel.profileImageUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = viewModel.profileScale, scaleY = viewModel.profileScale, translationX = viewModel.profileOffset.x, translationY = viewModel.profileOffset.y)) 
                            else Icon(Icons.Default.Person, null, modifier = Modifier.align(Alignment.Center), tint = Color.White) 
                        } 
                    } 
                },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = viewModel.appThemeColor, titleContentColor = Color.White),
                    actions = { 
                        if (viewModel.vehicles.isNotEmpty()) {
                            IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Default.MoreVert, null, tint = Color.White) }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) { 
                                DropdownMenuItem(text = { Text("Mi Perfil") }, onClick = { menuExpanded = false; profilePicker.launch(arrayOf("image/*")) }, leadingIcon = { Icon(Icons.Default.AccountCircle, null) })
                                DropdownMenuItem(text = { Text("Foto de la Moto") }, onClick = { menuExpanded = false; bikePicker.launch(arrayOf("image/*")) }, leadingIcon = { Icon(Icons.Default.AddAPhoto, null) })
                                HorizontalDivider()
                                DropdownMenuItem(text = { Text("Actualizar Kilometraje") }, onClick = { menuExpanded = false; showOdometerEdit = true }, leadingIcon = { Icon(Icons.Default.Speed, null) })
                                DropdownMenuItem(text = { Text("Seguro / Asistencia") }, onClick = { menuExpanded = false; showInsuranceEdit = true }, leadingIcon = { Icon(Icons.Default.Shield, null) })
                                DropdownMenuItem(text = { Text("Manual de la Moto") }, onClick = { menuExpanded = false; showManualEdit = true }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null) })
                                DropdownMenuItem(text = { Text("Tratamiento de Datos") }, onClick = { menuExpanded = false; showDataPrivacy = true }, leadingIcon = { Icon(Icons.Default.Gavel, null) })
                                DropdownMenuItem(text = { Text("Ajustes") }, onClick = { menuExpanded = false; showSettings = true }, leadingIcon = { Icon(Icons.Default.Palette, null) })
                                DropdownMenuItem(text = { Text("Ayuda") }, onClick = { menuExpanded = false; showHelp = true }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.Help, null) })
                                DropdownMenuItem(text = { Text("Acerca de") }, onClick = { menuExpanded = false; showAbout = true }, leadingIcon = { Icon(Icons.Default.Info, null) })
                                DropdownMenuItem(text = { Text("Cerrar Sesión") }, onClick = { menuExpanded = false; viewModel.logout(context) }, leadingIcon = { Icon(Icons.Default.Logout, null) }) 
                            } 
                        } else {
                            // Only logout is allowed if no vehicle
                            IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Default.MoreVert, null, tint = Color.White) }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Cerrar Sesión") }, onClick = { menuExpanded = false; viewModel.logout(context) }, leadingIcon = { Icon(Icons.Default.Logout, null) })
                            }
                        }
                    }
                )
                if (viewModel.isSyncing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color.White, trackColor = viewModel.appThemeColor.copy(alpha = 0.5f))
            }
        },
        floatingActionButton = { 
            if (viewModel.vehicles.isNotEmpty()) {
                FloatingActionButton(onClick = { showAddDialog = true }, containerColor = viewModel.appThemeColor, shape = CircleShape) { Icon(Icons.Default.Add, null, tint = Color.White) } 
            }
        }
    ) { innerPadding ->
        if (viewModel.vehicles.isEmpty()) {
            // PANTALLA DE BIENVENIDA (ONBOARDING)
            var showAddVehicle by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier.fillMaxSize().padding(innerPadding).background(Color.White),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(120.dp).shadow(12.dp, CircleShape),
                    shape = CircleShape,
                    color = PrimarySlate.copy(alpha = 0.05f)
                ) {
                    Icon(Icons.Default.TwoWheeler, null, modifier = Modifier.padding(24.dp).fillMaxSize(), tint = PrimarySlate)
                }
                Spacer(modifier = Modifier.height(32.dp))
                Text("¡BIENVENIDO, PILOTO!", fontSize = 28.sp, fontWeight = FontWeight.Black, color = PrimarySlate)
                Text("Registra tu primera máquina para empezar a llevar el control profesional de tus rutas y mantenimientos.", modifier = Modifier.padding(horizontal = 40.dp), textAlign = TextAlign.Center, color = Color.Gray, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(48.dp))
                Button(
                    onClick = { showAddVehicle = true }, 
                    shape = RoundedCornerShape(24.dp), 
                    modifier = Modifier.height(64.dp).fillMaxWidth().padding(horizontal = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimarySlate)
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Añadir mi primera Moto", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                }
            }
            if (showAddVehicle) AddVehicleDialog(onDismiss = { showAddVehicle = false }, onConfirm = { n, b, m, p, y, oil, oct, pfs, pfl, prs, prl, df, dr -> viewModel.addVehicle(n, context, b, m, year = y, plate = p, oil = oil, octane = oct, pfs = pfs, pfl = pfl, prs = prs, prl = prl, dotF = df, dotR = dr); showAddVehicle = false })
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).background(Color(0xFFF8F9FA))) {
                Box(modifier = Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)).background(viewModel.appThemeColor)) {
                    val v = viewModel.selectedVehicle
                    if (v?.imageBase64 != null) {
                        val bitmap = remember(v.imageBase64) {
                            try {
                                val bytes = android.util.Base64.decode(v.imageBase64, android.util.Base64.DEFAULT)
                                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            } catch (e: Exception) { null }
                        }
                        bitmap?.let { 
                            Image(
                                bitmap = it.asImageBitmap(), 
                                contentDescription = null, 
                                contentScale = ContentScale.Crop, 
                                modifier = Modifier.fillMaxSize().alpha(0.5f).graphicsLayer(scaleX = v.imageScale, scaleY = v.imageScale, translationX = v.imageOffsetX, translationY = v.imageOffsetY)
                            ) 
                        }
                    }
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)))))
                    
                    // Contenedor para alinear chips y botones horizontalmente
                    Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
                        // Lado izquierdo: Chips y Salud
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showHealthDetails = true }
                        ) {
                            val animatedProgress by animateFloatAsState(targetValue = viewModel.bikeHealthScore ?: 0f, animationSpec = tween(1500, easing = FastOutSlowInEasing), label = "")
                            val healthColor = when { viewModel.bikeHealthScore == null -> Color.White; viewModel.bikeHealthScore!! >= 0.9f -> StatusGreen; viewModel.bikeHealthScore!! >= 0.7f -> StatusOrange; else -> StatusRed }
                            CircularProgressIndicator(progress = { animatedProgress }, modifier = Modifier.size(70.dp), color = healthColor, trackColor = Color.Black.copy(alpha = 0.2f), strokeWidth = 6.dp)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                val healthLabel = viewModel.bikeHealthScore?.let { if (it >= 0.9f) "EXCELENTE" else if (it >= 0.7f) "BUENO" else if (it >= 0.5f) "REGULAR" else "CRÍTICO" } ?: "SIN DATOS"
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(healthLabel, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                                    HelpIcon("Salud de la Moto", "Este puntaje refleja el estado general basado en mantenimientos, documentos y consumo.")
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(color = Color.Black.copy(alpha = 0.3f), shape = RoundedCornerShape(16.dp), modifier = Modifier.height(32.dp)) { Row(modifier = Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.LocalFireDepartment, null, tint = Color(0xFFFFA500), modifier = Modifier.size(16.dp)); Text(" ${viewModel.streakDays} d", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) } }
                                    Surface(color = Color.Black.copy(alpha = 0.3f), shape = RoundedCornerShape(16.dp), modifier = Modifier.height(32.dp)) { Row(modifier = Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.EmojiEvents, null, tint = Color.Yellow, modifier = Modifier.size(16.dp)); Text(" ${viewModel.level}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) } }
                                }
                            }
                        }

                        // Botones de acción flotantes (Manual y Garaje) - Alineados verticalmente a la derecha
                        Column(modifier = Modifier.align(Alignment.BottomEnd), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Botón Manual
                            if (v?.manualUrl?.isNotBlank() == true || v?.manualPdfUri != null) {
                                FilledTonalButton(
                                    onClick = { 
                                        v.manualPdfUri?.let { viewModel.activePdfPath = it }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.Black.copy(alpha = 0.3f), contentColor = Color.White),
                                    modifier = Modifier.height(32.dp).width(130.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Manual", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Botón Mi Garaje
                            FilledTonalButton(
                                onClick = { showGarage = true },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.Black.copy(alpha = 0.3f), contentColor = Color.White),
                                modifier = Modifier.height(32.dp).width(130.dp)
                            ) {
                                Icon(Icons.Default.Garage, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mi Garaje", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // FICHA TÉCNICA (SPECS) - MEJORADA
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("FICHA TÉCNICA (SPECS)", fontWeight = FontWeight.ExtraBold, color = Color.DarkGray, fontSize = 14.sp, letterSpacing = 1.sp)
                        HelpIcon("Ficha Técnica", "Mantén actualizados los datos de tu moto para que las alertas de mantenimiento sean precisas.")
                    }
                    IconButton(onClick = { showEditVehicle = true }, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Edit, null, tint = PrimarySlate, modifier = Modifier.size(16.dp)) }
                }
                Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { showEditVehicle = true }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                SpecItem(Icons.Default.TwoWheeler, "Marca", viewModel.selectedVehicle?.brand?.ifBlank { "--" } ?: "--")
                                SpecItem(Icons.Default.ModelTraining, "Modelo", viewModel.selectedVehicle?.model?.ifBlank { "--" } ?: "--")
                                SpecItem(Icons.Default.CalendarToday, "Año", viewModel.selectedVehicle?.year?.ifBlank { "--" } ?: "--")
                                SpecItem(Icons.Default.CreditCard, "Placa", viewModel.selectedVehicle?.plate?.ifBlank { "--" } ?: "--")
                            }
                            VerticalDivider(modifier = Modifier.height(130.dp).padding(horizontal = 16.dp), thickness = 1.dp, color = Color.LightGray.copy(alpha = 0.3f))
                            Column(modifier = Modifier.weight(1.5f)) {
                                SpecItem(Icons.Default.OilBarrel, "Aceite", viewModel.selectedVehicle?.oilType?.ifBlank { "No definido" } ?: "No definido")
                                SpecItem(Icons.Default.LocalGasStation, "Octanaje", viewModel.selectedVehicle?.octane?.ifBlank { "--" } ?: "--")
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("PRESIÓN LLANTAS (PSI)", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column { Text(" ", fontSize = 10.sp); Text("DEL.", fontSize = 10.sp, fontWeight = FontWeight.Bold); Text("TRA.", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("SOLO", fontSize = 9.sp, color = Color.Gray); Text(viewModel.selectedVehicle?.tirePressureFrontSolo ?: "--", fontSize = 11.sp, fontWeight = FontWeight.Black); Text(viewModel.selectedVehicle?.tirePressureRearSolo ?: "--", fontSize = 11.sp, fontWeight = FontWeight.Black) }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("CARGA", fontSize = 9.sp, color = Color.Gray); Text(viewModel.selectedVehicle?.tirePressureFrontLoad ?: "--", fontSize = 11.sp, fontWeight = FontWeight.Black); Text(viewModel.selectedVehicle?.tirePressureRearLoad ?: "--", fontSize = 11.sp, fontWeight = FontWeight.Black) }
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("TRÁMITES LEGALES", fontWeight = FontWeight.ExtraBold, color = Color.DarkGray, fontSize = 15.sp, letterSpacing = 1.sp)
                    HelpIcon("Trámites", "Gestiona SOAT, Tecno y Seguro. Adjunta los PDFs para tenerlos disponibles sin internet.")
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { 
                    if (viewModel.documents.isEmpty()) repeat(2) { PlaceholderCard() } 
                    else viewModel.documents.forEach { doc -> 
                        LegalDocumentCard(
                            doc, 
                            onUpdateDate = { newDate -> 
                                viewModel.updateDocument(doc, newDate, context)
                                // Abrir calendario automáticamente al actualizar fecha
                                val intent = Intent(Intent.ACTION_INSERT)
                                    .setData(CalendarContract.Events.CONTENT_URI)
                                    .putExtra(CalendarContract.Events.TITLE, "Motoride: Vence ${doc.name}")
                                    .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, newDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
                                    .putExtra(CalendarContract.Events.DESCRIPTION, "Renovación de ${doc.name} para la moto.")
                                context.startActivity(intent)
                            }, 
                            onUpdatePdf = { viewModel.updateDocumentPdf(doc, it, context) }, 
                            onOpenPdf = { viewModel.activePdfPath = it },
                            onToggle = { viewModel.toggleDocument(doc, context) }
                        ) 
                    } 
                }
                Row(modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("MANTENIMIENTO", fontWeight = FontWeight.ExtraBold, color = Color.DarkGray, fontSize = 15.sp, letterSpacing = 1.sp)
                    HelpIcon("Mantenimiento", "Configura alertas preventivas. La app te avisará según el kilometraje o la fecha que definas.")
                }
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (viewModel.tasks.isEmpty()) {
                        Card(modifier = Modifier.fillMaxWidth().padding(32.dp), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.NotificationsActive, null, tint = Color.LightGray, modifier = Modifier.size(48.dp))
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("¡Empieza aquí!", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text("Configura tu primera alerta de mantenimiento para que Motoride te cuide.", textAlign = TextAlign.Center, color = Color.Gray, fontSize = 14.sp)
                            }
                        }
                    } else {
                        viewModel.tasks.forEach { task -> 
                            MaintenanceCard(
                                task = task, 
                                onDone = { record -> viewModel.markAsDone(task, record, context) }, 
                                onEdit = { editingTask = it },
                                onDelete = { viewModel.removeTask(task, context) }
                            ) 
                        } 
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("TALLERES DE CONFIANZA", fontWeight = FontWeight.ExtraBold, color = Color.DarkGray, fontSize = 15.sp, letterSpacing = 1.sp)
                    IconButton(onClick = { showAddWorkshop = true }) { Icon(Icons.Default.Add, null, tint = viewModel.appThemeColor) }
                }
                
                if (viewModel.trustedWorkshops.isEmpty()) {
                    Text("No has guardado talleres aún.", modifier = Modifier.padding(horizontal = 20.dp), color = Color.Gray, fontSize = 12.sp)
                } else {
                    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        viewModel.trustedWorkshops.forEach { workshop ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.3f))
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Handyman, null, tint = viewModel.appThemeColor)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(workshop.name, fontWeight = FontWeight.Bold)
                                        if (workshop.address.isNotBlank()) Text(workshop.address, fontSize = 12.sp, color = Color.Gray)
                                        if (workshop.phone.isNotBlank()) Text(workshop.phone, fontSize = 12.sp, color = PrimarySlate, fontWeight = FontWeight.Bold)
                                    }
                                    if (workshop.phone.isNotBlank()) {
                                        IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${workshop.phone}"))) }) { 
                                            Icon(Icons.Default.Phone, null, tint = StatusGreen) 
                                        }
                                    }
                                    IconButton(onClick = { viewModel.removeWorkshop(workshop, context) }) { 
                                        Icon(Icons.Default.Delete, null, tint = Color.LightGray) 
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
    if (showAddWorkshop) {
        AddWorkshopDialog(
            onDismiss = { showAddWorkshop = false },
            onConfirm = { name, phone, address, notes ->
                viewModel.addWorkshop(TrustedWorkshop(name = name.uppercase(), phone = phone, address = address.uppercase(), notes = notes.uppercase()), context)
                showAddWorkshop = false
            }
        )
    }
    if (showOdometerEdit) OdometerEditDialog(onDismiss = { showOdometerEdit = false }, currentKm = viewModel.selectedVehicle?.odometer ?: 0, onConfirm = { viewModel.updateOdometer(it, context); showOdometerEdit = false })
    if (adjustingProfile && adjustImageUri != null) ImageAdjustDialog(uri = adjustImageUri!!, onDismiss = { adjustingProfile = false }, onConfirm = { s, o -> viewModel.profileImageUri = adjustImageUri; viewModel.profileScale = s; viewModel.profileOffset = o; viewModel.savePrefs(context); viewModel.backupToCloud(context, silent = true); adjustingProfile = false })
    if (adjustingBike && adjustImageUri != null) {
        ImageAdjustDialog(uri = adjustImageUri!!, onDismiss = { adjustingBike = false }, onConfirm = { s, o -> 
            viewModel.selectedVehicle?.let { v ->
                // Convert Uri to Base64 for the vehicle
                val inputStream = context.contentResolver.openInputStream(adjustImageUri!!)
                val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                val out = java.io.ByteArrayOutputStream()
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, out)
                val base64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.DEFAULT)
                viewModel.updateVehicle(v.copy(imageBase64 = base64, imageScale = s, imageOffsetX = o.x, imageOffsetY = o.y), context)
            }
            adjustingBike = false 
        })
    }
    if (showAddDialog) {
        val initialKm = viewModel.selectedVehicle?.odometer?.toString() ?: "0"
        AddTaskDialog(
            onDismiss = { showAddDialog = false }, 
            onConfirmKm = { n: String, i: Int, m: Int, mo: Int -> viewModel.addTask(n, i, m, mo); viewModel.autoSync(context); showAddDialog = false }, 
            onConfirmTime = { n: String, d: LocalDate, mo: Int -> 
                viewModel.addTaskTime(n, d, mo)
                viewModel.autoSync(context)
                // Abrir calendario automáticamente
                val intent = Intent(Intent.ACTION_INSERT)
                    .setData(CalendarContract.Events.CONTENT_URI)
                    .putExtra(CalendarContract.Events.TITLE, "Motoride: Revisión $n")
                    .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
                    .putExtra(CalendarContract.Events.DESCRIPTION, "Meta de mantenimiento programada en Motoride.")
                context.startActivity(intent)
                showAddDialog = false 
            },
            themeColor = viewModel.appThemeColor,
            initialBikeMileage = initialKm
        )
    }
    if (showInsuranceEdit) InsuranceEditDialog(onDismiss = { showInsuranceEdit = false }, currentName = viewModel.selectedVehicle?.insuranceName ?: "", currentPhone = viewModel.selectedVehicle?.insurancePhone ?: "", currentPdf = viewModel.selectedVehicle?.insurancePdfUri?.let { Uri.parse(it) }, onConfirm = { n, p, pdf -> viewModel.selectedVehicle?.let { viewModel.updateVehicle(it.copy(insuranceName = n, insurancePhone = p, insurancePdfUri = pdf?.toString()), context) }; showInsuranceEdit = false })
    if (showManualEdit) ManualEditDialog(
        onDismiss = { showManualEdit = false }, 
        currentUrl = viewModel.selectedVehicle?.manualUrl ?: "", 
        currentPdf = viewModel.selectedVehicle?.manualPdfUri?.let { Uri.parse(it) }, 
        onImportUrl = { urlStr ->
            viewModel.selectedVehicle?.let { v ->
                viewModel.downloadManual(v, urlStr, context) { showManualEdit = false }
            }
        },
        onConfirm = { url, pdf -> 
            viewModel.selectedVehicle?.let { v ->
                viewModel.viewModelScope.launch {
                    val localPath = pdf?.let { viewModel.copyUriToInternal(it, context, "manual_${v.id}.pdf") } ?: v.manualPdfUri
                    val finalUrl = if (url.isNotBlank() && !url.startsWith("http")) "https://$url" else url
                    viewModel.updateVehicle(v.copy(manualUrl = finalUrl, manualPdfUri = localPath), context)
                }
            }
            showManualEdit = false 
        }
    )
    if (showSettings) SettingsDialog(onDismiss = { showSettings = false }, viewModel = viewModel)
    if (showHelp) HelpDialog(onDismiss = { showHelp = false })
    if (showGarage) GarageDialog(onDismiss = { showGarage = false }, viewModel = viewModel)
    if (showEditVehicle) {
        viewModel.selectedVehicle?.let { v ->
            AddVehicleDialog(
                onDismiss = { showEditVehicle = false },
                onConfirm = { n, b, m, p, y, oil, oct, pfs, pfl, prs, prl, df, dr -> 
                    viewModel.updateVehicle(v.copy(name = n, brand = b, model = m, plate = p, year = y, oilType = oil, octane = oct, tirePressureFrontSolo = pfs, tirePressureFrontLoad = pfl, tirePressureRearSolo = prs, tirePressureRearLoad = prl, frontTireDot = df, rearTireDot = dr), context)
                    showEditVehicle = false 
                },
                initialName = v.name, initialBrand = v.brand, initialModel = v.model, initialPlate = v.plate, initialYear = v.year, initialOil = v.oilType, initialOctane = v.octane, initialPfSolo = v.tirePressureFrontSolo, initialPfLoad = v.tirePressureFrontLoad, initialPrSolo = v.tirePressureRearSolo, initialPrLoad = v.tirePressureRearLoad, initialDotF = v.frontTireDot, initialDotR = v.rearTireDot
            )
        }
    }
    if (showDataPrivacy) DataPrivacyDialog(onDismiss = { showDataPrivacy = false })
    if (showAbout) AboutDialog(onDismiss = { showAbout = false })
    if (showHealthDetails) HealthDetailsDialog(onDismiss = { showHealthDetails = false }, viewModel = viewModel)
    if (editingTask != null) {
        EditTaskDialog(
            task = editingTask!!,
            onDismiss = { editingTask = null },
            onConfirm = { updatedTask -> 
                viewModel.updateTask(updatedTask)
                viewModel.autoSync(context)
                editingTask = null 
            }
        )
    }
}

@Composable
fun GarageDialog(onDismiss: () -> Unit, viewModel: MaintenanceViewModel) {
    var showAddVehicle by remember { mutableStateOf(false) }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mi Garaje", fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(viewModel.vehicles) { vehicle ->
                        Card(
                            onClick = { viewModel.selectVehicle(vehicle.id, context); onDismiss() },
                            colors = CardDefaults.cardColors(containerColor = if (viewModel.selectedVehicleId == vehicle.id) viewModel.appThemeColor.copy(alpha = 0.1f) else Color.White),
                            border = if (viewModel.selectedVehicleId == vehicle.id) BorderStroke(2.dp, viewModel.appThemeColor) else null
                        ) {
                            Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TwoWheeler, null, tint = if (viewModel.selectedVehicleId == vehicle.id) viewModel.appThemeColor else Color.Gray)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(vehicle.name, fontWeight = FontWeight.Bold)
                                    Text("${vehicle.brand} ${vehicle.model} • ${vehicle.plate}", fontSize = 12.sp, color = Color.Gray)
                                }
                                IconButton(onClick = { viewModel.deleteVehicle(vehicle, context) }) { Icon(Icons.Default.Delete, null, tint = Color.LightGray, modifier = Modifier.size(20.dp)) }
                            }
                        }
                    }
                }
                Button(onClick = { showAddVehicle = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Text("Agregar Moto") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
    if (showAddVehicle) AddVehicleDialog(onDismiss = { showAddVehicle = false }, onConfirm = { n, b, m, p, y, oil, oct, pfs, pfl, prs, prl, df, dr -> viewModel.addVehicle(n, context, b, m, year = y, plate = p, oil = oil, octane = oct, pfs = pfs, pfl = pfl, prs = prs, prl = prl, dotF = df, dotR = dr); showAddVehicle = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVehicleDialog(
    onDismiss: () -> Unit, 
    onConfirm: (String, String, String, String, String, String, String, String, String, String, String, String, String) -> Unit,
    initialName: String = "",
    initialBrand: String = "",
    initialModel: String = "",
    initialPlate: String = "",
    initialYear: String = "",
    initialOil: String = "MINERAL",
    initialOctane: String = "",
    initialPfSolo: String = "",
    initialPfLoad: String = "",
    initialPrSolo: String = "",
    initialPrLoad: String = "",
    initialDotF: String = "",
    initialDotR: String = ""
) {
    var name by remember { mutableStateOf(initialName) }; var brand by remember { mutableStateOf(initialBrand) }; var model by remember { mutableStateOf(initialModel) }; var plate by remember { mutableStateOf(initialPlate) }
    var year by remember { mutableStateOf(initialYear) }; var octane by remember { mutableStateOf(initialOctane) }
    var oil by remember { mutableStateOf(initialOil) }
    var pfSolo by remember { mutableStateOf(initialPfSolo) }; var pfLoad by remember { mutableStateOf(initialPfLoad) }
    var prSolo by remember { mutableStateOf(initialPrSolo) }; var prLoad by remember { mutableStateOf(initialPrLoad) }
    var dotF by remember { mutableStateOf(initialDotF) }; var dotR by remember { mutableStateOf(initialDotR) }
    
    var oilMenuExpanded by remember { mutableStateOf(false) }
    val oilTypes = listOf("MINERAL", "SEMISINTÉTICO", "SINTÉTICO")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialName.isEmpty()) "Nueva Motocicleta" else "Editar Motocicleta") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.uppercase() }, label = { Text("Nombre (Ej: Mi consentida)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = brand, onValueChange = { brand = it.uppercase() }, label = { Text("Marca") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = model, onValueChange = { model = it.uppercase() }, label = { Text("Modelo") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = plate, onValueChange = { plate = it.uppercase() }, label = { Text("Placa") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = year, onValueChange = { if (it.all { c -> c.isDigit() }) year = it }, label = { Text("Año") }, modifier = Modifier.weight(1f), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Ficha Técnica Rápidas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = oilMenuExpanded,
                        onExpandedChange = { oilMenuExpanded = !oilMenuExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = oil.uppercase(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tipo de Aceite") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = oilMenuExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = oilMenuExpanded, onDismissRequest = { oilMenuExpanded = false }) {
                            oilTypes.forEach { type ->
                                DropdownMenuItem(text = { Text(type) }, onClick = { oil = type; oilMenuExpanded = false })
                            }
                        }
                    }
                    OutlinedTextField(value = octane, onValueChange = { octane = it.uppercase() }, label = { Text("Octanaje") }, modifier = Modifier.weight(1f))
                }
                
                Text("Presión Llantas (PSI)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Delantera", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = pfSolo, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) pfSolo = it }, label = { Text("Solo") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                        OutlinedTextField(value = pfLoad, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) pfLoad = it }, label = { Text("Carga") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                        OutlinedTextField(value = dotF, onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) dotF = it }, label = { Text("DOT (WWYY)") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Trasera", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = prSolo, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) prSolo = it }, label = { Text("Solo") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                        OutlinedTextField(value = prLoad, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) prLoad = it }, label = { Text("Carga") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                        OutlinedTextField(value = dotR, onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) dotR = it }, label = { Text("DOT (WWYY)") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(name, brand, model, plate, year, oil, octane, pfSolo, pfLoad, prSolo, prLoad, dotF, dotR) }) { Text("Guardar") } }
    )
}

@Composable
fun OdometerEditDialog(onDismiss: () -> Unit, currentKm: Int, onConfirm: (Int) -> Unit) {
    var km by remember { mutableStateOf(currentKm.toString()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Actualizar Kilometraje Total") }, text = { OutlinedTextField(value = km, onValueChange = { if (it.all { c -> c.isDigit() }) km = it }, label = { Text("Kilometraje Actual") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)) }, confirmButton = { Button(onClick = { onConfirm(km.toIntOrNull() ?: currentKm) }) { Text("Guardar") } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TouringScreen(viewModel: MaintenanceViewModel, onEditInsurance: () -> Unit) {
    val context = LocalContext.current
    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    
    // Estados para dirección estructurada
    val addressTypes = listOf("Calle", "Carrera", "Avenida", "Transversal", "Diagonal")
    var selectedType by remember { mutableStateOf(addressTypes[0]) }
    var addrNum1 by remember { mutableStateOf("") }
    var addrNum2 by remember { mutableStateOf("") }
    var addrCity by remember { mutableStateOf("") }
    var typeMenuExpanded by remember { mutableStateOf(false) }

    // Estado para marcas de gasolina
    val gasBrands = listOf("Todas", "Terpel", "Primax", "Texaco", "Mobil", "Chevron", "Shell")
    var selectedGasBrand by remember { mutableStateOf(gasBrands[0]) }
    var gasMenuExpanded by remember { mutableStateOf(false) }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) userLocation = LatLng(loc.latitude, loc.longitude)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // --- CLIMA ARRIBA ---
        if (!showHistory) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Cloud, "Clima", tint = PrimarySlate, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text("Clima en Ruta", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text("Cielo Nublado", fontSize = 16.sp, fontWeight = FontWeight.Black)
                        Text("10% Prob. Lluvia", fontSize = 12.sp, color = StatusGreen)
                    }
                }
            }
        }

                SectionHeader("ASISTENCIA EN RUTA")
                InsuranceCard(
                    name = viewModel.selectedVehicle?.insuranceName ?: "",
                    phone = viewModel.selectedVehicle?.insurancePhone ?: "",
                    pdfUri = viewModel.selectedVehicle?.insurancePdfUri?.let { Uri.parse(it) },
                    themeColor = viewModel.appThemeColor,
                    onClick = { onEditInsurance() } // Se habilita la edición desde aquí
                )

                Row(modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("PLANEAR RECORRIDO", fontWeight = FontWeight.ExtraBold, color = Color.DarkGray, fontSize = 15.sp, letterSpacing = 1.sp)
                    HelpIcon("Rutas", "Guarda tu ubicación de parqueo y planifica rutas. La app te guiará de regreso a tu moto.")
                }
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            userLocation?.let { 
                                viewModel.parkingLocation = it
                                viewModel.savePrefs(context)
                                Toast.makeText(context, "📍 Ubicación de la moto guardada", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = viewModel.appThemeColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PinDrop, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Parqueé Aquí", fontSize = 12.sp)
                    }
                    
                    if (viewModel.parkingLocation != null) {
                        Button(
                            onClick = {
                                viewModel.parkingLocation?.let {
                                    val gmmIntentUri = Uri.parse("google.navigation:q=${it.latitude},${it.longitude}&mode=w")
                                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                                    context.startActivity(mapIntent)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.DirectionsWalk, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("¿Mi Moto?", fontSize = 12.sp)
                        }
                    }
                }
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Estructura de Destino", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = typeMenuExpanded,
                        onExpandedChange = { typeMenuExpanded = it },
                        modifier = Modifier.weight(1.5f)
                    ) {
                        OutlinedTextField(
                            value = selectedType,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuExpanded) },
                            modifier = Modifier.menuAnchor(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(expanded = typeMenuExpanded, onDismissRequest = { typeMenuExpanded = false }) {
                            addressTypes.forEach { type ->
                                DropdownMenuItem(text = { Text(type) }, onClick = { selectedType = type; typeMenuExpanded = false })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = addrNum1,
                        onValueChange = { addrNum1 = it },
                        label = { Text("Num.") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = addrNum2,
                        onValueChange = { addrNum2 = it },
                        label = { Text("# Detalle") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = addrCity,
                        onValueChange = { addrCity = it },
                        label = { Text("Ciudad") },
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (addrNum1.isNotBlank() && addrCity.isNotBlank()) {
                                val fullDestination = "$selectedType $addrNum1 # $addrNum2, $addrCity"
                                viewModel.addTrip(Trip(origin = "Ubicación Actual", destination = fullDestination), context)
                                val gmmIntentUri = Uri.parse("google.navigation:q=$fullDestination")
                                val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { 
                                    setPackage("com.google.android.apps.maps") 
                                }
                                try {
                                    context.startActivity(mapIntent)
                                } catch (e: Exception) {
                                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$fullDestination"))
                                    context.startActivity(webIntent)
                                }
                            } else {
                                Toast.makeText(context, "Completa el número y la ciudad", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Arrancar Ruta", fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { showHistory = !showHistory }) { Icon(Icons.Default.History, null) }
                }
            }
        }

        if (showHistory) {
            Column(modifier = Modifier.padding(horizontal = 16.dp).heightIn(max = 300.dp)) {
                viewModel.trips.forEach { trip ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Route, null, tint = PrimarySlate)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${trip.origin} → ${trip.destination}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(trip.date.toString(), fontSize = 12.sp, color = Color.Gray)
                            }
                            IconButton(onClick = { viewModel.removeTrip(trip, context) }) { Icon(Icons.Default.Delete, null, tint = Color.LightGray) }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader("SERVICIOS CERCANOS")
                
                // Selector de Marca de Gasolina
                Text("Marca de Gasolinera Preferida", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.padding(bottom = 8.dp))
                ExposedDropdownMenuBox(
                    expanded = gasMenuExpanded,
                    onExpandedChange = { gasMenuExpanded = !gasMenuExpanded },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    OutlinedTextField(
                        value = selectedGasBrand,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gasMenuExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = viewModel.appThemeColor, unfocusedBorderColor = Color.LightGray)
                    )
                    ExposedDropdownMenu(
                        expanded = gasMenuExpanded,
                        onDismissRequest = { gasMenuExpanded = false }
                    ) {
                        gasBrands.forEach { brand ->
                            DropdownMenuItem(
                                text = { Text(brand) },
                                onClick = {
                                    selectedGasBrand = brand
                                    gasMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // POI Shortcuts
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PoiLargeButton(Icons.Default.LocalGasStation, "GASOLINERAS", viewModel.appThemeColor, Modifier.weight(1f)) { 
                            val query = if (selectedGasBrand == "Todas") "gas station" else "gasolinera $selectedGasBrand"
                            val gmmIntentUri = Uri.parse("geo:0,0?q=$query")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                            context.startActivity(mapIntent)
                        }
                        PoiLargeButton(Icons.Default.Build, "TALLERES", viewModel.appThemeColor, Modifier.weight(1f)) { 
                            val gmmIntentUri = Uri.parse("geo:0,0?q=motorcycle+workshop")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                            context.startActivity(mapIntent)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PoiLargeButton(Icons.Default.Restaurant, "RESTAURANTES", viewModel.appThemeColor, Modifier.weight(1f)) { 
                            val gmmIntentUri = Uri.parse("geo:0,0?q=restaurant")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                            context.startActivity(mapIntent)
                        }
                        PoiLargeButton(Icons.Default.Hotel, "HOSPEDAJE", viewModel.appThemeColor, Modifier.weight(1f)) { 
                            val gmmIntentUri = Uri.parse("geo:0,0?q=hotel")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                            context.startActivity(mapIntent)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                SectionHeader("SEGURIDAD")

                Button(
                    onClick = {
                        userLocation?.let { loc ->
                            val mapsUrl = "https://www.google.com/maps/search/?api=1&query=${loc.latitude},${loc.longitude}"
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, "📍 Mi ubicación actual: $mapsUrl")
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Compartir por..."))
                        } ?: Toast.makeText(context, "Buscando GPS...", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(56.dp).shadow(8.dp, RoundedCornerShape(16.dp))
                ) {
                    Icon(Icons.Default.Share, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enviar Ubicación (WhatsApp)", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun AddWorkshopDialog(onDismiss: () -> Unit, onConfirm: (String, String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo Taller de Confianza") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.uppercase() }, label = { Text("Nombre del Taller") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { if (it.all { c -> c.isDigit() }) phone = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone))
                OutlinedTextField(value = address, onValueChange = { address = it.uppercase() }, label = { Text("Dirección") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it.uppercase() }, label = { Text("Notas") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onConfirm(name, phone, address, notes) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun PoiLargeButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.height(100.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.Gray)
        }
    }
}

@Composable
fun FinanceScreen(viewModel: MaintenanceViewModel) {
    var showFuelDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val totalMaintenance = viewModel.tasks.sumOf { it.history.sumOf { (it.partCost.toDoubleOrNull() ?: 0.0) + (it.laborCost.toDoubleOrNull() ?: 0.0) } }
    val totalFuel = viewModel.fuelLogs.sumOf { it.totalCost }
    val monthlyData = viewModel.getMonthlyExpenses()
    
    val efficiencyRanking = viewModel.getGasEfficiencyRanking()
    val fuelAnomaly = viewModel.getFuelAnomaly()

    // Calcular rendimiento promedio y costo por KM
    val avgEfficiency = if (viewModel.fuelLogs.size >= 2) {
        val totalKm = viewModel.fuelLogs.first().mileage - viewModel.fuelLogs.last().mileage
        val totalLiters = viewModel.fuelLogs.drop(1).sumOf { it.liters }
        if (totalLiters > 0) String.format("%.1f km/L", totalKm / totalLiters) else "---"
    } else "Faltan datos"

    val costPerKm = if (viewModel.fuelLogs.size >= 2) {
        val totalKm = viewModel.fuelLogs.first().mileage - viewModel.fuelLogs.last().mileage
        val totalCost = viewModel.fuelLogs.drop(1).sumOf { it.totalCost }
        if (totalKm > 0) "$${String.format("%.0f", totalCost / totalKm)} / km" else "---"
    } else "---"

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("RESUMEN DE GASTOS", fontWeight = FontWeight.Black, fontSize = 24.sp, color = PrimarySlate)
            HelpIcon("Finanzas", "Monitorea tus gastos de combustible y mantenimiento. La app detectará si tu moto está consumiendo más de lo normal.")
        }
        Spacer(modifier = Modifier.height(24.dp))
        
        // Alerta de Anomalía
        fuelAnomaly?.let { msg ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9C4)),
                border = BorderStroke(1.dp, Color(0xFFFBC02D))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, null, tint = Color(0xFFFBC02D))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(msg, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5D4037))
                }
            }
        }

        // Ranking de Marcas
        if (efficiencyRanking.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                border = BorderStroke(1.dp, StatusGreen)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Stars, null, tint = StatusGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GASOLINA QUE MÁS RINDE", fontWeight = FontWeight.Black, color = StatusGreen)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val top = efficiencyRanking.first()
                    Text("Con ${top.first} tu moto rinde ${String.format("%.1f", top.second)} km/L", fontSize = 14.sp)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) { FinanceStatCard("Mantenimiento", "$${String.format("%.0f", totalMaintenance)}", Icons.Default.Build, viewModel.appThemeColor, Modifier.weight(1f)); FinanceStatCard("Combustible", "$${String.format("%.0f", totalFuel)}", Icons.Default.LocalGasStation, StatusGreen, Modifier.weight(1f)) }
        
        Spacer(modifier = Modifier.height(24.dp))
        Text("GASTO MENSUAL (Año Actual)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
        Spacer(modifier = Modifier.height(12.dp))
        ExpenseChart(monthlyData, viewModel.appThemeColor)
        
        Spacer(modifier = Modifier.height(24.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Speed, null, tint = PrimarySlate, modifier = Modifier.size(16.dp)); Spacer(modifier = Modifier.width(8.dp)); Text("Rendimiento", fontSize = 12.sp, color = Color.Gray) }
                    Text(avgEfficiency, fontWeight = FontWeight.Black, fontSize = 16.sp, color = PrimarySlate)
                }
            }
            Card(modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Payments, null, tint = StatusGreen, modifier = Modifier.size(16.dp)); Spacer(modifier = Modifier.width(8.dp)); Text("Costo x KM", fontSize = 12.sp, color = Color.Gray) }
                    Text(costPerKm, fontWeight = FontWeight.Black, fontSize = 16.sp, color = StatusGreen)
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp)); Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) { Text("HISTORIAL DE TANQUEO", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); TextButton(onClick = { showFuelDialog = true }) { Icon(Icons.Default.Add, null); Text("Añadir") } }
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(24.dp)) { Column(modifier = Modifier.padding(16.dp)) { if (viewModel.fuelLogs.isEmpty()) Text("No hay registros de combustible.", color = Color.Gray, modifier = Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center) else viewModel.fuelLogs.forEach { log -> Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(StatusGreen.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) { Icon(Icons.Default.LocalGasStation, null, tint = StatusGreen, modifier = Modifier.size(20.dp)) }; Spacer(modifier = Modifier.width(16.dp)); Column(modifier = Modifier.weight(1f)) { Text(log.brand.ifBlank { "Gasolinera" }, fontWeight = FontWeight.Bold); Text("${log.date} • ${log.mileage} km", fontSize = 12.sp, color = Color.Gray) }; Text("$${String.format("%.0f", log.totalCost)}", fontWeight = FontWeight.Black); IconButton(onClick = { viewModel.removeFuelLog(log, context) }) { Icon(Icons.Default.Delete, null, tint = Color.LightGray, modifier = Modifier.size(18.dp)) } }; HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f)) } } }
    }
    if (showFuelDialog) AddFuelDialog(onDismiss = { showFuelDialog = false }, onConfirm = { log -> viewModel.addFuelLog(log, context); if (log.mileage > (viewModel.selectedVehicle?.odometer ?: 0)) viewModel.updateOdometer(log.mileage, context); showFuelDialog = false })
}

@Composable
fun ExpenseChart(data: Map<Int, Double>, color: Color) {
    val maxExpense = data.values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val months = listOf("E", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
    
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.3f))) {
        Row(modifier = Modifier.padding(16.dp).height(150.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            for (i in 1..12) {
                val expense = data[i] ?: 0.0
                val barHeight = (expense / maxExpense * 100).coerceAtLeast(5.0).dp
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.width(12.dp).height(barHeight).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(if (expense > 0) color else Color.LightGray.copy(alpha = 0.3f)))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(months[i-1], fontSize = 10.sp, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun FinanceStatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier) { Card(modifier = modifier, shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))) { Column(modifier = Modifier.padding(16.dp)) { Icon(icon, null, tint = color); Spacer(modifier = Modifier.height(12.dp)); Text(label, fontSize = 12.sp, color = Color.Gray); Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, color = color) } } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFuelDialog(onDismiss: () -> Unit, onConfirm: (FuelLog) -> Unit) {
    var mileage by remember { mutableStateOf("") }; var liters by remember { mutableStateOf("") }; var cost by remember { mutableStateOf("") }; var brand by remember { mutableStateOf("") }
    val gasBrands = listOf("Terpel", "Primax", "Texaco", "Mobil", "Chevron", "Shell", "Gulf", "Petromil", "Biomax")
    var expanded by remember { mutableStateOf(false) }
    val filteredBrands = gasBrands.filter { it.contains(brand, ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss, 
        title = { Text("Registrar Tanqueo") }, 
        text = { 
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) { 
                OutlinedTextField(value = mileage, onValueChange = { if (it.all { c -> c.isDigit() }) mileage = it }, label = { Text("Kilometraje Actual") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                OutlinedTextField(value = liters, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) liters = it }, label = { Text("Litros/Galones") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                OutlinedTextField(value = cost, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) cost = it }, label = { Text("Costo Total") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                
                ExposedDropdownMenuBox(
                    expanded = expanded && brand.isNotEmpty() && filteredBrands.isNotEmpty(),
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it.uppercase(); expanded = true },
                        label = { Text("Marca/Estación") },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && brand.isNotEmpty()) }
                    )
                    if (brand.isNotEmpty() && filteredBrands.isNotEmpty()) {
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            filteredBrands.forEach { suggestion ->
                                DropdownMenuItem(
                                    text = { Text(suggestion) },
                                    onClick = {
                                        brand = suggestion.uppercase()
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            } 
        }, 
        confirmButton = { Button(onClick = { onConfirm(FuelLog(mileage = mileage.toIntOrNull() ?: 0, liters = liters.toDoubleOrNull() ?: 0.0, totalCost = cost.toDoubleOrNull() ?: 0.0, brand = brand)) }) { Text("Guardar") } }
    )
}

@Composable
fun SpecItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Icon(icon, null, tint = PrimarySlate, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(label, fontSize = 14.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color.Black)
        }
    }
}

@Composable
fun SectionHeader(title: String) { Text(title, modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 12.dp), fontWeight = FontWeight.ExtraBold, color = Color.DarkGray, fontSize = 14.sp, letterSpacing = 1.sp) }
@Composable
fun LegalDocumentCard(doc: LegalDocument, onUpdateDate: (LocalDate) -> Unit, onUpdatePdf: (Uri) -> Unit, onOpenPdf: (String) -> Unit, onToggle: () -> Unit) { 
    var showDatePicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
    
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                onUpdatePdf(uri)
            } catch (e: Exception) { onUpdatePdf(uri) }
        }
    }
    
    if (showDatePicker) { 
        val c = Calendar.getInstance()
        DatePickerDialog(context, { _, y, m, d -> onUpdateDate(LocalDate.of(y, m + 1, d)); showDatePicker = false }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show() 
    }

    Card(modifier = Modifier.width(170.dp).height(150.dp).clickable { onToggle() }.shadow(8.dp, RoundedCornerShape(24.dp)), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { 
        Column(modifier = Modifier.fillMaxSize().padding(16.dp).alpha(if (doc.isEnabled) 1f else 0.4f), verticalArrangement = Arrangement.SpaceBetween) { 
            Column { 
                Text(doc.name, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Color.Black)
                Text(if (!doc.isEnabled) "Apagado" else if (doc.daysRemaining <= 0) "Vencido" else "Vence en ${doc.daysRemaining} d", fontSize = 15.sp, color = doc.statusColor) 
            }
            LinearProgressIndicator(progress = { (doc.daysRemaining.toFloat() / 365f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = doc.statusColor, trackColor = doc.statusColor.copy(alpha = 0.1f))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("VENCIMIENTO", fontSize = 10.sp, fontWeight = FontWeight.Black, color = PrimarySlate, modifier = Modifier.clickable { showDatePicker = true })
                    Icon(
                        Icons.Default.CalendarMonth, 
                        null, 
                        tint = PrimarySlate, 
                        modifier = Modifier.size(16.dp).clickable { 
                            val intent = Intent(Intent.ACTION_INSERT)
                                .setData(CalendarContract.Events.CONTENT_URI)
                                .putExtra(CalendarContract.Events.TITLE, "Motoride: Vence ${doc.name}")
                                .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, doc.expiryDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
                                .putExtra(CalendarContract.Events.DESCRIPTION, "Renovación de ${doc.name} para la moto.")
                            context.startActivity(intent)
                        }
                    )
                }
                IconButton(onClick = { 
                    if (doc.pdfUri != null) {
                        onOpenPdf(doc.pdfUri)
                    } else {
                        pdfLauncher.launch(arrayOf("application/pdf"))
                    }
                }, modifier = Modifier.size(24.dp)) {
                    Icon(if (doc.pdfUri != null) Icons.Default.PictureAsPdf else Icons.Default.UploadFile, null, tint = PrimarySlate, modifier = Modifier.size(18.dp))
                }
            }
        } 
    } 
}
@Composable
fun InsuranceCard(name: String, phone: String, pdfUri: Uri?, themeColor: Color, onClick: () -> Unit) { val context = LocalContext.current; Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onClick() }.shadow(4.dp, RoundedCornerShape(24.dp)), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(themeColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) { Icon(Icons.Default.SupportAgent, null, tint = themeColor, modifier = Modifier.size(28.dp)) }; Spacer(modifier = Modifier.width(16.dp)); Column(modifier = Modifier.weight(1f)) { Text(if (name.isBlank()) "Sin configurar" else name, fontWeight = FontWeight.Bold, fontSize = 17.sp); Text(if (phone.isBlank()) "Presiona para añadir" else phone, color = Color.Gray, fontSize = 13.sp) }; if (phone.isNotBlank()) IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }) { Icon(Icons.Default.Phone, null, tint = StatusGreen) }; if (pdfUri != null) IconButton(onClick = { try { context.startActivity(Intent(Intent.ACTION_VIEW, pdfUri).apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }) } catch (e: Exception) { Toast.makeText(context, "No se pudo abrir el PDF", Toast.LENGTH_SHORT).show() } }) { Icon(Icons.Default.PictureAsPdf, null, tint = themeColor) } } } }
@Composable
fun InsuranceEditDialog(onDismiss: () -> Unit, currentName: String, currentPhone: String, currentPdf: Uri?, onConfirm: (String, String, Uri?) -> Unit) {
    var name by remember { mutableStateOf(currentName) }
    var phone by remember { mutableStateOf(currentPhone) }
    var pdfUri by remember { mutableStateOf(currentPdf) }
    val context = LocalContext.current
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                pdfUri = uri
            } catch (e: Exception) { pdfUri = uri }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar Seguro", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre Aseguradora") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Línea de Asistencia") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray, contentColor = Color.Black)) {
                    Icon(Icons.Default.UploadFile, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (pdfUri == null) "Subir Póliza PDF" else "Archivo Seleccionado")
                }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(name, phone, pdfUri) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
@Composable
fun ManualEditDialog(onDismiss: () -> Unit, currentUrl: String, currentPdf: Uri?, onImportUrl: (String) -> Unit, onConfirm: (String, Uri?) -> Unit) {
    var url by remember { mutableStateOf(currentUrl) }
    var pdfUri by remember { mutableStateOf(currentPdf) }
    val context = LocalContext.current
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                pdfUri = uri
            } catch (e: Exception) { pdfUri = uri }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual de la Moto", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pega un enlace a un PDF o sube uno local. La app lo guardará para verlo sin internet.", fontSize = 14.sp, color = Color.Gray)
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL del Manual (Directo a PDF)") }, modifier = Modifier.fillMaxWidth())
                
                Button(onClick = { onImportUrl(url) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.CloudDownload, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Importar desde Enlace")
                }

                HorizontalDivider()

                Button(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray, contentColor = Color.Black)) {
                    Icon(Icons.Default.UploadFile, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (pdfUri == null) "Subir PDF Local" else "Archivo Seleccionado")
                }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(url, pdfUri) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InternalPdfViewer(pdfPath: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val renderer = remember(pdfPath) {
        val file = File(pdfPath)
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        PdfRenderer(pfd)
    }
    val pageCount = renderer.pageCount

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Visor de Manual", color = Color.White) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimarySlate)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).background(Color.Gray),
            state = rememberLazyListState(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(8.dp)
        ) {
            items(pageCount) { index ->
                val bitmap = remember(index) {
                    val page = renderer.openPage(index)
                    val b = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    b
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(4.dp),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Página ${index + 1}",
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.FillWidth
                    )
                }
            }
        }
    }
    
    DisposableEffect(Unit) {
        onDispose { renderer.close() }
    }
}
@Composable
fun PlaceholderCard() { Box(modifier = Modifier.width(170.dp).height(140.dp).clip(RoundedCornerShape(24.dp)).background(Color.White).padding(16.dp)) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Box(modifier = Modifier.size(60.dp, 12.dp).background(Color.LightGray.copy(alpha = 0.3f))); Box(modifier = Modifier.size(100.dp, 8.dp).background(Color.LightGray.copy(alpha = 0.3f))) } } }
@Composable
fun MaintenanceCard(task: MaintenanceTask, onDone: (ServiceRecord) -> Boolean, onEdit: (MaintenanceTask) -> Unit, onDelete: () -> Unit) {
    var showDoneDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    
    val taskIcon = when {
        task.name.contains("Aceite", ignoreCase = true) -> Icons.Default.OilBarrel
        task.name.contains("Llanta", ignoreCase = true) || task.name.contains("Rueda", ignoreCase = true) -> Icons.Default.Adjust
        task.name.contains("Freno", ignoreCase = true) -> Icons.Default.DiscFull
        task.name.contains("Filtro", ignoreCase = true) -> Icons.Default.Air
        task.name.contains("Arrastre", ignoreCase = true) || task.name.contains("Cadena", ignoreCase = true) -> Icons.Default.Settings
        task.name.contains("Bujía", ignoreCase = true) -> Icons.Default.ElectricBolt
        task.name.contains("Batería", ignoreCase = true) -> Icons.Default.BatteryFull
        task.name.contains("Refrigerante", ignoreCase = true) || task.name.contains("Líquido", ignoreCase = true) -> Icons.Default.WaterDrop
        task.name.contains("Luce", ignoreCase = true) || task.name.contains("Eléctrico", ignoreCase = true) -> Icons.Default.Lightbulb
        else -> Icons.Default.Build
    }

    Card(
        modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(24.dp)).clickable { onEdit(task) }, 
        shape = RoundedCornerShape(24.dp), 
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) { 
        Column(modifier = Modifier.padding(16.dp)) { 
            Row(verticalAlignment = Alignment.CenterVertically) { 
                Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(task.statusColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) { 
                    Icon(taskIcon, null, tint = task.statusColor, modifier = Modifier.size(28.dp)) 
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) { 
                    Text(task.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    // Mostrar fecha si existe
                    if (task.nextCheckDate != null && task.intervalMonths > 0) { 
                        val days = ChronoUnit.DAYS.between(LocalDate.now(), task.nextCheckDate)
                        Text(if (days <= 0) "¡Vencido hace ${-days} d!" else "Vence en $days d", color = if (days <= 0) StatusRed else Color.Gray, fontSize = 16.sp, fontWeight = if (days <= 0) FontWeight.Bold else FontWeight.Normal) 
                    }
                    // Mostrar km si existe intervalo
                    if (task.intervalKm > 0) {
                        Text(if (task.remainingKm <= 0) "¡Vencido hace ${-task.remainingKm} km!" else "Faltan ${task.remainingKm} km", color = if (task.remainingKm <= 0) StatusRed else Color.Gray, fontSize = 16.sp, fontWeight = if (task.remainingKm <= 0) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                IconButton(onClick = { showHistoryDialog = true }) { Icon(Icons.Default.History, null, tint = Color.Gray) }
                if (task.nextCheckDate != null) {
                    val context = LocalContext.current
                    IconButton(onClick = { 
                        val intent = Intent(Intent.ACTION_INSERT)
                            .setData(CalendarContract.Events.CONTENT_URI)
                            .putExtra(CalendarContract.Events.TITLE, "Motoride: Revisión ${task.name}")
                            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, task.nextCheckDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
                        context.startActivity(intent)
                    }) { Icon(Icons.Default.CalendarMonth, null, tint = PrimarySlate) }
                }
                IconButton(onClick = { showDoneDialog = true }) { Icon(Icons.Default.CheckCircle, null, tint = PrimarySlate) }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null, tint = Color.LightGray) }
            }
        }
    }
    if (showDoneDialog) ServiceRecordDialog(onDismiss = { showDoneDialog = false }, onConfirm = { if (onDone(it)) showDoneDialog = false }, currentMileage = task.currentMileage, taskName = task.name)
    if (showHistoryDialog) HistoryDialog(onDismiss = { showHistoryDialog = false }, history = task.history, taskName = task.name)
}
@Composable
fun HistoryDialog(onDismiss: () -> Unit, history: List<ServiceRecord>, taskName: String) {
    val totalSpent = history.sumOf { (it.partCost.toDoubleOrNull() ?: 0.0) + (it.laborCost.toDoubleOrNull() ?: 0.0) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Historial: $taskName", fontWeight = FontWeight.Bold) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = PrimarySlate.copy(alpha = 0.1f))) {
                Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                    Text("RESUMEN TOTAL", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = PrimarySlate)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Inversión Total:", fontSize = 13.sp)
                        Text("$${String.format("%.2f", totalSpent)}", fontWeight = FontWeight.Bold, color = PrimarySlate)
                    }
                }
            }
            Box(modifier = Modifier.sizeIn(maxHeight = 350.dp)) {
                if (history.isEmpty()) Text("No hay registros.", color = Color.Gray, modifier = Modifier.padding(16.dp))
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(history.reversed()) { record ->
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F3F4))) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(record.date.toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("${record.mileage} km", color = PrimarySlate, fontWeight = FontWeight.Bold)
                                }
                                if (record.brand.isNotBlank()) Text("Marca: ${record.brand} ${record.model}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                val cost = (record.partCost.toDoubleOrNull() ?: 0.0) + (record.laborCost.toDoubleOrNull() ?: 0.0)
                                Text("Costo Servicio: $${String.format("%.2f", cost)}", fontSize = 12.sp, color = Color.DarkGray)
                                if (record.notes.isNotBlank()) Text(record.notes, fontSize = 12.sp, color = Color.Gray)
                                
                                if (record.photos.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("📸 Factura/Foto:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                    val bitmap = remember(record.photos.first()) {
                                        try {
                                            val bytes = android.util.Base64.decode(record.photos.first(), android.util.Base64.DEFAULT)
                                            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                        } catch (e: Exception) { null }
                                    }
                                    bitmap?.let {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }, confirmButton = { Button(onClick = onDismiss) { Text("Cerrar") } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceRecordDialog(onDismiss: () -> Unit, onConfirm: (ServiceRecord) -> Unit, currentMileage: Int, taskName: String) {
    var mileage by remember { mutableStateOf(currentMileage.toString()) }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var partCost by remember { mutableStateOf("") }
    var laborCost by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                
                // Redimensionar para evitar TransactionTooLarge y ahorrar espacio
                val ratio = originalBitmap.width.toFloat() / originalBitmap.height.toFloat()
                val targetWidth = 800
                val targetHeight = (targetWidth / ratio).toInt()
                val bitmap = android.graphics.Bitmap.createScaledBitmap(originalBitmap, targetWidth, targetHeight, true)
                
                val out = java.io.ByteArrayOutputStream()
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 50, out)
                photoBase64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.DEFAULT)
            } catch (e: Exception) { Toast.makeText(context, "Error al procesar foto", Toast.LENGTH_SHORT).show() }
        }
    }

    AlertDialog(onDismissRequest = onDismiss, title = { Text("Registrar $taskName", fontWeight = FontWeight.Black, fontSize = 20.sp) }, text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Cuéntanos los detalles del servicio:", fontSize = 14.sp, color = Color.Gray)
            OutlinedTextField(value = mileage, onValueChange = { if (it.all { c -> c.isDigit() }) mileage = it }, label = { Text("¿Qué kilometraje tiene la moto hoy?") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = brand, onValueChange = { brand = it.uppercase() }, label = { Text("Marca repuesto") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = model, onValueChange = { model = it.uppercase() }, label = { Text("Referencia") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = partCost, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) partCost = it }, label = { Text("Precio repuesto ($)") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                OutlinedTextField(value = laborCost, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) laborCost = it }, label = { Text("Mano de obra ($)") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
            }
            
            OutlinedTextField(value = notes, onValueChange = { notes = it.uppercase() }, label = { Text("Notas o comentarios adicionales") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            
            Button(
                onClick = { photoPicker.launch("image/*") },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (photoBase64 == null) Color.LightGray else StatusGreen, contentColor = if (photoBase64 == null) Color.Black else Color.White)
            ) {
                Icon(if (photoBase64 == null) Icons.Default.AddAPhoto else Icons.Default.Check, null)
                Spacer(modifier = Modifier.width(12.dp))
                Text(if (photoBase64 == null) "Adjuntar foto de la factura" else "¡Factura cargada!")
            }
        }
    }, confirmButton = {
        Button(onClick = {
            onConfirm(ServiceRecord(
                mileage = mileage.toIntOrNull() ?: currentMileage,
                brand = brand,
                model = model,
                partCost = partCost,
                laborCost = laborCost,
                notes = notes,
                photos = if (photoBase64 != null) listOf(photoBase64!!) else emptyList()
            ))
        }, shape = RoundedCornerShape(12.dp)) { Text("Guardar Registro", fontSize = 16.sp) }
    }, dismissButton = {
        TextButton(onClick = onDismiss) { Text("Cancelar") }
    })
}
@Composable
fun ImageAdjustDialog(uri: Uri, onDismiss: () -> Unit, onConfirm: (Float, Offset) -> Unit) { var scale by remember { mutableFloatStateOf(1f) }; var offset by remember { mutableStateOf(Offset.Zero) }; val state = rememberTransformableState { zoomChange, offsetChange, _ -> scale *= zoomChange; offset += offsetChange }; AlertDialog(onDismissRequest = onDismiss, title = { Text("Ajustar Imagen") }, text = { Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(modifier = Modifier.size(250.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black).transformable(state = state)) { AsyncImage(model = uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y)) } } }, confirmButton = { Button(onClick = { onConfirm(scale, offset) }) { Text("Guardar") } }) }
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit, 
    onConfirmKm: (String, Int, Int, Int) -> Unit, 
    onConfirmTime: (String, LocalDate, Int) -> Unit, 
    themeColor: Color,
    initialBikeMileage: String = "0"
) { 
    var expanded by remember { mutableStateOf(false) }
    val components = listOf(
        "Aceite de Motor", 
        "Llantas (Trasera)", 
        "Llantas (Delantera)", 
        "Kit de Arrastre", 
        "Pastillas de Freno", 
        "Líquido de Frenos",
        "Refrigerante",
        "Filtro de Aire", 
        "Filtro de Combustible",
        "Bujía",
        "Batería",
        "Luces / Eléctrico",
        "Otro (Personalizado)"
    ) 
    var name by remember { mutableStateOf(components[0]) }
    var isCustomName by remember { mutableStateOf(false) }
    var intervalKm by remember { mutableStateOf("5000") }
    var currentMileage by remember { mutableStateOf(initialBikeMileage) }
    var intervalMonths by remember { mutableStateOf("6") }
    var isTimeBased by remember { mutableStateOf(true) }
    var selectedDate by remember { mutableStateOf(LocalDate.now().plusMonths(6)) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val c = Calendar.getInstance()
        DatePickerDialog(
            LocalContext.current, 
            { _, y, m, d -> selectedDate = LocalDate.of(y, m + 1, d); showDatePicker = false }, 
            c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss, 
        title = { Text("Mantenimiento Progresivo", fontWeight = FontWeight.Black, fontSize = 22.sp) }, 
        text = { 
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) { 
                Text("Si el componente ya existe, se actualizará su meta sin perder el historial.", fontSize = 13.sp, color = themeColor, fontWeight = FontWeight.Bold)
                Text("¿Cómo quieres que te avisemos?", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                Row(verticalAlignment = Alignment.CenterVertically) { 
                    Text("Avisar por Fecha (Tiempo)", modifier = Modifier.weight(1f), fontSize = 16.sp)
                    Switch(checked = isTimeBased, onCheckedChange = { isTimeBased = it }) 
                }
                
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) { 
                    OutlinedTextField(
                        value = if (isCustomName) "Nombre Personalizado" else name, 
                        onValueChange = {}, 
                        readOnly = true, 
                        label = { Text("¿Qué parte vamos a cuidar?") }, 
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }, 
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { 
                        components.forEach { c -> 
                            DropdownMenuItem(
                                text = { Text(c, fontSize = 16.sp) }, 
                                onClick = { 
                                    if (c == "Otro (Personalizado)") { isCustomName = true; name = "" } 
                                    else { isCustomName = false; name = c }
                                    expanded = false 
                                }
                            ) 
                        } 
                    } 
                }
                
                if (isCustomName) OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Escribe el nombre aquí") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                
                HorizontalDivider()
                
                Text("Configuración de Alerta", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                
                if (isTimeBased) { 
                    Button(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { 
                        Text("Siguiente revisión: $selectedDate", fontSize = 16.sp)
                    } 
                    OutlinedTextField(value = intervalMonths, onValueChange = { if (it.all { c -> c.isDigit() }) intervalMonths = it }, label = { Text("¿Cada cuántos meses se repite?") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                } else { 
                    OutlinedTextField(value = intervalKm, onValueChange = { if (it.all { c -> c.isDigit() }) intervalKm = it }, label = { Text("Cada cuántos kilómetros (Intervalo)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    OutlinedTextField(value = currentMileage, onValueChange = { if (it.all { c -> c.isDigit() }) currentMileage = it }, label = { Text("¿A qué kilometraje se hizo por última vez?") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    OutlinedTextField(value = intervalMonths, onValueChange = { if (it.all { c -> c.isDigit() }) intervalMonths = it }, label = { Text("También avisar cada (Meses)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                } 
            } 
        }, 
        confirmButton = { 
            Button(onClick = { 
                val months = intervalMonths.toIntOrNull() ?: 6
                if (isTimeBased) onConfirmTime(name, selectedDate, months) 
                else onConfirmKm(name, intervalKm.toIntOrNull() ?: 5000, currentMileage.toIntOrNull() ?: 0, months) 
            }, shape = RoundedCornerShape(12.dp)) { Text("Crear Alerta", fontSize = 16.sp) } 
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    ) 
}
@Composable
fun SettingsDialog(onDismiss: () -> Unit, viewModel: MaintenanceViewModel) { 
    val colors = listOf(PrimarySlate, Color(0xFFD32F2F), Color(0xFF1B5E20), Color(0xFFE65100), Color(0xFF4A148C), Color(0xFF00796B), Color(0xFFC2185B), Color(0xFF1976D2))
    val context = LocalContext.current
    var showCustomColor by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss, 
        title = { Text("Ajustes Motoride", fontWeight = FontWeight.Bold) }, 
        text = { 
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { 
                Text("Color de Tema", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { 
                    items(colors) { c -> 
                        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(c).clickable { viewModel.appThemeColor = c; viewModel.savePrefs(context) }) 
                    } 
                    item {
                        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.LightGray).clickable { showCustomColor = true }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Palette, null, tint = Color.White)
                        }
                    }
                } 
                HorizontalDivider()
                Text("Copia de Seguridad (Google)", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Button(onClick = { viewModel.backupToCloud(context) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = PrimarySlate)) { 
                    if (viewModel.isSyncing) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp)) 
                    else { Icon(Icons.Default.CloudUpload, null); Spacer(modifier = Modifier.width(8.dp)); Text("Sincronizar ahora") } 
                }
                TextButton(onClick = { viewModel.restoreFromCloud(context) }, modifier = Modifier.fillMaxWidth()) { Text("Restaurar datos guardados") } 
            } 
        }, 
        confirmButton = { Button(onClick = onDismiss) { Text("Cerrar") } }
    )

    if (showCustomColor) {
        CustomColorDialog(
            onDismiss = { showCustomColor = false },
            onColorSelected = { color ->
                viewModel.appThemeColor = color
                viewModel.savePrefs(context)
                showCustomColor = false
            }
        )
    }
}

@Composable
fun CustomColorDialog(onDismiss: () -> Unit, onColorSelected: (Color) -> Unit) {
    var red by remember { mutableFloatStateOf(0f) }
    var green by remember { mutableFloatStateOf(0f) }
    var blue by remember { mutableFloatStateOf(0f) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Color Personalizado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(12.dp)).background(Color(red, green, blue)))
                Text("Rojo: ${(red * 255).toInt()}")
                Slider(value = red, onValueChange = { red = it })
                Text("Verde: ${(green * 255).toInt()}")
                Slider(value = green, onValueChange = { green = it })
                Text("Azul: ${(blue * 255).toInt()}")
                Slider(value = blue, onValueChange = { blue = it })
            }
        },
        confirmButton = { Button(onClick = { onColorSelected(Color(red, green, blue)) }) { Text("Seleccionar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Mantenimiento", "Ruta", "Finanzas", "Documentos")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guía de Motoride", fontWeight = FontWeight.Black, fontSize = 22.sp) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 450.dp)) {
                TabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent, contentColor = PrimarySlate) {
                    tabs.forEachIndexed { index, title ->
                        Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title, fontSize = 12.sp) })
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (selectedTab) {
                        0 -> {
                            HelpItem(Icons.Default.Add, "Crear Alertas", "Usa el botón (+) para programar revisiones por fecha o por kilometraje.")
                            HelpItem(Icons.Default.CheckCircle, "Registrar Servicio", "Toca el check (✅) al terminar un mantenimiento para proyectar la siguiente meta.")
                            HelpItem(Icons.Default.History, "Historial", "Consulta marcas y costos de servicios anteriores.")
                            HelpItem(Icons.Default.OilBarrel, "Lubricación", "Recuerda lubricar tu cadena cada 600 km para evitar desgaste prematuro.")
                        }
                        1 -> {
                            HelpItem(Icons.Default.PinDrop, "Parqueo", "Guarda la ubicación de tu moto al parquear y encuéntrala fácilmente después.")
                            HelpItem(Icons.Default.Explore, "Rutas", "Planifica tu destino y abre la navegación con un toque.")
                            HelpItem(Icons.Default.LocalGasStation, "Servicios", "Busca gasolineras, talleres, hoteles y restaurantes en tu ruta.")
                        }
                        2 -> {
                            HelpItem(Icons.Default.LocalGasStation, "Tanqueo", "Registra cada tanqueo para que la app calcule tu rendimiento real.")
                            HelpItem(Icons.Default.Speed, "Eficiencia", "Si el consumo sube repentinamente, revisa bujías y filtro de aire.")
                            HelpItem(Icons.Default.Payments, "Costo x KM", "Conoce exactamente cuánto te cuesta rodar cada kilómetro.")
                        }
                        3 -> {
                            HelpItem(Icons.Default.Shield, "Trámites", "Configura SOAT y Tecno. La app te avisará 3 días antes del vencimiento.")
                            HelpItem(Icons.Default.PictureAsPdf, "Póliza Digital", "Adjunta el PDF de tu seguro para mostrarlo ante cualquier autoridad.")
                            HelpItem(Icons.Default.CalendarMonth, "Calendario", "Sincroniza tus alertas con Google Calendar para mayor seguridad.")
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("¡Entendido!", fontSize = 16.sp) } }
    )
}

@Composable
fun ContextualHelpDialog(title: String, message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
        text = { Text(message, fontSize = 16.sp) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar", fontSize = 16.sp) } }
    )
}

@Composable
fun HelpIcon(title: String, message: String) {
    var showDialog by remember { mutableStateOf(false) }
    IconButton(onClick = { showDialog = true }, modifier = Modifier.size(24.dp)) {
        Icon(Icons.Default.Help, null, tint = PrimarySlate.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
    }
    if (showDialog) {
        ContextualHelpDialog(title = title, message = message, onDismiss = { showDialog = false })
    }
}
@Composable
fun HelpItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String) { Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Icon(icon, null, tint = PrimarySlate, modifier = Modifier.size(24.dp)); Column { Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp); Text(desc, fontSize = 13.sp, color = Color.DarkGray) } } }

@Composable
fun DataPrivacyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tratamiento de Datos", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "En Motoride, valoramos tu privacidad. Tus datos (mantenimientos, fotos y ubicación) se almacenan localmente en tu dispositivo y se sincronizan de forma segura con los servidores de Google Firebase bajo tu cuenta personal. No compartimos tu información con terceros con fines comerciales. Al usar la app, aceptas que procesemos estos datos para brindarte las funciones de bitácora y alertas descritas.",
                    fontSize = 14.sp,
                    textAlign = TextAlign.Justify
                )
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
fun InspectionChecklistDialog(onDismiss: () -> Unit) {
    val items = listOf("Presión de Llantas", "Nivel de Aceite", "Tensión de Cadena", "Estado de Frenos", "Luces y Direccionales")
    val checkedStates = remember { mutableStateListOf<Boolean>().apply { repeat(items.size) { add(false) } } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Checklist de Inspección Preventiva", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Realiza estas verificaciones rápidas debido a tu uso intensivo de este mes:", fontSize = 14.sp, color = Color.Gray)
                items.forEachIndexed { index, item ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { checkedStates[index] = !checkedStates[index] }) {
                        Checkbox(checked = checkedStates[index], onCheckedChange = { checkedStates[index] = it })
                        Text(item, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss, enabled = checkedStates.all { it }) { Text("Completar Inspección") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Más tarde") } }
    )
}

@Composable
fun HealthDetailsDialog(onDismiss: () -> Unit, viewModel: MaintenanceViewModel) {
    val criticalTasks = viewModel.tasks.filter { it.statusColor == StatusRed || it.statusColor == StatusOrange }
    val criticalDocs = viewModel.documents.filter { it.isEnabled && (it.statusColor == StatusRed || it.statusColor == StatusOrange) }
    
    // Predicción de uso intensivo
    val avgUsage = viewModel.getAverageKmPerMonth()
    val isHeavyUser = avgUsage > 1500 // Más de 1500 km al mes se considera uso intensivo
    var showChecklist by remember { mutableStateOf(false) }

    if (showChecklist) {
        InspectionChecklistDialog(onDismiss = { showChecklist = false })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detalles de Salud", fontWeight = FontWeight.Black, fontSize = 20.sp) },
        text = {
            Column(modifier = Modifier.heightIn(max = 450.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isHeavyUser) {
                    Card(colors = CardDefaults.cardColors(containerColor = PrimarySlate.copy(alpha = 0.1f))) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Speed, null, tint = PrimarySlate)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("NOTIFICACIÓN INTELIGENTE", fontWeight = FontWeight.Black, fontSize = 12.sp, color = PrimarySlate)
                            }
                            Text("Has recorrido un promedio de ${avgUsage.toInt()} km este mes. Sugerimos una inspección preventiva.", fontSize = 13.sp)
                            TextButton(onClick = { showChecklist = true }) { Text("Abrir Checklist de Inspección") }
                        }
                    }
                }
                
                if (criticalTasks.isEmpty() && criticalDocs.isEmpty()) {
                    Text("¡Tu moto está en excelente estado! No hay alertas pendientes.", fontSize = 16.sp)
                } else {
                    if (criticalTasks.isNotEmpty()) {
                        Text("MANTENIMIENTOS PENDIENTES:", fontWeight = FontWeight.Bold, color = StatusRed, fontSize = 14.sp)
                        criticalTasks.forEach { task ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(task.statusColor))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${task.name}: ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(if (task.nextCheckDate != null) "Vence pronto" else "Faltan ${task.remainingKm} km", fontSize = 15.sp)
                            }
                        }
                    }
                    if (criticalDocs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("TRÁMITES POR VENCER:", fontWeight = FontWeight.Bold, color = StatusRed, fontSize = 14.sp)
                        criticalDocs.forEach { doc ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(doc.statusColor))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${doc.name}: ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("Vence en ${doc.daysRemaining} días", fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTaskDialog(
    task: MaintenanceTask,
    onDismiss: () -> Unit,
    onConfirm: (MaintenanceTask) -> Unit
) {
    var name by remember { mutableStateOf(task.name) }
    var intervalKm by remember { mutableStateOf(task.intervalKm.toString()) }
    var intervalMonths by remember { mutableStateOf(task.intervalMonths.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustar Alerta: ${task.name}", fontWeight = FontWeight.Black, fontSize = 20.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Puedes cambiar la frecuencia de aviso:", fontSize = 14.sp, color = Color.Gray)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre de la alerta") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                
                OutlinedTextField(value = intervalKm, onValueChange = { if (it.all { c -> c.isDigit() }) intervalKm = it }, label = { Text("Avisar cada (Kilómetros) - 0 para desactivar") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                
                OutlinedTextField(value = intervalMonths, onValueChange = { if (it.all { c -> c.isDigit() }) intervalMonths = it }, label = { Text("Avisar cada (Meses) - 0 para desactivar") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(task.copy(
                    name = name,
                    intervalKm = intervalKm.toIntOrNull() ?: 0,
                    intervalMonths = intervalMonths.toIntOrNull() ?: 0
                ))
            }, shape = RoundedCornerShape(12.dp)) { Text("Guardar Cambios", fontSize = 16.sp) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Acerca de Motoride", fontWeight = FontWeight.Black) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Surface(modifier = Modifier.size(80.dp), shape = CircleShape, color = Color.White, shadowElevation = 4.dp) {
                    Image(painter = painterResource(id = R.drawable.logo), contentDescription = null, modifier = Modifier.padding(8.dp))
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("Versión 1.0.0", fontSize = 12.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(24.dp))
                Text("Desarrollado por:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Xiua Electronics S.A.S", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = PrimarySlate)
                Text("por Breismam Alfonso Rueda Diaz", fontSize = 14.sp)
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://docs.google.com/forms/d/e/1FAIpQLSeAEQSmRaPX1fOAnXRkN57e8w-83BWbNirmp1gwTKtTEUMWoA/viewform?usp=publish-editor"))
                            context.startActivity(intent)
                        } catch (e: Exception) {}
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimarySlate)
                ) {
                    Icon(Icons.Default.Feedback, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cuéntanos tu experiencia", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "www.xiuaelectronics.com",
                    color = Color.Blue,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.xiuaelectronics.com"))
                            context.startActivity(intent)
                        } catch (e: Exception) {}
                    }
                )
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Cerrar") } }
    )
}
