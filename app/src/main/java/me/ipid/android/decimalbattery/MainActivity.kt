package me.ipid.android.decimalbattery

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var batteryInfo: BatteryInfo
    private var tvDecimalPercentage: TextView? = null
    private var tvBatteryDetails: TextView? = null

    private val handler = Handler(Looper.getMainLooper())
    private val intervaloMs = 2000L

    private val actualizarRunnable = object : Runnable {
        override fun run() {
            renderizarEstado()
            handler.postDelayed(this, intervaloMs)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        batteryInfo = BatteryInfo(
            context = this,
            capacidadDisenoMah = 5000,
            saludInicialPorcentaje = 100.0,
            alphaSuavizado = 0.25
        )

        conectarVistas()
    }

    override fun onResume() {
        super.onResume()
        handler.post(actualizarRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(actualizarRunnable)
    }

    private fun conectarVistas() {
        val decimalView = findViewById<TextView?>(R.id.tvDecimalPercentage)
        val detailsView = findViewById<TextView?>(R.id.tvBatteryDetails)

        if (decimalView != null && detailsView != null) {
            tvDecimalPercentage = decimalView
            tvBatteryDetails = detailsView
            return
        }

        val root = findViewById<ViewGroup?>(android.R.id.content)?.getChildAt(0) as? ViewGroup
        if (root != null) {
            val fallbackBig = TextView(this).apply { textSize = 36f }
            val fallbackSub = TextView(this).apply { textSize = 14f }
            root.addView(fallbackBig)
            root.addView(fallbackSub)
            tvDecimalPercentage = fallbackBig
            tvBatteryDetails = fallbackSub
        }
    }

    private fun renderizarEstado() {
        val estado = SystemState(
            porcentajeDecimal = batteryInfo.formatearPorcentaje(decimales = 2),
            nivelEntero = batteryInfo.obtenerNivelEntero(),
            vidaUtilRestante = batteryInfo.formatearSalud(decimales = 1),
            cargaRestanteMah = batteryInfo.obtenerCargaRestanteUah() / 1000.0,
            capacidadRealMah = batteryInfo.capacidadRealUah() / 1000.0
        )

        tvDecimalPercentage?.text = estado.porcentajeDecimal
        tvBatteryDetails?.text = String.format(
            Locale.US,
            "Entero: %d%% | Vida útil: %s\nCarga: %.1f mAh / Cap. real: %.1f mAh",
            estado.nivelEntero,
            estado.vidaUtilRestante,
            estado.cargaRestanteMah,
            estado.capacidadRealMah
        )
    }
}
