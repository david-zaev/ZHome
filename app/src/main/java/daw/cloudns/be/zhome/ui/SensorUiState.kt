package daw.cloudns.be.zhome.ui

/**
 * Immutable representation of the UI state for the sensor screen. All fields
 * are nullable where appropriate so the UI can distinguish between
 * unavailable values and real numeric readings.
 *
 * @param temperature Most recent temperature reading in degrees Celsius, or null if not yet received.
 * @param humidity Most recent humidity reading in percent, or null if not yet received.
 * @param status Current connection status or informational message for the user.
 */
data class SensorUiState(
    val temperature: Float? = null,
    val humidity: Float? = null,
    val status: String = "Disconnected"
)