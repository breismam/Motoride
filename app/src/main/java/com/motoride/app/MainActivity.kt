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
import androidx.compose.material.icons.automirrored.filled.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.ui.window.DialogProperties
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
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.GZIPInputStream
import java.io.ByteArrayInputStream
import android.graphics.BitmapFactory
import android.util.Base64
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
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
        MaintenanceApp(
            onEditVehicle = {}, 
            showGarage = {}, 
            showHealthDetails = {}, 
            onEditTask = {}, 
            showAddWorkshop = {},
            onAddMaintenance = {}
        )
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
    val liters: Double = 0.0,
    val totalCost: Double = 0.0,
    val brand: String = "",
    val gasType: String = "CORRIENTE", // EXTRA o CORRIENTE
    val photoBase64: String? = null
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
    val pdfUri: String? = null,
    val history: List<ServiceRecord> = emptyList()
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

@Database(entities = [Vehicle::class, MaintenanceTask::class, LegalDocument::class, FuelLog::class, Trip::class, TrustedWorkshop::class], version = 14, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun maintenanceDao(): MaintenanceDao
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "motoride_db")
                    .fallbackToDestructiveMigration(false)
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
                    notificationHelper.showMaintenanceAlert(task.name, task.remainingKm, vehicle.id)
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
        val name = "Alertas de Mantenimiento"
        val descriptionText = "Notificaciones para revisiones de la moto"
        val importance = android.app.NotificationManager.IMPORTANCE_DEFAULT
        val channel = android.app.NotificationChannel(channelId, name, importance).apply {
            description = descriptionText
        }
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    fun showMaintenanceAlert(taskName: String, remainingKm: Int, vehicleId: String = "default") {
        val okIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = "ACTION_MARK_OK"
            putExtra("task_name", taskName)
            putExtra("vehicle_id", vehicleId)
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
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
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
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                notify(title.hashCode(), builder.build())
            }
        }
    }
}

class NotificationActionReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "ACTION_MARK_OK") {
            val taskName = intent.getStringExtra("task_name") ?: return
            val vehicleId = intent.getStringExtra("vehicle_id") ?: "default"
            
            val pendingResult = goAsync()
            val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)
            scope.launch {
                try {
                    val db = AppDatabase.getDatabase(context)
                    val dao = db.maintenanceDao()
                    val tasks = dao.getTasksForVehicle(vehicleId).first()
                    val task = tasks.find { it.name == taskName }
                    if (task != null) {
                        val vehicles = dao.getAllVehicles().first()
                        val vehicle = vehicles.find { it.id == vehicleId }
                        val currentOdo = vehicle?.odometer ?: task.currentMileage
                        
                        val record = ServiceRecord(
                            mileage = currentOdo,
                            notes = "Inspección rápida desde notificación",
                            date = LocalDate.now()
                        )
                        
                        val updatedTask = task.copy(
                            lastMileage = currentOdo,
                            currentMileage = currentOdo,
                            nextCheckDate = if (task.intervalMonths > 0) record.date.plusMonths(task.intervalMonths.toLong()) else null,
                            history = task.history + record
                        )
                        dao.insertTask(updatedTask)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    pendingResult.finish()
                }
            }

            androidx.core.app.NotificationManagerCompat.from(context).cancel(taskName.hashCode())
            Toast.makeText(context, "$taskName: Inspección registrada", Toast.LENGTH_SHORT).show()
        }
    }
}

sealed class Screen(val route: String, val icon: ImageVector, val label: String) {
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
    var appFontSizeScale by mutableFloatStateOf(1f)
    var appBikeOpacity by mutableFloatStateOf(0.5f)
    var streakDays by mutableIntStateOf(1) 
    var parkingLocation by mutableStateOf<LatLng?>(null)
    var homeAddress by mutableStateOf("")
    var workAddress by mutableStateOf("")
    var favAddress3 by mutableStateOf("")
    var favAddress4 by mutableStateOf("")
    var favName3 by mutableStateOf("")
    var favName4 by mutableStateOf("")
    var activePdfPath by mutableStateOf<String?>(null) 
    
    // Medical Info
    var bloodType by mutableStateOf("")
    var allergies by mutableStateOf("")
    var emergencyContactName by mutableStateOf("")
    var emergencyContactPhone by mutableStateOf("")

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
        appFontSizeScale = prefs.getFloat("app_font_scale", 1f)
        appBikeOpacity = prefs.getFloat("app_bike_opacity", 0.5f)
        streakDays = prefs.getInt("streak_days", 1)
        homeAddress = prefs.getString("home_addr", "") ?: ""
        workAddress = prefs.getString("work_addr", "") ?: ""
        favAddress3 = prefs.getString("fav_addr3", "") ?: ""
        favAddress4 = prefs.getString("fav_addr4", "") ?: ""
        favName3 = prefs.getString("fav_name3", "DESTINO 3") ?: "DESTINO 3"
        favName4 = prefs.getString("fav_name4", "DESTINO 4") ?: "DESTINO 4"
        bloodType = prefs.getString("blood_type", "") ?: ""
        allergies = prefs.getString("allergies", "") ?: ""
        emergencyContactName = prefs.getString("em_name", "") ?: ""
        emergencyContactPhone = prefs.getString("em_phone", "") ?: ""
        
        // Lógica de Racha Diaria
        val lastLogin = prefs.getString("last_login_date", "")
        val today = LocalDate.now().toString()
        if (lastLogin != today) {
            val lastDate = try { LocalDate.parse(lastLogin) } catch (e: Exception) { null }
            if (lastDate != null && lastDate == LocalDate.now().minusDays(1)) {
                streakDays++
            } else if (lastDate != null && lastDate.isBefore(LocalDate.now().minusDays(1))) {
                streakDays = 1
            }
            prefs.edit().putString("last_login_date", today).putInt("streak_days", streakDays).apply()
        }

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
            // Si hay una imagen pesada, la optimizamos antes de guardar
            val optimizedVehicle = if (vehicle.imageBase64 != null && !vehicle.imageBase64.startsWith("/") && vehicle.imageBase64.length > 200000) {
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
            // Pequeña espera para asegurar que la DB se actualizó antes de disparar el sync
            kotlinx.coroutines.delay(500)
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

    fun clearAllData(context: Context) {
        viewModelScope.launch {
            database?.clearAllTables()
            context.getSharedPreferences("motoride_prefs", Context.MODE_PRIVATE).edit().clear().apply()
            // Reiniciar estado local
            vehicles.clear()
            tasks.clear()
            documents.clear()
            fuelLogs.clear()
            trips.clear()
            trustedWorkshops.clear()
            selectedVehicleId = null
            profileImageUri = null
            Toast.makeText(context, "Datos locales eliminados", Toast.LENGTH_SHORT).show()
        }
    }

    fun autoSync(context: Context) { if (currentUser != null) backupToCloud(context, silent = true) }

    fun backupToCloud(context: Context, silent: Boolean = false) {
        val user = currentUser ?: return
        if (!silent) isSyncing = true
        
        viewModelScope.launch {
            try {
                // Usamos la lista de vehículos en memoria que ya está sincronizada con la UI
                val currentVehicles = vehicles.toList()
                val currentWorkshops = trustedWorkshops.toList()

                val profileBase64 = profileImageUri?.let { uri ->
                    try {
                        val inputStream = context.contentResolver.openInputStream(uri)
                        val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                        val out = java.io.ByteArrayOutputStream()
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, out)
                        android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.DEFAULT)
                    } catch (e: Exception) { null }
                }
                
                // Backup Global User Data (Versión ligera para carga rápida)
                val vehiclesLight = currentVehicles.map { it.copy(imageBase64 = null) }
                val userData = hashMapOf(
                    "streakDays" to streakDays,
                    "themeColor" to appThemeColor.value.toLong(),
                    "profileBase64" to profileBase64,
                    "profileScale" to profileScale,
                    "profileX" to profileOffset.x,
                    "profileY" to profileOffset.y,
                    "vehicles" to cloudGson.toJson(vehiclesLight),
                    "trustedWorkshops" to cloudGson.toJson(currentWorkshops)
                )
                
                kotlinx.coroutines.withTimeout(35000) {
                    db.collection("users").document(user.uid).set(userData).await()
                    
                    // Backup detallado de cada vehículo en subcolecciones
                    currentVehicles.forEach { vehicle ->
                        val vehicleTasks = dao?.getTasksForVehicle(vehicle.id)?.first() ?: emptyList()
                        val vehicleDocs = dao?.getDocumentsForVehicle(vehicle.id)?.first() ?: emptyList()
                        val vehicleLogs = dao?.getFuelLogsForVehicle(vehicle.id)?.first() ?: emptyList()
                        val vehicleTrips = dao?.getTripsForVehicle(vehicle.id)?.first() ?: emptyList()
                        
                        // Función auxiliar para convertir archivo a Base64 con COMPRESIÓN GZIP
                        fun fileToBase64(path: String?): String? {
                            if (path == null) return null
                            return try {
                                val file = File(path)
                                if (!file.exists() || !file.isFile) return if (path.length > 1000) path else null
                                
                                var bytes = file.readBytes()
                                
                                // Si es una imagen, hacemos una compresión extra de resolución
                                if (path.lowercase().endsWith(".jpg") || path.lowercase().endsWith(".jpeg")) {
                                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    val out = ByteArrayOutputStream()
                                    // 60% calidad y resolución optimizada para móvil
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, 60, out)
                                    bytes = out.toByteArray()
                                }

                                // COMPRESIÓN GZIP: Reduce archivos PDF y datos hasta un 40% adicional
                                val byteOut = ByteArrayOutputStream()
                                GZIPOutputStream(byteOut).use { it.write(bytes) }
                                Base64.encodeToString(byteOut.toByteArray(), Base64.DEFAULT)
                            } catch (e: Exception) { null }
                        }

                        // Subir archivos pesados en documentos separados para no exceder el limite de 1MB por doc
                        val bikeBase64 = fileToBase64(vehicle.imageBase64)
                        if (bikeBase64 != null) {
                            db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).collection("media").document("bike_image").set(mapOf("base64" to bikeBase64)).await()
                        }
                        
                        val manualBase64 = fileToBase64(vehicle.manualPdfUri)
                        if (manualBase64 != null) {
                            db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).collection("media").document("manual_pdf").set(mapOf("base64" to manualBase64)).await()
                        }

                        val insuranceBase64 = fileToBase64(vehicle.insurancePdfUri)
                        if (insuranceBase64 != null) {
                            db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).collection("media").document("insurance_pdf").set(mapOf("base64" to insuranceBase64)).await()
                        }

                        // El JSON principal del vehículo NO llevará los Base64 pesados
                        val vehicleData = hashMapOf(
                            "vehicleJson" to cloudGson.toJson(vehicle.copy(imageBase64 = null, manualPdfUri = null, insurancePdfUri = null)), 
                            "tasks" to cloudGson.toJson(vehicleTasks),
                            "documents" to cloudGson.toJson(vehicleDocs),
                            "fuelLogs" to cloudGson.toJson(vehicleLogs),
                            "trips" to cloudGson.toJson(vehicleTrips)
                        )
                        db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).set(vehicleData).await()
                        
                        // Backup de PDFs de trámites legales (SOAT/Tecno) en documentos individuales
                        vehicleDocs.forEach { doc ->
                            doc.pdfUri?.let { path ->
                                val docBase64 = fileToBase64(path)
                                if (docBase64 != null) {
                                    db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).collection("docs_pdf").document(doc.id).set(mapOf("base64" to docBase64)).await()
                                }
                            }
                        }
                    }
                    
                    isSyncing = false
                    if (!silent) Toast.makeText(context, "Sincronización completa ✅", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                isSyncing = false
                if (!silent) Toast.makeText(context, "Error al subir datos: ${e.message}", Toast.LENGTH_LONG).show()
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
                                    // NO insertar la versión light inmediatamente para evitar borrar la foto local
                                    
                                    // Restore specific vehicle data from subcollection
                                    val vDoc = db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).get().await()
                                    if (vDoc.exists()) {
                                        // Función para restaurar Base64 a archivo local con DESCOMPRESIÓN GZIP
                                        fun restoreFile(data: String?, fileName: String): String? {
                                            if (data.isNullOrEmpty()) return null
                                            if (data.length < 500 && data.contains("/")) return data // Es una ruta
                                            return try {
                                                val compressedBytes = Base64.decode(data, Base64.DEFAULT)
                                                val byteIn = ByteArrayInputStream(compressedBytes)
                                                val gzipIn = GZIPInputStream(byteIn)
                                                val out = ByteArrayOutputStream()
                                                val buffer = ByteArray(1024)
                                                var len: Int
                                                while (gzipIn.read(buffer).also { len = it } > 0) {
                                                    out.write(buffer, 0, len)
                                                }
                                                val decompressedBytes = out.toByteArray()
                                                
                                                val file = File(context.filesDir, fileName)
                                                FileOutputStream(file).use { it.write(decompressedBytes) }
                                                file.absolutePath
                                            } catch (e: Exception) { 
                                                // Si falla GZIP, intentar guardar como Base64 normal (compatibilidad)
                                                try {
                                                    val bytes = Base64.decode(data, Base64.DEFAULT)
                                                    val file = File(context.filesDir, fileName)
                                                    FileOutputStream(file).use { it.write(bytes) }
                                                    file.absolutePath
                                                } catch (e2: Exception) { null }
                                            }
                                        }

                                        // Restaurar el vehículo completo (incluyendo imagen en Base64)
                                        vDoc.getString("vehicleJson")?.let { vJson ->
                                            val fullVehicle: Vehicle = cloudGson.fromJson(vJson, Vehicle::class.java)
                                            
                                            // Intentar restaurar fotos y manuales desde subcolección media
                                            viewModelScope.launch {
                                                try {
                                                    val bikeDoc = db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).collection("media").document("bike_image").get().await()
                                                    val bikePath = restoreFile(bikeDoc.getString("base64"), "bike_${vehicle.id}.jpg")
                                                    
                                                    val manualDoc = db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).collection("media").document("manual_pdf").get().await()
                                                    val manualPath = restoreFile(manualDoc.getString("base64"), "manual_${vehicle.id}.pdf")
                                                    
                                                    val insuranceDoc = db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).collection("media").document("insurance_pdf").get().await()
                                                    val insurancePath = restoreFile(insuranceDoc.getString("base64"), "insurance_${vehicle.id}.pdf")

                                                    dao?.insertVehicle(fullVehicle.copy(
                                                        imageBase64 = bikePath ?: fullVehicle.imageBase64,
                                                        manualPdfUri = manualPath ?: fullVehicle.manualPdfUri,
                                                        insurancePdfUri = insurancePath ?: fullVehicle.insurancePdfUri
                                                    ))
                                                } catch (e: Exception) { dao?.insertVehicle(fullVehicle) }
                                            }
                                        }
                                        vDoc.getString("tasks")?.let { tJson -> val tasksList: List<MaintenanceTask> = cloudGson.fromJson(tJson, object : TypeToken<List<MaintenanceTask>>() {}.type); tasksList.forEach { dao?.insertTask(it) } }
                                        vDoc.getString("documents")?.let { dJson -> 
                                            val docsList: List<LegalDocument> = cloudGson.fromJson(dJson, object : TypeToken<List<LegalDocument>>() {}.type)
                                            docsList.forEach { doc -> 
                                                // Intentar restaurar PDF de trámite desde sub-subcolección
                                                viewModelScope.launch {
                                                    try {
                                                        val pdfDoc = db.collection("users").document(user.uid).collection("vehicle_data").document(vehicle.id).collection("docs_pdf").document(doc.id).get().await()
                                                        val pdfBase64 = pdfDoc.getString("base64")
                                                        val localPdf = if (pdfBase64 != null) {
                                                            restoreFile(pdfBase64, "doc_${doc.id}.pdf")
                                                        } else doc.pdfUri
                                                        dao?.insertDocument(doc.copy(pdfUri = localPdf))
                                                    } catch (e: Exception) { dao?.insertDocument(doc) }
                                                }
                                            } 
                                        }
                                        vDoc.getString("fuelLogs")?.let { fJson -> val logsList: List<FuelLog> = cloudGson.fromJson(fJson, object : TypeToken<List<FuelLog>>() {}.type); logsList.forEach { dao?.insertFuelLog(it) } }
                                        vDoc.getString("trips")?.let { trJson -> val tripsList: List<Trip> = cloudGson.fromJson(trJson, object : TypeToken<List<Trip>>() {}.type); tripsList.forEach { dao?.insertTrip(it) } }
                                    } else {
                                        // Si no hay datos específicos en subcolección, al menos insertamos la versión light
                                        // Pero preservamos la foto local si existe
                                        val existing = vehicles.find { it.id == vehicle.id }
                                        dao?.insertVehicle(vehicle.copy(imageBase64 = existing?.imageBase64))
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
        // Permitimos actualizar siempre, incluso si es menor (para correcciones manuales)
        updateVehicle(vehicle.copy(odometer = newKm), context)
        
        viewModelScope.launch {
            tasks.forEach { task ->
                val updatedTask = task.copy(currentMileage = newKm)
                dao?.insertTask(updatedTask)
                if (updatedTask.remainingKm in 1..100) { notificationHelper?.showMaintenanceAlert(updatedTask.name, updatedTask.remainingKm) }
            }
        }
    }

    fun updateFuelLogPhoto(log: FuelLog, photoBase64: String, context: Context) {
        viewModelScope.launch {
            dao?.insertFuelLog(log.copy(photoBase64 = photoBase64))
            autoSync(context)
        }
    }

    fun updateServiceRecordPhoto(task: MaintenanceTask, recordId: String, photoBase64: String, context: Context) {
        viewModelScope.launch {
            val updatedHistory = task.history.map { 
                if (it.id == recordId) it.copy(photos = listOf(photoBase64)) else it 
            }
            dao?.insertTask(task.copy(history = updatedHistory))
            autoSync(context)
        }
    }

    fun savePrefs(ctx: Context) {
        val prefs = ctx.getSharedPreferences("motoride_prefs", Context.MODE_PRIVATE).edit()
        prefs.putString("profile_uri", profileImageUri?.toString())
        prefs.putFloat("profile_scale", profileScale); prefs.putFloat("profile_ox", profileOffset.x); prefs.putFloat("profile_oy", profileOffset.y)
        prefs.putLong("theme_color", appThemeColor.value.toLong())
        prefs.putFloat("app_font_scale", appFontSizeScale)
        prefs.putFloat("app_bike_opacity", appBikeOpacity)
        prefs.putInt("streak_days", streakDays)
        prefs.putString("home_addr", homeAddress)
        prefs.putString("work_addr", workAddress)
        prefs.putString("fav_addr3", favAddress3)
        prefs.putString("fav_addr4", favAddress4)
        prefs.putString("fav_name3", favName3)
        prefs.putString("fav_name4", favName4)
        prefs.putString("blood_type", bloodType)
        prefs.putString("allergies", allergies)
        prefs.putString("em_name", emergencyContactName)
        prefs.putString("em_phone", emergencyContactPhone)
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

    fun addLegalRecord(doc: LegalDocument, record: ServiceRecord, context: Context) {
        viewModelScope.launch {
            val updatedDoc = doc.copy(
                issueDate = record.date,
                history = doc.history + record
            )
            dao?.insertDocument(updatedDoc)
            autoSync(context)
        }
    }

    fun updateLegalRecordPhoto(doc: LegalDocument, recordId: String, photoBase64: String, context: Context) {
        viewModelScope.launch {
            val updatedHistory = doc.history.map { 
                if (it.id == recordId) it.copy(photos = listOf(photoBase64)) else it 
            }
            dao?.insertDocument(doc.copy(history = updatedHistory))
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
        } catch (e: Exception) { 
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Error al copiar archivo: ${e.message}", Toast.LENGTH_SHORT).show()
            }
            null 
        }
    }

    fun downloadManual(vehicle: Vehicle, urlStr: String, context: Context, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (val localPath = withContext(Dispatchers.IO) {
                try {
                    val url = URL(urlStr)
                    val connection = url.openConnection() as HttpURLConnection
                    connection.requestMethod = "GET"
                    connection.setRequestProperty("User-Agent", "Mozilla/5.0")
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
            }) {
                "INVALID" -> Toast.makeText(context, "Enlace inválido: Solo se admiten archivos PDF", Toast.LENGTH_LONG).show()
                null -> Toast.makeText(context, "Error al descargar el manual. Verifica el enlace.", Toast.LENGTH_SHORT).show()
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
            val viewModel: MaintenanceViewModel = viewModel()
            val context = LocalContext.current
            viewModel.init(context)

            val currentDensity = LocalDensity.current
            val customDensity = Density(
                density = currentDensity.density,
                fontScale = currentDensity.fontScale * viewModel.appFontSizeScale
            )

            CompositionLocalProvider(LocalDensity provides customDensity) {
                MotorideTheme {
                    val permissionsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
                LaunchedEffect(Unit) { 
                    permissionsLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    
                    // Solicitar ignorar optimización de batería para notificaciones confiables
                    val intent = Intent()
                    val packageName = context.packageName
                    val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                    if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                        intent.action = android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                        intent.data = Uri.parse("package:$packageName")
                        context.startActivity(intent)
                    }
                }
                if (viewModel.currentUser == null) LoginScreen(onLoginSuccess = { viewModel.currentUser = it; viewModel.restoreFromCloud(context) })
                else MainScreen(viewModel)
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun MainScreen(viewModel: MaintenanceViewModel) {
    var showInsuranceEdit by remember { mutableStateOf(false) }
    var showManualEdit by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var adjustImageUri by remember { mutableStateOf<Uri?>(null) }
    var adjustingProfile by remember { mutableStateOf(false) }
    var adjustingBike by remember { mutableStateOf(false) }
    var showOdometerEdit by remember { mutableStateOf(false) }
    var showGarage by remember { mutableStateOf(false) }
    var showEditVehicle by remember { mutableStateOf(false) }
    var showDataPrivacy by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showAddWorkshop by remember { mutableStateOf(false) }
    var showHealthDetails by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<MaintenanceTask?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    val hasVehicles = viewModel.vehicles.isNotEmpty()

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

    // Force screen to MyBike if no vehicles
    LaunchedEffect(hasVehicles) {
        if (!hasVehicles) {
            viewModel.currentScreen = Screen.MyBike
        }
    }
    
    Scaffold(
        topBar = {
            if (hasVehicles && viewModel.activePdfPath == null) {
                Column {
                    CenterAlignedTopAppBar(
                        title = { 
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 8.dp)) {
                                Surface(
                                    modifier = Modifier.size(42.dp).shadow(4.dp, CircleShape),
                                    shape = CircleShape,
                                    color = Color.White
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo), 
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.clickable { showGarage = true }) { 
                                    Text(viewModel.selectedVehicle?.name?.uppercase() ?: "MOTORIDE", fontWeight = FontWeight.Black, letterSpacing = 0.5.sp, fontSize = 18.sp)
                                    Text("${viewModel.selectedVehicle?.odometer ?: 0} km", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.8f))
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.3f))) {
                                    if (viewModel.profileImageUri != null) AsyncImage(model = viewModel.profileImageUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = viewModel.profileScale, scaleY = viewModel.profileScale, translationX = viewModel.profileOffset.x, translationY = viewModel.profileOffset.y)) 
                                    else Icon(Icons.Default.Person, null, modifier = Modifier.align(Alignment.Center), tint = Color.White) 
                                } 
                                Spacer(modifier = Modifier.width(2.dp))
                            } 
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = viewModel.appThemeColor, 
                            titleContentColor = Color.White,
                            scrolledContainerColor = viewModel.appThemeColor,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        actions = { 
                            IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Default.MoreVert, null, tint = Color.White) }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) { 
                                DropdownMenuItem(text = { Text("Foto de Perfil") }, onClick = { menuExpanded = false; profilePicker.launch(arrayOf("image/*")) }, leadingIcon = { Icon(Icons.Default.AccountCircle, null) })
                                DropdownMenuItem(text = { Text("Foto de la Moto") }, onClick = { menuExpanded = false; bikePicker.launch(arrayOf("image/*")) }, leadingIcon = { Icon(Icons.Default.AddAPhoto, null) })
                                HorizontalDivider()
                                DropdownMenuItem(text = { Text("Actualizar Kilometraje") }, onClick = { menuExpanded = false; showOdometerEdit = true }, leadingIcon = { Icon(Icons.Default.Speed, null) })
                                DropdownMenuItem(text = { Text("Seguro / Asistencia") }, onClick = { menuExpanded = false; showInsuranceEdit = true }, leadingIcon = { Icon(Icons.Default.Shield, null) })
                                DropdownMenuItem(text = { Text("Manual de la Moto") }, onClick = { menuExpanded = false; showManualEdit = true }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null) })
                                DropdownMenuItem(text = { Text("Tratamiento de Datos") }, onClick = { menuExpanded = false; showDataPrivacy = true }, leadingIcon = { Icon(Icons.Default.Gavel, null) })
                                DropdownMenuItem(text = { Text("Ajustes") }, onClick = { menuExpanded = false; showSettings = true }, leadingIcon = { Icon(Icons.Default.Palette, null) })
                                DropdownMenuItem(text = { Text("Ayuda") }, onClick = { menuExpanded = false; showHelp = true }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.Help, null) })
                                DropdownMenuItem(text = { Text("Acerca de") }, onClick = { menuExpanded = false; showAbout = true }, leadingIcon = { Icon(Icons.Default.Info, null) })
                                DropdownMenuItem(text = { Text("Cerrar Sesión") }, onClick = { menuExpanded = false; viewModel.logout(context) }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, null) }) 
                            } 
                        },
                        windowInsets = WindowInsets.statusBars
                    )
                    if (viewModel.isSyncing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color.White, trackColor = viewModel.appThemeColor.copy(alpha = 0.5f))
                }
            }
        },
        bottomBar = {
            if (hasVehicles && viewModel.activePdfPath == null) {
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
        val paddingToUse = if (viewModel.activePdfPath != null) PaddingValues(0.dp) else innerPadding
        
        Box(modifier = Modifier.padding(paddingToUse)) {
            when (viewModel.currentScreen) { 
                Screen.MyBike -> MaintenanceApp(
                    viewModel = viewModel,
                    onEditVehicle = { showEditVehicle = true },
                    showGarage = { showGarage = true },
                    showHealthDetails = { showHealthDetails = true },
                    onEditTask = { editingTask = it },
                    showAddWorkshop = { showAddWorkshop = true },
                    onAddMaintenance = { showAddDialog = true }
                )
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
                        val localPath = if (pdf != null) {
                            if (pdf.toString().startsWith("content://")) {
                                viewModel.copyUriToInternal(pdf, context, "insurance_${vehicle.id}.pdf") ?: vehicle.insurancePdfUri
                            } else pdf.toString()
                        } else vehicle.insurancePdfUri
                        
                        viewModel.updateVehicle(vehicle.copy(insuranceName = n, insurancePhone = p, insurancePdfUri = localPath), context) 
                    }
                }
                showInsuranceEdit = false 
            }
        )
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
                viewModel.viewModelScope.launch(Dispatchers.IO) {
                    try {
                        val inputStream = context.contentResolver.openInputStream(adjustImageUri!!)
                        val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                        
                        // Redimensionar para optimizar espacio
                        val ratio = originalBitmap.width.toFloat() / originalBitmap.height.toFloat()
                        val targetWidth = 1000
                        val targetHeight = (targetWidth / ratio).toInt()
                        val bitmap = android.graphics.Bitmap.createScaledBitmap(originalBitmap, targetWidth, targetHeight, true)
                        
                        // GUARDAR EN ARCHIVO LOCAL (EVITA TransactionTooLargeException)
                        val file = File(context.filesDir, "bike_${v.id}.jpg")
                        FileOutputStream(file).use { out ->
                            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, out)
                        }
                        val localPath = file.absolutePath
                        
                        withContext(Dispatchers.Main) {
                            viewModel.updateVehicle(v.copy(imageBase64 = localPath, imageScale = s, imageOffsetX = o.x, imageOffsetY = o.y), context)
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Error al procesar foto", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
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
                    val localPath = if (pdf != null) {
                        if (pdf.toString().startsWith("content://")) {
                            viewModel.copyUriToInternal(pdf, context, "manual_${v.id}.pdf") ?: v.manualPdfUri
                        } else pdf.toString()
                    } else v.manualPdfUri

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
                                .setAutoSelectEnabled(false)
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
                Icon(Icons.AutoMirrored.Filled.Login, null, tint = PrimarySlate)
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
fun MaintenanceApp(
    viewModel: MaintenanceViewModel = viewModel(),
    onEditVehicle: () -> Unit,
    showGarage: () -> Unit,
    showHealthDetails: () -> Unit,
    onEditTask: (MaintenanceTask) -> Unit,
    showAddWorkshop: () -> Unit,
    onAddMaintenance: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        floatingActionButton = { 
            if (viewModel.vehicles.isNotEmpty()) {
                FloatingActionButton(onClick = { onAddMaintenance() }, containerColor = viewModel.appThemeColor, shape = CircleShape) { Icon(Icons.Default.Add, null, tint = Color.White) }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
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
                                if (v.imageBase64.startsWith("/")) {
                                    // Cargar desde archivo local
                                    android.graphics.BitmapFactory.decodeFile(v.imageBase64)
                                } else {
                                    // Cargar desde Base64 (compatibilidad con versiones anteriores)
                                    val bytes = android.util.Base64.decode(v.imageBase64, android.util.Base64.DEFAULT)
                                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                }
                            } catch (e: Exception) { null }
                        }
                        bitmap?.let { 
                            Image(
                                bitmap = it.asImageBitmap(), 
                                contentDescription = null, 
                                contentScale = ContentScale.Crop, 
                                modifier = Modifier.fillMaxSize().alpha(viewModel.appBikeOpacity).graphicsLayer(scaleX = v.imageScale, scaleY = v.imageScale, translationX = v.imageOffsetX, translationY = v.imageOffsetY)
                            ) 
                        }
                    }
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)))))
                    
                    // Contenedor para alinear chips y botones horizontalmente sin superposición
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Lado izquierdo: Chips y Salud
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clickable { showHealthDetails() }
                        ) {
                            val animatedProgress by animateFloatAsState(targetValue = viewModel.bikeHealthScore ?: 0f, animationSpec = tween(1500, easing = FastOutSlowInEasing), label = "")
                            val healthColor = when { viewModel.bikeHealthScore == null -> Color.White; viewModel.bikeHealthScore!! >= 0.9f -> StatusGreen; viewModel.bikeHealthScore!! >= 0.7f -> StatusOrange; else -> StatusRed }
                            
                            // Círculo ajustado para coincidir con el alto de botones y texto
                            Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxSize(), color = healthColor, trackColor = Color.Black.copy(alpha = 0.2f), strokeWidth = 6.dp)
                            }
                            
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                val healthLabel = viewModel.bikeHealthScore?.let { if (it >= 0.9f) "EXCELENTE" else if (it >= 0.7f) "BUENO" else if (it >= 0.5f) "REGULAR" else "CRÍTICO" } ?: "SIN DATOS"
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(healthLabel, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                                    HelpIcon("Salud de la Moto", "Este puntaje refleja el estado general basado en mantenimientos, documentos y consumo.")
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(color = Color.Black.copy(alpha = 0.3f), shape = RoundedCornerShape(16.dp), modifier = Modifier.height(30.dp)) { Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.LocalFireDepartment, null, tint = Color(0xFFFFA500), modifier = Modifier.size(16.dp)); Text(" ${viewModel.streakDays} d", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) } }
                                    Surface(color = Color.Black.copy(alpha = 0.3f), shape = RoundedCornerShape(16.dp), modifier = Modifier.height(30.dp)) { Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.EmojiEvents, null, tint = Color.Yellow, modifier = Modifier.size(16.dp)); Text(" ${viewModel.level}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) } }
                                    
                                    // Nuevo: Atajo dinámico de Checklist si es uso intensivo
                                    if (viewModel.getAverageKmPerMonth() > 1500) {
                                        Surface(
                                            color = StatusOrange.copy(alpha = 0.8f), 
                                            shape = RoundedCornerShape(16.dp), 
                                            modifier = Modifier.height(30.dp).clickable { showHealthDetails() }
                                        ) { 
                                            Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) { 
                                                Icon(Icons.AutoMirrored.Filled.FactCheck, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                Text(" Checklist", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black) 
                                            } 
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Botones de acción flotantes (Manual y Garaje) - Alineados a la derecha
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally, 
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Botón Manual
                            if (v?.manualUrl?.isNotBlank() == true || v?.manualPdfUri != null) {
                                FilledTonalButton(
                                    onClick = { 
                                        v.manualPdfUri?.let { viewModel.activePdfPath = it }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.Black.copy(alpha = 0.3f), contentColor = Color.White),
                                    modifier = Modifier.height(32.dp).width(90.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Manual", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Botón Garaje
                            FilledTonalButton(
                                onClick = { showGarage() },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.Black.copy(alpha = 0.3f), contentColor = Color.White),
                                modifier = Modifier.height(32.dp).width(90.dp)
                            ) {
                                Icon(Icons.Default.Garage, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Garaje", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                    IconButton(onClick = { onEditVehicle() }, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Edit, null, tint = PrimarySlate, modifier = Modifier.size(16.dp)) }
                }
                Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onEditVehicle() }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))) {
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
                            viewModel = viewModel,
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
                            onToggle = { viewModel.toggleDocument(doc, context) },
                            onAddRecord = { record -> viewModel.addLegalRecord(doc, record, context) }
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
                                viewModel = viewModel,
                                onDone = { record -> viewModel.markAsDone(task, record, context) }, 
                                onEdit = { onEditTask(it) },
                                onDelete = { viewModel.removeTask(task, context) }
                            ) 
                        } 
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("TALLERES DE CONFIANZA", fontWeight = FontWeight.ExtraBold, color = Color.DarkGray, fontSize = 15.sp, letterSpacing = 1.sp)
                    IconButton(onClick = { showAddWorkshop() }) { Icon(Icons.Default.Add, null, tint = viewModel.appThemeColor) }
                }
                
                if (viewModel.trustedWorkshops.isEmpty()) {
                    Text("No has guardado talleres aún.", modifier = Modifier.padding(horizontal = 20.dp), color = Color.Gray, fontSize = 12.sp)
                } else {
                    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        viewModel.trustedWorkshops.forEach { workshop ->
                            Card(
                                modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(24.dp)),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    // Fila 1: Información
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(viewModel.appThemeColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Handyman, null, tint = viewModel.appThemeColor, modifier = Modifier.size(24.dp))
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(workshop.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                            if (workshop.address.isNotBlank()) Text(workshop.address, fontSize = 13.sp, color = Color.Gray, maxLines = 1)
                                            if (workshop.phone.isNotBlank()) Text(workshop.phone, fontSize = 13.sp, color = PrimarySlate, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray.copy(alpha = 0.3f))

                                    // Fila 2: Acciones
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Botón Compartir
                                        IconButton(onClick = {
                                            val shareText = "Taller: ${workshop.name}\nDirección: ${workshop.address}\nTel: ${workshop.phone}\nEnviado desde Motoride"
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Compartir Taller"))
                                        }) {
                                            Icon(Icons.Default.Share, null, tint = Color.Gray, modifier = Modifier.size(20.dp))
                                        }

                                        // Botón Navegar (si hay dirección/coords)
                                        if (workshop.address.isNotBlank()) {
                                            IconButton(onClick = {
                                                val gmmIntentUri = Uri.parse("google.navigation:q=${Uri.encode(workshop.address)}")
                                                val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                                                context.startActivity(mapIntent)
                                            }) {
                                                Icon(Icons.Default.Directions, null, tint = PrimarySlate, modifier = Modifier.size(22.dp))
                                            }
                                        }

                                        // Botón Llamar
                                        if (workshop.phone.isNotBlank()) {
                                            IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${workshop.phone}"))) }) {
                                                Icon(Icons.Default.Phone, null, tint = StatusGreen, modifier = Modifier.size(22.dp))
                                            }
                                        }

                                        // Botón Eliminar
                                        IconButton(onClick = { viewModel.removeWorkshop(workshop, context) }) {
                                            Icon(Icons.Default.Delete, null, tint = Color.LightGray.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                                        }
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
}

@Composable
fun GarageDialog(onDismiss: () -> Unit, viewModel: MaintenanceViewModel) {
    var showAddVehicle by remember { mutableStateOf(false) }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Garaje", fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items = viewModel.vehicles, key = { it.id }) { vehicle ->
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



@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickDestButton(icon: ImageVector, label: String, address: String, modifier: Modifier, onLongClick: () -> Unit) {
    val context = LocalContext.current
    Card(
        modifier = modifier
            .height(65.dp)
            .combinedClickable(
                onClick = {
                    if (address.isNotBlank()) {
                        val gmmIntentUri = Uri.parse("google.navigation:q=${Uri.encode(address)}")
                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                        context.startActivity(mapIntent)
                    } else {
                        Toast.makeText(context, "Mantén presionado para configurar", Toast.LENGTH_SHORT).show()
                    }
                },
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(PrimarySlate.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = PrimarySlate, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray, maxLines = 1)
                Text(if (address.isBlank()) "Sin configurar" else "IR AHORA", fontSize = 13.sp, fontWeight = FontWeight.Black, color = if (address.isBlank()) Color.LightGray else PrimarySlate)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TouringScreen(viewModel: MaintenanceViewModel, onEditInsurance: () -> Unit) {
    val context = LocalContext.current
    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var showChecklist by remember { mutableStateOf(false) }
    var showSaveFavDialog by remember { mutableStateOf<String?>(null) } // "home" o "work"
    var showMedicalEdit by remember { mutableStateOf(false) }
    
    // Estados para dirección estructurada
    val addressTypes = listOf("Calle", "Carrera", "Avenida", "Transversal", "Diagonal")
    var selectedType by remember { mutableStateOf(addressTypes[0]) }
    var addrNum1 by remember { mutableStateOf("") }
    var addrNum2 by remember { mutableStateOf("") }
    var addrNum3 by remember { mutableStateOf("") }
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
        // --- FICHA MÉDICA S.O.S (Nuevo) ---
        if (!showHistory) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clickable { showMedicalEdit = true },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(2.dp, StatusRed.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(StatusRed), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Emergency, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FICHA MÉDICA S.O.S", fontSize = 11.sp, fontWeight = FontWeight.Black, color = StatusRed, letterSpacing = 1.sp)
                            Text("Información de Vida", fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                        Icon(Icons.Default.Edit, null, tint = Color.Gray, modifier = Modifier.size(20.dp))
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MedicalBadge("GS: ${viewModel.bloodType.ifBlank { "---" }}", StatusRed, Modifier.weight(1f))
                        MedicalBadge("ALERGIAS: ${viewModel.allergies.ifBlank { "NINGUNA" }}", Color.DarkGray, Modifier.weight(2f))
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Surface(color = Color(0xFFF8F9FA), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ContactPhone, null, tint = Color.Gray, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("CONTACTO DE EMERGENCIA:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                Text(viewModel.emergencyContactName.ifBlank { "No configurado" }, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                if (viewModel.emergencyContactPhone.isNotBlank()) {
                                    Text(viewModel.emergencyContactPhone, fontSize = 13.sp, color = PrimarySlate, fontWeight = FontWeight.Black, modifier = Modifier.clickable {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${viewModel.emergencyContactPhone}")))
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }

                SectionHeader("ASISTENCIA EN RUTA")
                InsuranceCard(
                    name = viewModel.selectedVehicle?.insuranceName ?: "",
                    phone = viewModel.selectedVehicle?.insurancePhone ?: "",
                    pdfUri = viewModel.selectedVehicle?.insurancePdfUri,
                    themeColor = viewModel.appThemeColor,
                    onOpenPdf = { viewModel.activePdfPath = it },
                    onClick = { onEditInsurance() } 
                )

                Row(modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("PLANEAR RECORRIDO", fontWeight = FontWeight.ExtraBold, color = Color.DarkGray, fontSize = 15.sp, letterSpacing = 1.sp)
                    HelpIcon("Rutas", "Guarda tu ubicación de parqueo y planifica rutas. La app te guiará de regreso a tu moto.")
                }
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (viewModel.parkingLocation == null) {
                        Button(
                            onClick = {
                                userLocation?.let { 
                                    viewModel.parkingLocation = it
                                    viewModel.savePrefs(context)
                                    Toast.makeText(context, "📍 Ubicación de la moto guardada", Toast.LENGTH_SHORT).show()
                                } ?: Toast.makeText(context, "Buscando GPS...", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = viewModel.appThemeColor),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PinDrop, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Parqueé Aquí", fontSize = 12.sp)
                        }
                    } else {
                        Button(
                            onClick = {
                                viewModel.parkingLocation?.let { loc ->
                                    val gmmIntentUri = Uri.parse("google.navigation:q=${loc.latitude},${loc.longitude}&mode=w")
                                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                                    context.startActivity(mapIntent)
                                }
                            },
                            modifier = Modifier.weight(1.5f),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.DirectionsWalk, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buscar mi Moto", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        IconButton(
                            onClick = { 
                                viewModel.parkingLocation = null
                                viewModel.savePrefs(context)
                                Toast.makeText(context, "Parqueo liberado", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.background(Color.LightGray.copy(alpha = 0.2f), CircleShape)
                        ) {
                            Icon(Icons.Default.NoMeetingRoom, null, tint = Color.Gray)
                        }
                    }
                }

                Row(modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("DESTINOS RÁPIDOS", fontWeight = FontWeight.ExtraBold, color = Color.DarkGray, fontSize = 15.sp, letterSpacing = 1.sp)
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickDestButton(
                            icon = Icons.Default.Home,
                            label = "CASA",
                            address = viewModel.homeAddress,
                            modifier = Modifier.weight(1f),
                            onLongClick = { showSaveFavDialog = "home" }
                        )
                        QuickDestButton(
                            icon = Icons.Default.Work,
                            label = "TRABAJO",
                            address = viewModel.workAddress,
                            modifier = Modifier.weight(1f),
                            onLongClick = { showSaveFavDialog = "work" }
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickDestButton(
                            icon = Icons.Default.Stars,
                            label = viewModel.favName3,
                            address = viewModel.favAddress3,
                            modifier = Modifier.weight(1f),
                            onLongClick = { showSaveFavDialog = "fav3" }
                        )
                        QuickDestButton(
                            icon = Icons.Default.Favorite,
                            label = viewModel.favName4,
                            address = viewModel.favAddress4,
                            modifier = Modifier.weight(1f),
                            onLongClick = { showSaveFavDialog = "fav4" }
                        )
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
                        label = { Text("#") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = addrNum3,
                        onValueChange = { addrNum3 = it },
                        label = { Text("-") },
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
                            if (addrNum1.isNotBlank() && addrNum2.isNotBlank() && addrCity.isNotBlank()) {
                                val fullDestination = "${selectedType.uppercase()} $addrNum1 # $addrNum2 - $addrNum3, ${addrCity.uppercase()}"
                                viewModel.addTrip(Trip(origin = "Ubicación Actual", destination = fullDestination), context)
                                
                                // Codificar la dirección para que sea un URI válido y Google Maps la entienda bien
                                val encodedDest = Uri.encode(fullDestination)
                                val gmmIntentUri = Uri.parse("google.navigation:q=$encodedDest")
                                val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { 
                                    setPackage("com.google.android.apps.maps") 
                                }
                                try {
                                    context.startActivity(mapIntent)
                                } catch (e: Exception) {
                                    // Fallback usando el esquema de URL universal de Google Maps
                                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$encodedDest"))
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
        if (showSaveFavDialog != null) {
            var newAddr by remember { mutableStateOf("") }
            var newName by remember { mutableStateOf("") }
            
            // Inicializar valores según el destino seleccionado
            LaunchedEffect(showSaveFavDialog) {
                when(showSaveFavDialog) {
                    "home" -> { newAddr = viewModel.homeAddress; newName = "CASA" }
                    "work" -> { newAddr = viewModel.workAddress; newName = "TRABAJO" }
                    "fav3" -> { newAddr = viewModel.favAddress3; newName = viewModel.favName3 }
                    "fav4" -> { newAddr = viewModel.favAddress4; newName = viewModel.favName4 }
                }
            }

            AlertDialog(
                onDismissRequest = { showSaveFavDialog = null },
                title = { Text("Configurar Destino", fontWeight = FontWeight.Black) },
                text = { 
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (showSaveFavDialog == "fav3" || showSaveFavDialog == "fav4") {
                            OutlinedTextField(
                                value = newName, 
                                onValueChange = { newName = it.uppercase() }, 
                                label = { Text("Nombre del Destino") }, 
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        
                        OutlinedTextField(
                            value = newAddr, 
                            onValueChange = { newAddr = it }, 
                            label = { Text("Dirección o Coordenadas") }, 
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            placeholder = { Text("Ej: Calle 10 # 5-20 o 4.60,-74.08") }
                        )

                        Button(
                            onClick = {
                                userLocation?.let { 
                                    newAddr = "${it.latitude},${it.longitude}"
                                    Toast.makeText(context, "📍 Ubicación GPS capturada", Toast.LENGTH_SHORT).show()
                                } ?: Toast.makeText(context, "Buscando GPS...", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimarySlate.copy(alpha = 0.1f), contentColor = PrimarySlate)
                        ) {
                            Icon(Icons.Default.MyLocation, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Usar mi ubicación actual")
                        }
                        Text("La ubicación GPS guardará las coordenadas exactas de donde estás ahora.", fontSize = 11.sp, color = Color.Gray)
                    }
                },
                confirmButton = { 
                    Button(onClick = { 
                        when(showSaveFavDialog) {
                            "home" -> viewModel.homeAddress = newAddr
                            "work" -> viewModel.workAddress = newAddr
                            "fav3" -> { viewModel.favAddress3 = newAddr; viewModel.favName3 = newName }
                            "fav4" -> { viewModel.favAddress4 = newAddr; viewModel.favName4 = newName }
                        }
                        viewModel.savePrefs(context)
                        showSaveFavDialog = null 
                    }) { Text("Guardar") } 
                },
                dismissButton = { TextButton(onClick = { showSaveFavDialog = null }) { Text("Cancelar") } }
            )
        }

        if (showChecklist) {
            InspectionChecklistDialog(onDismiss = { showChecklist = false })
        }
        
        if (showMedicalEdit) {
            MedicalInfoDialog(
                onDismiss = { showMedicalEdit = false },
                viewModel = viewModel
            )
        }
    }
}

@Composable
fun MedicalBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(8.dp), modifier = modifier) {
        Text(text, modifier = Modifier.padding(8.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicalInfoDialog(onDismiss: () -> Unit, viewModel: MaintenanceViewModel) {
    var blood by remember { mutableStateOf(viewModel.bloodType) }
    var allergies by remember { mutableStateOf(viewModel.allergies) }
    var contactName by remember { mutableStateOf(viewModel.emergencyContactName) }
    var contactPhone by remember { mutableStateOf(viewModel.emergencyContactPhone) }
    val context = LocalContext.current
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Información Médica S.O.S", fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Esta información es vital en caso de emergencia durante tus rutas.", fontSize = 13.sp, color = Color.Gray)
                OutlinedTextField(value = blood, onValueChange = { blood = it.uppercase() }, label = { Text("Tipo de Sangre (RH)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = allergies, onValueChange = { allergies = it.uppercase() }, label = { Text("Alergias") }, modifier = Modifier.fillMaxWidth())
                HorizontalDivider()
                Text("Contacto de Emergencia", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = contactName, onValueChange = { contactName = it.uppercase() }, label = { Text("Nombre del Contacto") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contactPhone, onValueChange = { if (it.all { c -> c.isDigit() }) contactPhone = it }, label = { Text("Teléfono de Emergencia") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone))
            }
        },
        confirmButton = {
            Button(onClick = {
                viewModel.bloodType = blood
                viewModel.allergies = allergies
                viewModel.emergencyContactName = contactName
                viewModel.emergencyContactPhone = contactPhone
                viewModel.savePrefs(context)
                onDismiss()
            }) { Text("Guardar Ficha") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}


@Composable
fun AddWorkshopDialog(onDismiss: () -> Unit, onConfirm: (String, String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo Taller de Confianza", fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.uppercase() }, label = { Text("Nombre del Taller") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = phone, onValueChange = { if (it.all { c -> c.isDigit() }) phone = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone), shape = RoundedCornerShape(12.dp))
                
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = address, 
                        onValueChange = { address = it.uppercase() }, 
                        label = { Text("Dirección o Coordenadas") }, 
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("Ej: Calle 10 # 5-20") }
                    )
                    
                    Button(
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                                    if (loc != null) {
                                        address = "${loc.latitude},${loc.longitude}"
                                        Toast.makeText(context, "📍 Ubicación capturada", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "No se pudo obtener ubicación. Activa el GPS.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                Toast.makeText(context, "Permiso de ubicación denegado", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimarySlate.copy(alpha = 0.1f), contentColor = PrimarySlate)
                    ) {
                        Icon(Icons.Default.MyLocation, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Usar mi ubicación actual")
                    }
                }

                OutlinedTextField(value = notes, onValueChange = { notes = it.uppercase() }, label = { Text("Notas (Ej: Especialista en frenos)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
        },
        confirmButton = { Button(onClick = { onConfirm(name, phone, address, notes) }, shape = RoundedCornerShape(12.dp)) { Text("Guardar Taller") } },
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
    var updatingLog by remember { mutableStateOf<FuelLog?>(null) }
    val context = LocalContext.current

    val fuelPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && updatingLog != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val originalBitmap = BitmapFactory.decodeStream(inputStream)
                val out = ByteArrayOutputStream()
                originalBitmap.compress(Bitmap.CompressFormat.JPEG, 50, out)
                val jpegBytes = out.toByteArray()
                out.reset()
                val gzipOut = GZIPOutputStream(out)
                gzipOut.write(jpegBytes)
                gzipOut.close()
                val photoBase64 = Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)
                viewModel.updateFuelLogPhoto(updatingLog!!, photoBase64, context)
                updatingLog = null
            } catch (e: Exception) { Toast.makeText(context, "Error al procesar foto", Toast.LENGTH_SHORT).show() }
        }
    }
    val totalMaintenance = viewModel.tasks.sumOf { task -> task.history.sumOf { record -> (record.partCost.toDoubleOrNull() ?: 0.0) + (record.laborCost.toDoubleOrNull() ?: 0.0) } }
    val totalFuel = viewModel.fuelLogs.sumOf { it.totalCost }
    val monthlyData = viewModel.getMonthlyExpenses()
    
    val efficiencyRanking = viewModel.getGasEfficiencyRanking()
    val fuelAnomaly = viewModel.getFuelAnomaly()

    // Calcular rendimiento promedio y costo por KM
    val avgEfficiency = if (viewModel.fuelLogs.size >= 2) {
        val totalKm = viewModel.fuelLogs.first().mileage - viewModel.fuelLogs.last().mileage
        val totalLiters = viewModel.fuelLogs.drop(1).sumOf { it.liters }
        if (totalLiters > 0) String.format(java.util.Locale.US, "%.1f km/L", totalKm / totalLiters) else "---"
    } else "Faltan datos"

    val costPerKm = if (viewModel.fuelLogs.size >= 2) {
        val totalKm = viewModel.fuelLogs.first().mileage - viewModel.fuelLogs.last().mileage
        val totalCost = viewModel.fuelLogs.drop(1).sumOf { it.totalCost }
        if (totalKm > 0) "$${String.format(java.util.Locale.US, "%.0f", totalCost / totalKm)} / km" else "---"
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
                    Text("Con ${top.first} tu moto rinde ${String.format(java.util.Locale.US, "%.1f", top.second)} km/L", fontSize = 14.sp)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) { FinanceStatCard("Mantenimiento", "$${String.format(java.util.Locale.US, "%.0f", totalMaintenance)}", Icons.Default.Build, viewModel.appThemeColor, Modifier.weight(1f)); FinanceStatCard("Combustible", "$${String.format(java.util.Locale.US, "%.0f", totalFuel)}", Icons.Default.LocalGasStation, StatusGreen, Modifier.weight(1f)) }
        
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
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(24.dp)) { 
            Column(modifier = Modifier.padding(16.dp)) { 
                if (viewModel.fuelLogs.isEmpty()) {
                    Text("No hay registros de combustible.", color = Color.Gray, modifier = Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center) 
                } else {
                    viewModel.fuelLogs.forEach { log -> 
                        var showReceipt by remember { mutableStateOf(false) }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { 
                            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(StatusGreen.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) { 
                                Icon(Icons.Default.LocalGasStation, null, tint = StatusGreen, modifier = Modifier.size(20.dp)) 
                            } 
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) { 
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(log.brand.ifBlank { "Gasolinera" }, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(color = if (log.gasType == "EXTRA") Color.Red.copy(alpha = 0.1f) else Color.Blue.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                                        Text(log.gasType, fontSize = 9.sp, fontWeight = FontWeight.Black, color = if (log.gasType == "EXTRA") Color.Red else Color.Blue, modifier = Modifier.padding(horizontal = 4.dp))
                                    }
                                }
                                Text("${log.date} • ${log.mileage} km", fontSize = 12.sp, color = Color.Gray) 
                                if (log.liters > 0) Text("${log.liters} Gal/L", fontSize = 11.sp, color = Color.DarkGray)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("$${String.format(java.util.Locale.US, "%.0f", log.totalCost)}", fontWeight = FontWeight.Black)
                                if (log.photoBase64 != null) {
                                    IconButton(onClick = { showReceipt = true }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, null, tint = PrimarySlate, modifier = Modifier.size(18.dp))
                                    }
                                } else {
                                    IconButton(onClick = { updatingLog = log; fuelPhotoPicker.launch("image/*") }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Default.AddAPhoto, null, tint = Color.LightGray, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            IconButton(onClick = { viewModel.removeFuelLog(log, context) }) { Icon(Icons.Default.Delete, null, tint = Color.LightGray, modifier = Modifier.size(18.dp)) } 
                        }
                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))

                        if (showReceipt && log.photoBase64 != null) {
                            AlertDialog(
                                onDismissRequest = { showReceipt = false },
                                title = { Text("Recibo de Tanqueo") },
                                text = {
                                    val bitmap = remember(log.photoBase64) {
                                        try {
                                            val bytes = Base64.decode(log.photoBase64, Base64.DEFAULT)
                                            val bis = ByteArrayInputStream(bytes)
                                            val gis = GZIPInputStream(bis)
                                            val bos = ByteArrayOutputStream()
                                            val buffer = ByteArray(1024)
                                            var len: Int
                                            while (gis.read(buffer).also { len = it } > 0) { bos.write(buffer, 0, len) }
                                            val decompressed = bos.toByteArray()
                                            BitmapFactory.decodeByteArray(decompressed, 0, decompressed.size)
                                        } catch (e: Exception) { 
                                            val bytes = Base64.decode(log.photoBase64, Base64.DEFAULT)
                                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                        }
                                    }
                                    bitmap?.let {
                                        Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp), contentScale = ContentScale.Fit)
                                    }
                                },
                                confirmButton = { TextButton(onClick = { showReceipt = false }) { Text("Cerrar") } }
                            )
                        }
                    } 
                } 
            } 
        }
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
    var mileage by remember { mutableStateOf("") }
    var liters by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var gasType by remember { mutableStateOf("CORRIENTE") }
    var inputMode by remember { mutableIntStateOf(0) } // 0: Cantidad, 1: Costo
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    
    val context = LocalContext.current

    if (showDatePicker) {
        DatePickerDialog(
            context,
            { _, y, m, d -> date = LocalDate.of(y, m + 1, d); showDatePicker = false },
            date.year, date.monthValue - 1, date.dayOfMonth
        ).show()
    }

    val gasBrands = listOf("Terpel", "Primax", "Texaco", "Mobil", "Chevron", "Shell", "Gulf", "Petromil", "Biomax")
    var expanded by remember { mutableStateOf(false) }
    val filteredBrands = gasBrands.filter { it.contains(brand, ignoreCase = true) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val originalBitmap = BitmapFactory.decodeStream(inputStream)
                val out = ByteArrayOutputStream()
                originalBitmap.compress(Bitmap.CompressFormat.JPEG, 50, out)
                val jpegBytes = out.toByteArray()
                out.reset()
                val gzipOut = GZIPOutputStream(out)
                gzipOut.write(jpegBytes)
                gzipOut.close()
                photoBase64 = Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)
            } catch (e: Exception) { Toast.makeText(context, "Error al procesar foto", Toast.LENGTH_SHORT).show() }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss, 
        title = { Text("Registrar Tanqueo", fontWeight = FontWeight.Black) }, 
        text = { 
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) { 
                Button(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray.copy(alpha = 0.5f), contentColor = Color.Black)
                ) {
                    Icon(Icons.Default.CalendarMonth, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fecha: $date")
                }

                OutlinedTextField(value = mileage, onValueChange = { if (it.all { c -> c.isDigit() }) mileage = it }, label = { Text("Kilometraje Actual") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number), shape = RoundedCornerShape(12.dp))
                
                Text("¿Qué dato tienes?", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                TabRow(selectedTabIndex = inputMode, containerColor = Color.Transparent, divider = {}) {
                    Tab(selected = inputMode == 0, onClick = { inputMode = 0; cost = "" }, text = { Text("Cantidad (L/Gal)") })
                    Tab(selected = inputMode == 1, onClick = { inputMode = 1; liters = "" }, text = { Text("Costo ($)") })
                }

                if (inputMode == 0) {
                    OutlinedTextField(value = liters, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) liters = it }, label = { Text("Litros o Galones") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number), shape = RoundedCornerShape(12.dp))
                } else {
                    OutlinedTextField(value = cost, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) cost = it }, label = { Text("Costo Total") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number), shape = RoundedCornerShape(12.dp))
                }

                Text("Tipo de Gasolina", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { gasType = "CORRIENTE" }) {
                        RadioButton(selected = gasType == "CORRIENTE", onClick = { gasType = "CORRIENTE" })
                        Text("Corriente")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { gasType = "EXTRA" }) {
                        RadioButton(selected = gasType == "EXTRA", onClick = { gasType = "EXTRA" })
                        Text("Extra")
                    }
                }
                
                ExposedDropdownMenuBox(
                    expanded = expanded && brand.isNotEmpty() && filteredBrands.isNotEmpty(),
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it.uppercase(); expanded = true },
                        label = { Text("Marca/Estación") },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && brand.isNotEmpty()) },
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (brand.isNotEmpty() && filteredBrands.isNotEmpty()) {
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            filteredBrands.forEach { suggestion ->
                                DropdownMenuItem(text = { Text(suggestion) }, onClick = { brand = suggestion.uppercase(); expanded = false })
                            }
                        }
                    }
                }

                Button(
                    onClick = { photoPicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (photoBase64 == null) Color.LightGray else StatusGreen, contentColor = if (photoBase64 == null) Color.Black else Color.White)
                ) {
                    Icon(if (photoBase64 == null) Icons.AutoMirrored.Filled.ReceiptLong else Icons.Default.Check, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (photoBase64 == null) "Adjuntar Recibo" else "¡Recibo Cargado!")
                }
            } 
        }, 
        confirmButton = { 
            Button(onClick = { 
                onConfirm(FuelLog(
                    date = date,
                    mileage = mileage.toIntOrNull() ?: 0, 
                    liters = liters.toDoubleOrNull() ?: 0.0, 
                    totalCost = cost.toDoubleOrNull() ?: 0.0, 
                    brand = brand,
                    gasType = gasType,
                    photoBase64 = photoBase64
                )) 
            }, shape = RoundedCornerShape(12.dp)) { Text("Guardar Tanqueo") } 
        }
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
fun LegalDocumentCard(
    doc: LegalDocument, 
    viewModel: MaintenanceViewModel,
    onUpdateDate: (LocalDate) -> Unit, 
    onUpdatePdf: (Uri) -> Unit, 
    onOpenPdf: (String) -> Unit, 
    onToggle: () -> Unit,
    onAddRecord: (ServiceRecord) -> Unit
) { 
    var showDatePicker by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showAddRecordDialog by remember { mutableStateOf(false) }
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
        DatePickerDialog(context, { _, y, m, d -> onUpdateDate(LocalDate.of(y, m + 1, d)); showDatePicker = false }, doc.issueDate.year, doc.issueDate.monthValue - 1, doc.issueDate.dayOfMonth).show() 
    }

    Card(modifier = Modifier.width(170.dp).height(155.dp).clickable { onToggle() }.shadow(8.dp, RoundedCornerShape(24.dp)), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { 
        Column(modifier = Modifier.fillMaxSize().padding(12.dp).alpha(if (doc.isEnabled) 1f else 0.4f), verticalArrangement = Arrangement.SpaceBetween) { 
            Column { 
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Text(doc.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.Black, modifier = Modifier.weight(1f))
                    if (doc.name == "Todo Riesgo" || doc.name == "Técnico-Mecánica" || doc.name == "SOAT") {
                        IconButton(onClick = { showHistoryDialog = true }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Default.History, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Text(if (!doc.isEnabled) "Apagado" else if (doc.daysRemaining <= 0) "Vencido" else "Vence en ${doc.daysRemaining} d", fontSize = 13.sp, color = doc.statusColor) 
            }
            LinearProgressIndicator(progress = { (doc.daysRemaining.toFloat() / (doc.validityYears * 365f)).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = doc.statusColor, trackColor = doc.statusColor.copy(alpha = 0.1f))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showDatePicker = true }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.CalendarMonth, null, tint = PrimarySlate, modifier = Modifier.size(18.dp))
                    }
                    if (doc.name == "Todo Riesgo" || doc.name == "Técnico-Mecánica" || doc.name == "SOAT") {
                        IconButton(onClick = { showAddRecordDialog = true }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.AddCircle, null, tint = StatusGreen, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                IconButton(onClick = { 
                    if (doc.pdfUri != null) {
                        // Diálogo para elegir entre ver o cambiar
                        val options = arrayOf("Ver PDF", "Cambiar PDF")
                        android.app.AlertDialog.Builder(context)
                            .setTitle(doc.name)
                            .setItems(options) { _, which ->
                                if (which == 0) onOpenPdf(doc.pdfUri)
                                else pdfLauncher.launch(arrayOf("application/pdf"))
                            }.show()
                    } else {
                        pdfLauncher.launch(arrayOf("application/pdf"))
                    }
                }, modifier = Modifier.size(24.dp)) {
                    Icon(if (doc.pdfUri != null) Icons.Default.PictureAsPdf else Icons.Default.UploadFile, null, tint = PrimarySlate, modifier = Modifier.size(18.dp))
                }
            }
        } 
    } 

    if (showHistoryDialog) {
        LegalHistoryDialog(onDismiss = { showHistoryDialog = false }, doc = doc, viewModel = viewModel)
    }
    if (showAddRecordDialog) {
        ServiceRecordDialog(
            onDismiss = { showAddRecordDialog = false },
            onConfirm = { record ->
                onAddRecord(record)
                showAddRecordDialog = false
            },
            currentMileage = viewModel.selectedVehicle?.odometer ?: 0,
            taskName = "Renovación ${doc.name}"
        )
    }
}

@Composable
fun LegalHistoryDialog(onDismiss: () -> Unit, doc: LegalDocument, viewModel: MaintenanceViewModel) {
    val history = doc.history
    val context = LocalContext.current
    var updatingRecordId by remember { mutableStateOf<String?>(null) }
    
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && updatingRecordId != null) {
            viewModel.viewModelScope.launch {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val originalBitmap = BitmapFactory.decodeStream(inputStream)
                    val out = ByteArrayOutputStream()
                    originalBitmap.compress(Bitmap.CompressFormat.JPEG, 50, out)
                    val gzipOut = GZIPOutputStream(out)
                    gzipOut.write(out.toByteArray())
                    gzipOut.close()
                    val photoBase64 = Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)
                    
                    viewModel.updateLegalRecordPhoto(doc, updatingRecordId!!, photoBase64, context)
                    updatingRecordId = null
                } catch (e: Exception) { Toast.makeText(context, "Error al procesar foto", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    val totalSpent = history.sumOf { it.partCost.toDoubleOrNull() ?: 0.0 }
    AlertDialog(
        onDismissRequest = onDismiss, 
        title = { Text("Historial: ${doc.name}", fontWeight = FontWeight.Bold) }, 
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = PrimarySlate.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                        Text("INVERSIÓN TOTAL ACUMULADA", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = PrimarySlate)
                        Text("$${String.format(java.util.Locale.US, "%.2f", totalSpent)}", fontWeight = FontWeight.Bold, color = PrimarySlate, fontSize = 18.sp)
                    }
                }
                Box(modifier = Modifier.sizeIn(maxHeight = 350.dp)) {
                    if (history.isEmpty()) Text("No hay registros de renovación anteriores.", color = Color.Gray, modifier = Modifier.padding(16.dp))
                    else LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(items = history.asReversed()) { record ->
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F3F4))) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(record.date.toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("$${record.partCost}", color = PrimarySlate, fontWeight = FontWeight.Bold)
                                    }
                                    if (record.notes.isNotBlank()) Text(record.notes, fontSize = 12.sp, color = Color.Gray)
                                    
                                    if (record.photos.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        val bitmap = remember(record.photos.first()) {
                                            try {
                                                val data = record.photos.first()
                                                val bytes = Base64.decode(data, Base64.DEFAULT)
                                                val bis = ByteArrayInputStream(bytes)
                                                val gis = GZIPInputStream(bis)
                                                val bos = ByteArrayOutputStream()
                                                val buffer = ByteArray(1024)
                                                var len: Int
                                                while (gis.read(buffer).also { len = it } > 0) { bos.write(buffer, 0, len) }
                                                val decompressed = bos.toByteArray()
                                                BitmapFactory.decodeByteArray(decompressed, 0, decompressed.size)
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
                                    } else {
                                        TextButton(onClick = { updatingRecordId = record.id; photoPicker.launch("image/*") }) {
                                            Icon(Icons.Default.AddAPhoto, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Adjuntar Soporte/Recibo", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }, 
        confirmButton = { Button(onClick = onDismiss) { Text("Cerrar") } }
    )
}
@Composable
fun InsuranceCard(name: String, phone: String, pdfUri: String?, themeColor: Color, onOpenPdf: (String) -> Unit, onClick: () -> Unit) { 
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onClick() }.shadow(4.dp, RoundedCornerShape(24.dp)), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { 
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { 
            Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(themeColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) { 
                Icon(Icons.Default.SupportAgent, null, tint = themeColor, modifier = Modifier.size(28.dp)) 
            }; 
            Spacer(modifier = Modifier.width(16.dp)); 
            Column(modifier = Modifier.weight(1f)) { 
                Text(name.ifBlank { "Sin configurar" }, fontWeight = FontWeight.Bold, fontSize = 17.sp) 
                Text(phone.ifBlank { "Presiona para añadir" }, color = Color.Gray, fontSize = 13.sp) 
            }
            if (phone.isNotBlank()) IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }) { 
                Icon(Icons.Default.Phone, null, tint = StatusGreen) 
            }; 
            if (pdfUri != null) IconButton(onClick = { onOpenPdf(pdfUri) }) { 
                Icon(Icons.Default.PictureAsPdf, null, tint = themeColor) 
            } 
        } 
    } 
}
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
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var zoomLevel by remember { mutableFloatStateOf(1f) }
    var isFullscreen by remember { mutableStateOf(false) }

    LaunchedEffect(pdfPath) {
        withContext(Dispatchers.IO) {
            try {
                val file = File(pdfPath)
                if (!file.exists()) {
                    error = "El archivo no existe localmente."
                    return@withContext
                }
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val r = PdfRenderer(pfd)
                withContext(Dispatchers.Main) {
                    renderer = r
                    pageCount = r.pageCount
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    error = "No se pudo abrir el PDF: ${e.message}"
                }
            }
        }
    }

    Scaffold(
        topBar = {
            if (!isFullscreen) {
                TopAppBar(
                    title = { Text(if (error != null) "Error" else "Visor de Manual", color = Color.White) },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) } },
                    actions = {
                        IconButton(onClick = { zoomLevel = (zoomLevel + 0.2f).coerceAtMost(3f) }) { Icon(Icons.Default.ZoomIn, null, tint = Color.White) }
                        IconButton(onClick = { zoomLevel = (zoomLevel - 0.2f).coerceAtLeast(0.5f) }) { Icon(Icons.Default.ZoomOut, null, tint = Color.White) }
                        IconButton(onClick = { isFullscreen = true }) { Icon(Icons.Default.Fullscreen, null, tint = Color.White) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimarySlate),
                    windowInsets = WindowInsets.statusBars
                )
            }
        },
        floatingActionButton = {
            if (isFullscreen) {
                FloatingActionButton(
                    onClick = { isFullscreen = false },
                    containerColor = PrimarySlate.copy(alpha = 0.7f),
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.FullscreenExit, null)
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        val screenWidth = LocalConfiguration.current.screenWidthDp.dp
        
        if (error != null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(error!!, textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp))
            }
        } else if (renderer == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimarySlate)
            }
        } else {
            val hScrollState = rememberScrollState()
            val scope = rememberCoroutineScope()
            Box(modifier = Modifier
                .fillMaxSize()
                .background(Color.DarkGray)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        zoomLevel = (zoomLevel * zoom).coerceIn(1f, 3f)
                        if (zoomLevel > 1f) {
                            scope.launch {
                                hScrollState.scrollBy(-pan.x)
                            }
                        }
                    }
                }
                .horizontalScroll(hScrollState)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxHeight().width(screenWidth * zoomLevel),
                    state = rememberLazyListState(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = if (isFullscreen) PaddingValues(0.dp) else padding
                ) {
                    items(pageCount) { index ->
                        val bitmap = remember(index, renderer) {
                            val page = renderer!!.openPage(index)
                            val b = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            val canvas = android.graphics.Canvas(b)
                            canvas.drawColor(android.graphics.Color.WHITE)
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
        }
    }
    
    DisposableEffect(Unit) {
        onDispose { renderer?.close() }
    }
}

@Composable
fun PlaceholderCard() { Box(modifier = Modifier.width(170.dp).height(140.dp).clip(RoundedCornerShape(24.dp)).background(Color.White).padding(16.dp)) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Box(modifier = Modifier.size(60.dp, 12.dp).background(Color.LightGray.copy(alpha = 0.3f))); Box(modifier = Modifier.size(100.dp, 8.dp).background(Color.LightGray.copy(alpha = 0.3f))) } } }
@Composable
fun MaintenanceCard(task: MaintenanceTask, viewModel: MaintenanceViewModel, onDone: (ServiceRecord) -> Boolean, onEdit: (MaintenanceTask) -> Unit, onDelete: () -> Unit) {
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
        modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(24.dp)), 
        shape = RoundedCornerShape(24.dp), 
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) { 
        Column(modifier = Modifier.padding(16.dp)) { 
            // Fila 1: Información principal e Icono
            Row(verticalAlignment = Alignment.CenterVertically) { 
                Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(task.statusColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) { 
                    Icon(taskIcon, null, tint = task.statusColor, modifier = Modifier.size(24.dp)) 
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) { 
                    Text(task.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    
                    val infoLines = mutableListOf<String>()
                    if (task.nextCheckDate != null && task.intervalMonths > 0) { 
                        val days = ChronoUnit.DAYS.between(LocalDate.now(), task.nextCheckDate)
                        infoLines.add(if (days <= 0) "¡Vencido hace ${-days} d!" else "Vence en $days d") 
                    }
                    if (task.intervalKm > 0) {
                        infoLines.add(if (task.remainingKm <= 0) "¡Vencido hace ${-task.remainingKm} km!" else "Faltan ${task.remainingKm} km")
                    }
                    
                    if (infoLines.isNotEmpty()) {
                        Text(
                            text = infoLines.joinToString(" • "),
                            color = if (task.statusColor == StatusRed) StatusRed else Color.Gray,
                            fontSize = 14.sp,
                            fontWeight = if (task.statusColor == StatusRed) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray.copy(alpha = 0.3f))
            
            // Fila 2: Acciones
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Botón Editar
                TextButton(
                    onClick = { onEdit(task) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp), tint = PrimarySlate)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar", fontSize = 12.sp, color = PrimarySlate)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showHistoryDialog = true }) { Icon(Icons.Default.History, null, tint = Color.Gray, modifier = Modifier.size(20.dp)) }
                    
                    if (task.nextCheckDate != null) {
                        val context = LocalContext.current
                        IconButton(onClick = { 
                            val intent = Intent(Intent.ACTION_INSERT)
                                .setData(CalendarContract.Events.CONTENT_URI)
                                .putExtra(CalendarContract.Events.TITLE, "Motoride: Revisión ${task.name}")
                                .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, task.nextCheckDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
                            context.startActivity(intent)
                        }) { Icon(Icons.Default.CalendarMonth, null, tint = PrimarySlate, modifier = Modifier.size(20.dp)) }
                    }
                    
                    IconButton(onClick = { showDoneDialog = true }) { Icon(Icons.Default.CheckCircle, null, tint = StatusGreen, modifier = Modifier.size(26.dp)) }
                    
                    IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null, tint = Color.LightGray.copy(alpha = 0.8f), modifier = Modifier.size(20.dp)) }
                }
            }
        }
    }
    if (showDoneDialog) ServiceRecordDialog(onDismiss = { showDoneDialog = false }, onConfirm = { if (onDone(it)) showDoneDialog = false }, currentMileage = task.currentMileage, taskName = task.name)
    if (showHistoryDialog) HistoryDialog(onDismiss = { showHistoryDialog = false }, task = task, viewModel = viewModel)
}
@Composable
fun HistoryDialog(onDismiss: () -> Unit, task: MaintenanceTask, viewModel: MaintenanceViewModel) {
    val history = task.history
    val context = LocalContext.current
    var updatingRecordId by remember { mutableStateOf<String?>(null) }
    
    val servicePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && updatingRecordId != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val originalBitmap = BitmapFactory.decodeStream(inputStream)
                val out = ByteArrayOutputStream()
                originalBitmap.compress(Bitmap.CompressFormat.JPEG, 50, out)
                val jpegBytes = out.toByteArray()
                out.reset()
                val gzipOut = GZIPOutputStream(out)
                gzipOut.write(jpegBytes)
                gzipOut.close()
                val photoBase64 = Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)
                viewModel.updateServiceRecordPhoto(task, updatingRecordId!!, photoBase64, context)
                updatingRecordId = null
            } catch (e: Exception) { Toast.makeText(context, "Error al procesar foto", Toast.LENGTH_SHORT).show() }
        }
    }

    val totalSpent = history.sumOf { (it.partCost.toDoubleOrNull() ?: 0.0) + (it.laborCost.toDoubleOrNull() ?: 0.0) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Historial: ${task.name}", fontWeight = FontWeight.Bold) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = PrimarySlate.copy(alpha = 0.1f))) {
                Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                    Text("RESUMEN TOTAL", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = PrimarySlate)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Inversión Total:", fontSize = 13.sp)
                        Text("$${String.format(java.util.Locale.US, "%.2f", totalSpent)}", fontWeight = FontWeight.Bold, color = PrimarySlate)
                    }
                }
            }
            Box(modifier = Modifier.sizeIn(maxHeight = 350.dp)) {
                if (history.isEmpty()) Text("No hay registros.", color = Color.Gray, modifier = Modifier.padding(16.dp))
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(items = history.asReversed()) { record ->
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F3F4))) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(record.date.toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("${record.mileage} km", color = PrimarySlate, fontWeight = FontWeight.Bold)
                                }
                                if (record.brand.isNotBlank()) Text("Marca: ${record.brand} ${record.model}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                val cost = (record.partCost.toDoubleOrNull() ?: 0.0) + (record.laborCost.toDoubleOrNull() ?: 0.0)
                                Text("Costo Servicio: $${String.format(java.util.Locale.US, "%.2f", cost)}", fontSize = 12.sp, color = Color.DarkGray)
                                if (record.notes.isNotBlank()) Text(record.notes, fontSize = 12.sp, color = Color.Gray)
                                
                                if (record.photos.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("📸 Factura/Foto:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                    val bitmap = remember(record.photos.first()) {
                                        try {
                                            val data = record.photos.first()
                                            val bytes = if (data.length > 100) {
                                                val decoded = Base64.decode(data, Base64.DEFAULT)
                                                try {
                                                    // Intentar descompresión GZIP
                                                    val bis = ByteArrayInputStream(decoded)
                                                    val gis = GZIPInputStream(bis)
                                                    val bos = ByteArrayOutputStream()
                                                    val buffer = ByteArray(1024)
                                                    var len: Int
                                                    while (gis.read(buffer).also { len = it } > 0) { bos.write(buffer, 0, len) }
                                                    bos.toByteArray()
                                                } catch (e: Exception) { decoded } // Si no es GZIP, usar bytes normales
                                            } else null

                                            bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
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
                                } else {
                                    TextButton(onClick = { updatingRecordId = record.id; servicePhotoPicker.launch("image/*") }) {
                                        Icon(Icons.Default.AddAPhoto, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Adjuntar Factura", fontSize = 12.sp)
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
                val jpegBytes = out.toByteArray()
                
                // COMPRESIÓN GZIP adicional para la factura
                val gzipOut = ByteArrayOutputStream()
                GZIPOutputStream(gzipOut).use { it.write(jpegBytes) }
                photoBase64 = Base64.encodeToString(gzipOut.toByteArray(), Base64.DEFAULT)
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
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsDialog(onDismiss: () -> Unit, viewModel: MaintenanceViewModel) { 
    val colors = listOf(PrimarySlate, Color(0xFFD32F2F), Color(0xFF1B5E20), Color(0xFFE65100), Color(0xFF4A148C), Color(0xFF00796B), Color(0xFFC2185B), Color(0xFF1976D2))
    val context = LocalContext.current
    var showCustomColor by remember { mutableStateOf(false) }
    
    // Estados locales para evitar el "parpadeo" global al mover los sliders
    var localFontSizeScale by remember { mutableFloatStateOf(viewModel.appFontSizeScale) }
    var localBikeOpacity by remember { mutableFloatStateOf(viewModel.appBikeOpacity) }

    AlertDialog(
        onDismissRequest = onDismiss, 
        title = { Text("Ajustes Motoride", fontWeight = FontWeight.Bold) }, 
        text = { 
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { 
                // --- SECCIÓN DE PREVISUALIZACIÓN ---
                Card(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = viewModel.appThemeColor),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Imagen de la moto de fondo (si existe)
                        val v = viewModel.selectedVehicle
                        if (v?.imageBase64 != null) {
                            val bitmap = remember(v.imageBase64) {
                                try {
                                    if (v.imageBase64.startsWith("/")) {
                                        android.graphics.BitmapFactory.decodeFile(v.imageBase64)
                                    } else {
                                        val bytes = android.util.Base64.decode(v.imageBase64, android.util.Base64.DEFAULT)
                                        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    }
                                } catch (e: Exception) { null }
                            }
                            bitmap?.let { 
                                Image(
                                    bitmap = it.asImageBitmap(), 
                                    contentDescription = null, 
                                    contentScale = ContentScale.Crop, 
                                    modifier = Modifier.fillMaxSize().alpha(localBikeOpacity)
                                ) 
                            }
                        }
                        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)))))
                        
                        // Elementos de Salud en Miniatura
                        Row(
                            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val healthColor = when { viewModel.bikeHealthScore == null -> Color.White; viewModel.bikeHealthScore!! >= 0.9f -> StatusGreen; viewModel.bikeHealthScore!! >= 0.7f -> StatusOrange; else -> StatusRed }
                            Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(progress = { viewModel.bikeHealthScore ?: 0f }, modifier = Modifier.fillMaxSize(), color = healthColor, trackColor = Color.Black.copy(alpha = 0.2f), strokeWidth = 3.dp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                val healthLabel = viewModel.bikeHealthScore?.let { if (it >= 0.9f) "EXCELENTE" else if (it >= 0.7f) "BUENO" else if (it >= 0.5f) "REGULAR" else "CRÍTICO" } ?: "SIN DATOS"
                                // Aquí aplicamos la densidad personalizada SOLO al texto de preview para verlo en vivo
                                val currentDensity = LocalDensity.current
                                val customDensity = Density(density = currentDensity.density, fontScale = currentDensity.fontScale * localFontSizeScale)
                                CompositionLocalProvider(LocalDensity provides customDensity) {
                                    Text(healthLabel, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                }
                                Text("Nivel: ${viewModel.level}", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Text("Color de Tema", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { 
                    items(items = colors) { c ->
                        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(c).clickable { viewModel.appThemeColor = c; viewModel.savePrefs(context) }) 
                    } 
                    item {
                        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.LightGray).clickable { showCustomColor = true }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Palette, null, tint = Color.White)
                        }
                    }
                } 
                HorizontalDivider()
                Text("Tamaño de Letra", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Slider(
                    value = localFontSizeScale,
                    onValueChange = { localFontSizeScale = it },
                    onValueChangeFinished = { 
                        viewModel.appFontSizeScale = localFontSizeScale
                        viewModel.savePrefs(context) 
                    },
                    valueRange = 0.8f..1.4f,
                    steps = 5
                )
                Text("Opacidad Portada", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Slider(
                    value = localBikeOpacity,
                    onValueChange = { localBikeOpacity = it },
                    onValueChangeFinished = { 
                        viewModel.appBikeOpacity = localBikeOpacity
                        viewModel.savePrefs(context) 
                    },
                    valueRange = 0.1f..1f,
                    steps = 9
                )
                Text("Copia de Seguridad (Google)", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Button(onClick = { viewModel.backupToCloud(context) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = PrimarySlate)) { 
                    if (viewModel.isSyncing) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp)) 
                    else { Icon(Icons.Default.CloudUpload, null); Spacer(modifier = Modifier.width(8.dp)); Text("Sincronizar ahora") } 
                }
                TextButton(onClick = { viewModel.restoreFromCloud(context) }, modifier = Modifier.fillMaxWidth()) { Text("Restaurar datos guardados") } 
                HorizontalDivider()
                TextButton(onClick = { viewModel.clearAllData(context) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.textButtonColors(contentColor = StatusRed)) { 
                    Icon(Icons.Default.DeleteForever, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Borrar todos los datos locales") 
                }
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
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.92f),
        title = { Text("Guía de Motoride", fontWeight = FontWeight.Black, fontSize = 22.sp) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp)) {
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
                            HelpItem(Icons.Default.History, "Historial", "Consulta marcas y costos de servicios anteriores. Ahora puedes adjuntar facturas después.")
                            HelpItem(Icons.Default.NotificationsActive, "Alertas Inteligentes", "Recibe notificaciones 3 días antes de un vencimiento y marca 'Todo Bien' desde la notificación.")
                        }
                        1 -> {
                            HelpItem(Icons.Default.Emergency, "Ficha S.O.S", "Configura tu grupo sanguíneo y contacto de emergencia para rutas seguras.")
                            HelpItem(Icons.Default.PinDrop, "Parqueo Inteligente", "Guarda tu ubicación al parquear. La app te guiará de regreso a tu moto y te permitirá liberar el espacio.")
                            HelpItem(Icons.Default.Explore, "4 Destinos Rápidos", "Configura hasta 4 lugares frecuentes. Usa el GPS para guardar ubicaciones exactas con un toque.")
                            HelpItem(Icons.Default.Share, "Compartir Talleres", "Guarda tus mecánicos de confianza y comparte su ubicación y contacto rápidamente.")
                        }
                        2 -> {
                            HelpItem(Icons.Default.LocalGasStation, "Tanqueo y Facturas", "Registra cada tanqueo. Si olvidas la foto, puedes adjuntarla luego desde el historial.")
                            HelpItem(Icons.Default.Stars, "Gasolina que Rinde", "La app analiza qué marca de gasolina le da mejor autonomía a tu moto.")
                            HelpItem(Icons.Default.Speed, "Eficiencia", "Si el consumo sube repentinamente, revisa bujías y filtro de aire.")
                        }
                        3 -> {
                            HelpItem(Icons.Default.Shield, "Trámites Digitales", "Gestiona SOAT y Tecno. La app te avisará con tiempo para evitar multas.")
                            HelpItem(Icons.Default.PictureAsPdf, "Visor Pro", "Visualiza manuales y seguros con zoom de pellizco, movimientos laterales y pantalla completa.")
                            HelpItem(Icons.Default.CloudDone, "Nube Comprimida", "Tus fotos y PDFs se sincronizan en Google Cloud ocupando el mínimo espacio posible.")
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
        Icon(Icons.AutoMirrored.Filled.Help, null, tint = PrimarySlate.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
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
    
    // Estado de Llantas
    val expiredTires = mutableListOf<String>()
    viewModel.selectedVehicle?.let { v ->
        fun isExpired(dot: String): Boolean {
            if (dot.length != 4) return false
            return try {
                val year = 2000 + dot.substring(2).toInt()
                val week = dot.substring(0, 2).toInt()
                val manufactureDate = LocalDate.of(year, 1, 1).plusWeeks(week.toLong())
                manufactureDate.plusYears(3).isBefore(LocalDate.now())
            } catch (e: Exception) { false }
        }
        if (isExpired(v.frontTireDot)) expiredTires.add("Delantera")
        if (isExpired(v.rearTireDot)) expiredTires.add("Trasera")
    }

    val fuelAnomaly = viewModel.getFuelAnomaly()
    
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
            Column(modifier = Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                
                if (criticalTasks.isEmpty() && criticalDocs.isEmpty() && expiredTires.isEmpty() && fuelAnomaly == null) {
                    Text("¡Tu moto está en excelente estado! No hay alertas pendientes.", fontSize = 16.sp)
                } else {
                    if (criticalTasks.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("MANTENIMIENTOS PENDIENTES:", fontWeight = FontWeight.ExtraBold, color = StatusRed, fontSize = 13.sp)
                            criticalTasks.forEach { task ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(task.statusColor))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${task.name}: ", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(if (task.nextCheckDate != null) "Vence pronto" else "Faltan ${task.remainingKm} km", fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    if (criticalDocs.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("TRÁMITES POR VENCER:", fontWeight = FontWeight.ExtraBold, color = StatusOrange, fontSize = 13.sp)
                            criticalDocs.forEach { doc ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(doc.statusColor))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${doc.name}: ", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Vence en ${doc.daysRemaining} días", fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    if (expiredTires.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("ESTADO DE LLANTAS (CRÍTICO):", fontWeight = FontWeight.ExtraBold, color = StatusRed, fontSize = 13.sp)
                            expiredTires.forEach { tire ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, null, tint = StatusRed, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("La llanta $tire tiene más de 3 años. El caucho podría estar cristalizado.", fontSize = 13.sp, color = Color.Gray)
                                }
                            }
                        }
                    }

                    fuelAnomaly?.let {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("ANOMALÍA DE COMBUSTIBLE:", fontWeight = FontWeight.ExtraBold, color = StatusRed, fontSize = 13.sp)
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.AutoMirrored.Filled.TrendingDown, null, tint = StatusRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(it, fontSize = 13.sp, color = Color.Gray)
                            }
                        }
                    }
                }
                
                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
                Text("Este diagnóstico se basa en el kilometraje actual, fechas de trámites registrados y códigos DOT de tus llantas.", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Entendido") } }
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
