package pl.polsky.kompasgeo

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import kotlin.math.*

class MainActivity : Activity(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var rotationSensor: Sensor? = null
    private var accelSensor: Sensor? = null
    private var magSensor: Sensor? = null
    private var compassView: CompassView? = null
    private lateinit var headingText: TextView
    private lateinit var statusText: TextView
    private lateinit var correctionText: TextView
    private var correction = 1.5f // Altea: approximate local magnetic declination, east-positive
    private var magneticHeading = 0f
    private var trueHeading = 0f
    private var hasHeading = false
    private val gravity = FloatArray(3)
    private val magnetic = FloatArray(3)
    private var hasGravity = false
    private var hasMagnetic = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        correction = getPreferences(Context.MODE_PRIVATE).getFloat("declination", 1.5f)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        buildScreen()
    }

    private fun buildScreen() {
        val bg = 0xFF080D0A.toInt()
        val green = 0xFF69F08A.toInt()
        val orange = 0xFFFF9B38.toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(bg)
        }
        val title = TextView(this).apply {
            text = "KOMPAS  /  GEO"
            textSize = 20f
            setTextColor(green)
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            gravity = Gravity.CENTER
            letterSpacing = 0.18f
        }
        root.addView(title, LinearLayout.LayoutParams(-1, 48))

        headingText = TextView(this).apply {
            text = "---°"
            textSize = 48f
            setTextColor(orange)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        root.addView(headingText, LinearLayout.LayoutParams(-1, 68))

        statusText = TextView(this).apply {
            text = "OCZEKIWANIE NA CZUJNIK"
            textSize = 12f
            setTextColor(green)
            gravity = Gravity.CENTER
        }
        root.addView(statusText, LinearLayout.LayoutParams(-1, 28))

        compassView = CompassView(this)
        root.addView(compassView, LinearLayout.LayoutParams(-1, 0, 1f))

        correctionText = TextView(this).apply {
            setTextColor(green)
            textSize = 14f
            gravity = Gravity.CENTER
        }
        root.addView(correctionText, LinearLayout.LayoutParams(-1, 32))
        updateCorrectionLabel()

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val minus = Button(this).apply {
            text = "− 0,5°"
            setOnClickListener { setCorrection(correction - 0.5f) }
        }
        val edit = Button(this).apply {
            text = "USTAW"
            setOnClickListener { showCorrectionDialog() }
        }
        val plus = Button(this).apply {
            text = "+ 0,5°"
            setOnClickListener { setCorrection(correction + 0.5f) }
        }
        row.addView(minus, LinearLayout.LayoutParams(0, 52, 1f))
        row.addView(edit, LinearLayout.LayoutParams(0, 52, 1f))
        row.addView(plus, LinearLayout.LayoutParams(0, 52, 1f))
        root.addView(row, LinearLayout.LayoutParams(-1, 58))

        val note = TextView(this).apply {
            text = "Bez GPS • kierunek z magnetometru • korekta ręczna"
            textSize = 10f
            setTextColor(0xFF91A49A.toInt())
            gravity = Gravity.CENTER
        }
        root.addView(note, LinearLayout.LayoutParams(-1, 28))
        setContentView(root)
    }

    private fun setCorrection(value: Float) {
        correction = ((value + 180f) % 360f + 360f) % 360f - 180f
        getPreferences(Context.MODE_PRIVATE).edit().putFloat("declination", correction).apply()
        updateHeading()
        updateCorrectionLabel()
    }

    private fun updateCorrectionLabel() {
        val direction = if (correction >= 0) "E" else "W"
        correctionText.text = String.format(Locale.getDefault(), "KOREKTA: %.1f° %s", abs(correction), direction)
    }

    private fun showCorrectionDialog() {
        val input = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_SIGNED or
                    android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(String.format(Locale.US, "%.1f", correction))
            hint = "np. 1.5 (E) lub -1.5 (W)"
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Korekta deklinacji")
            .setMessage("Wpisz stopnie: wartość dodatnia = wschód (E), ujemna = zachód (W).")
            .setView(input)
            .setNegativeButton("ANULUJ", null)
            .setPositiveButton("ZAPISZ") { _, _ ->
                val v = input.text.toString().replace(',', '.').toFloatOrNull()
                if (v != null && v in -30f..30f) setCorrection(v)
                else Toast.makeText(this, "Podaj wartość od −30° do +30°", Toast.LENGTH_SHORT).show()
            }.show()
    }

    override fun onResume() {
        super.onResume()
        if (rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
        } else {
            accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            magSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (rotationSensor != null && event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            val matrix = FloatArray(9)
            SensorManager.getRotationMatrixFromVector(matrix, event.values)
            val orientation = FloatArray(3)
            SensorManager.getOrientation(matrix, orientation)
            magneticHeading = normalize(Math.toDegrees(orientation[0].toDouble()).toFloat())
            updateHeading()
        } else {
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    for (i in 0..2) gravity[i] = event.values[i]
                    hasGravity = true
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    for (i in 0..2) magnetic[i] = event.values[i]
                    hasMagnetic = true
                }
            }
            if (hasGravity && hasMagnetic) {
                val r = FloatArray(9)
                val i = FloatArray(9)
                if (SensorManager.getRotationMatrix(r, i, gravity, magnetic)) {
                    val orientation = FloatArray(3)
                    SensorManager.getOrientation(r, orientation)
                    magneticHeading = normalize(Math.toDegrees(orientation[0].toDouble()).toFloat())
                    updateHeading()
                }
            }
        }
    }

    private fun updateHeading() {
        trueHeading = normalize(magneticHeading + correction)
        hasHeading = true
        headingText.text = String.format(Locale.getDefault(), "%03.0f°", trueHeading)
        statusText.text = "GEO  •  MAG ${String.format(Locale.getDefault(), "%03.0f°", magneticHeading)}"
        compassView?.setHeading(trueHeading)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        statusText.text = when (accuracy) {
            SensorManager.SENSOR_STATUS_UNRELIABLE -> "SŁABY SYGNAŁ CZUJNIKA — KALIBRUJ"
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "DOKŁADNOŚĆ NISKA"
            else -> if (hasHeading) "CZUJNIK AKTYWNY" else "OCZEKIWANIE NA CZUJNIK"
        }
    }

    private fun normalize(v: Float): Float = (v % 360f + 360f) % 360f
}

private class CompassView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var heading = 0f
    private val green = 0xFF69F08A.toInt()
    private val dimGreen = 0xFF285A3A.toInt()
    private val orange = 0xFFFF9B38.toInt()
    private val white = 0xFFE7F0E9.toInt()

    fun setHeading(value: Float) {
        heading = value
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(width, height) * 0.43f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = dimGreen
        canvas.drawCircle(cx, cy, radius, paint)
        paint.strokeWidth = 1f
        canvas.drawCircle(cx, cy, radius * 0.82f, paint)

        canvas.save()
        canvas.rotate(-heading, cx, cy)
        for (deg in 0 until 360 step 5) {
            val major = deg % 30 == 0
            val medium = deg % 10 == 0
            val outer = radius
            val inner = radius - when {
                major -> radius * 0.13f
                medium -> radius * 0.085f
                else -> radius * 0.045f
            }
            paint.color = if (major) green else dimGreen
            paint.strokeWidth = if (major) 2.5f else 1.2f
            canvas.drawLine(cx, cy - outer, cx, cy - inner, paint)
            if (deg % 30 == 0) {
                val labelRadius = radius * 0.72f
                val label = when (deg) {
                    0 -> "N"; 90 -> "E"; 180 -> "S"; 270 -> "W"
                    else -> deg.toString()
                }
                paint.style = Paint.Style.FILL
                paint.color = if (deg % 90 == 0) orange else green
                paint.textSize = if (deg % 90 == 0) radius * 0.105f else radius * 0.075f
                paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText(label, cx, cy - labelRadius + paint.textSize / 3f, paint)
                paint.style = Paint.Style.STROKE
            }
        }
        // North pointer on the rotating rose
        paint.style = Paint.Style.FILL
        paint.color = orange
        val path = android.graphics.Path().apply {
            moveTo(cx, cy - radius * 0.58f)
            lineTo(cx - radius * 0.075f, cy - radius * 0.40f)
            lineTo(cx + radius * 0.075f, cy - radius * 0.40f)
            close()
        }
        canvas.drawPath(path, paint)
        canvas.restore()

        // Fixed top index
        paint.color = orange
        paint.style = Paint.Style.FILL
        val index = android.graphics.Path().apply {
            moveTo(cx, cy - radius - 5f)
            lineTo(cx - radius * 0.055f, cy - radius + radius * 0.11f)
            lineTo(cx + radius * 0.055f, cy - radius + radius * 0.11f)
            close()
        }
        canvas.drawPath(index, paint)

        paint.color = white
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = radius * 0.07f
        paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        canvas.drawText("PÓŁNOC GEO", cx, cy + radius * 0.30f, paint)
    }
}
