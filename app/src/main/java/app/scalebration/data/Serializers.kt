package app.scalebration.data

import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Writes a value as text into the backup. */
abstract class TextSerializer<T>(name: String, private val write: (T) -> String, private val read: (String) -> T) :
    KSerializer<T> {
    override val descriptor = PrimitiveSerialDescriptor("app.scalebration.$name", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: T) = encoder.encodeString(write(value))
    override fun deserialize(decoder: Decoder): T = read(decoder.decodeString())
}

object DateSerializer : TextSerializer<LocalDate>("Date", LocalDate::toString, LocalDate::parse)

object TimeSerializer : TextSerializer<Instant>("Time", Instant::toString, Instant::parse)

object PointsSerializer : TextSerializer<List<CurvePoint>>("Points", CurveText::write, CurveText::read)
