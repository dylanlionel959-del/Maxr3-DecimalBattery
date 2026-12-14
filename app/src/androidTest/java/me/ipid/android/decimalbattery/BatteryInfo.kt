package me.ipid.android.decimalbattery

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.util.Locale

class BatteryInfo(
    private val context: Context,
    private val capacidadDisenoMah: Int = 5000,
    saludInicialPorcentaje: Double = 100.0,
    private val alphaSuavizado: Double = 0.25
) {
    private val batteryManager: BatteryManager =
        context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    private val prefs = context.getSharedPreferences("maxr3_decimal_battery_prefs", Context.MODE_PRIVATE)

    var saludPorcentaje: Double = prefs.getFloat("salud_bateria", saludInicialPorcentaje.toFloat())
        .toDouble()
        .coerceIn(10.0, 100.0)
        private set

    private var porcentajeFiltrado: Double? = null

    fun capacidadRealUah(): Double {
        val mahReales = capacidadDisenoMah.coerceAtLeast(1) * (saludPorcentaje / 100.0)
        return mahReales * 1000.0
    }

    fun establecerSaludManual(nuevaSalud: Double) {
        saludPorcentaje = nuevaSalud.coerceIn(10.0, 100.0)
        prefs.edit().putFloat("salud_bateria", saludPorcentaje.toFloat()).apply()
    }

    fun calibrarDesdeCargaCompleta(cargaCompletaUah: Int) {
        val capacidadNominalUah = capacidadDisenoMah.coerceAtLeast(1) * 1000.0
        if (cargaCompletaUah > 0 && capacidadNominalUah > 0.0) {
            val saludMedida = ((cargaCompletaUah.toDouble() / capacidadNominalUah) * 100.0)
                .coerceIn(10.0, 100.0)
            saludPorcentaje = ((0.75 * saludPorcentaje) + (0.25 * saludMedida)).coerceIn(10.0, 100.0)
            prefs.edit().putFloat("salud_bateria", saludPorcentaje.toFloat()).apply()
        }
    }

    fun obtenerCargaRestanteUah(): Int {
        return batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
    }

    fun obtenerNivelEntero(): Int {
        val propCapacity = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        if (propCapacity in 0..100) return propCapacity

        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        return if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).toInt().coerceIn(0, 100)
        } else {
            0
        }
    }

    fun obtenerPorcentajeDecimalConVidaUtil(): Double {
        val cargaRestanteUah = obtenerCargaRestanteUah()
        val nivelEntero = obtenerNivelEntero()
        val capReal = capacidadRealUah()

        val lecturaBruta = if (cargaRestanteUah > 0 && capReal > 0.0) {
            if (nivelEntero == 100) {
                calibrarDesdeCargaCompleta(cargaRestanteUah)
                100.0
            } else {
                val raw = (cargaRestanteUah.toDouble() / capReal) * 100.0
                val minPermitido = (nivelEntero - 1).coerceAtLeast(0).toDouble()
                val maxPermitido = (nivelEntero + 1).coerceAtMost(100).toDouble()
                raw.coerceIn(minPermitido, maxPermitido)
            }
        } else {
            nivelEntero.toDouble()
        }

        val suavizado = porcentajeFiltrado?.let { prev ->
            (alphaSuavizado * lecturaBruta) + ((1.0 - alphaSuavizado) * prev)
        } ?: lecturaBruta

        porcentajeFiltrado = suavizado
        return suavizado.coerceIn(0.0, 100.0)
    }

    fun formatearPorcentaje(decimales: Int = 2): String {
        val safeDecimales = decimales.coerceIn(1, 15)
        val valor = obtenerPorcentajeDecimalConVidaUtil()
        return String.format(Locale.US, "%.${safeDecimales}f%%", valor)
    }

    fun formatearSalud(decimales: Int = 1): String {
        val safeDecimales = decimales.coerceIn(0, 4)
        return String.format(Locale.US, "%.${safeDecimales}f%%", saludPorcentaje)
    }
}
