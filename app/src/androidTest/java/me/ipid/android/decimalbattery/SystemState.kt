package me.ipid.android.decimalbattery

data class SystemState(
    val porcentajeDecimal: String = "0.00%",
    val nivelEntero: Int = 0,
    val vidaUtilRestante: String = "100.0%",
    val cargaRestanteMah: Double = 0.0,
    val capacidadRealMah: Double = 0.0
)
