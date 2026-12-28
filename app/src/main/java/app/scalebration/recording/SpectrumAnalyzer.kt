package app.scalebration.recording

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sin

/**
 * Reduces a window of audio to its loudness and frequency content. The audio itself is not kept.
 *
 * Fine bins (about 4 Hz wide) cover the range where a pump hums; everything above [FINE_LIMIT_HZ]
 * is summed into 1 kHz bands. All values are in dB, where a full-scale sine is 0 dB in its bin.
 */
class SpectrumAnalyzer(private val sampleRate: Int) {

    class Result(val levelDb: Double, val valuesDb: DoubleArray)

    private val binHz = sampleRate.toDouble() / WINDOW_SIZE
    private val fineBins = FIRST_BIN..(FINE_LIMIT_HZ / binHz).toInt()
    private val bands = (FINE_LIMIT_HZ until sampleRate / 2 step BAND_WIDTH_HZ).map { it to it + BAND_WIDTH_HZ }

    private val window = DoubleArray(WINDOW_SIZE) { 0.5 - 0.5 * cos(2 * PI * it / WINDOW_SIZE) }
    private val re = DoubleArray(WINDOW_SIZE)
    private val im = DoubleArray(WINDOW_SIZE)

    /** One name per entry of [Result.valuesDb]. */
    val columns: List<String> =
        fineBins.map { "hz_${it * binHz}" } + bands.map { (from, to) -> "band_${from}_$to" }

    /** [samples] must hold [WINDOW_SIZE] values. */
    fun analyze(samples: ShortArray): Result {
        val mean = samples.average()
        var sumOfSquares = 0.0
        for (i in 0 until WINDOW_SIZE) {
            val value = (samples[i] - mean) / FULL_SCALE
            sumOfSquares += value * value
            re[i] = value * window[i]
            im[i] = 0.0
        }
        fft()

        val values = DoubleArray(columns.size)
        var next = 0
        for (bin in fineBins) values[next++] = toDb(power(bin))
        for ((from, to) in bands) {
            var sum = 0.0
            for (bin in (from / binHz).toInt() + 1..(to / binHz).toInt()) sum += power(bin)
            values[next++] = toDb(sum / HANN_NOISE_BANDWIDTH)
        }
        return Result(levelDb = toDb(2 * sumOfSquares / WINDOW_SIZE), valuesDb = values)
    }

    /** Squared amplitude of the sine in [bin], corrected for the window. */
    private fun power(bin: Int): Double {
        val scale = 4.0 / WINDOW_SIZE
        return (re[bin] * re[bin] + im[bin] * im[bin]) * scale * scale
    }

    private fun toDb(power: Double) = max(SILENCE_DB, 10 * log10(power))

    /** In-place radix-2 FFT of [re] and [im]. */
    private fun fft() {
        var j = 0
        for (i in 1 until WINDOW_SIZE) {
            var bit = WINDOW_SIZE shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                re[i] = re[j].also { re[j] = re[i] }
                im[i] = im[j].also { im[j] = im[i] }
            }
        }
        var size = 2
        while (size <= WINDOW_SIZE) {
            val half = size / 2
            for (k in 0 until half) {
                val angle = -2 * PI * k / size
                val wr = cos(angle)
                val wi = sin(angle)
                for (a in k until WINDOW_SIZE step size) {
                    val b = a + half
                    val tr = re[b] * wr - im[b] * wi
                    val ti = re[b] * wi + im[b] * wr
                    re[b] = re[a] - tr
                    im[b] = im[a] - ti
                    re[a] += tr
                    im[a] += ti
                }
            }
            size *= 2
        }
    }

    companion object {
        const val WINDOW_SIZE = 4096
        const val SILENCE_DB = -140.0
        private const val FIRST_BIN = 3
        private const val FINE_LIMIT_HZ = 1000
        private const val BAND_WIDTH_HZ = 1000
        private const val FULL_SCALE = 32768.0
        private const val HANN_NOISE_BANDWIDTH = 1.5
    }
}
