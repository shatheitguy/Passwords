package com.hegocre.nextcloudpasswords.data.otp

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Upper case when stored ("SHA256"), lower case inside this app. Reads either. */
internal object OtpAlgorithmSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("OtpAlgorithm", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) =
        encoder.encodeString(value.uppercase())

    override fun deserialize(decoder: Decoder): String = decoder.decodeString().lowercase()
}

/** Stores the secret without the spaces, dashes and padding people paste along with it. */
internal object OtpSecretSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("OtpSecret", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(
        value.filterNot { it.isWhitespace() || it == '-' || it == '=' }.uppercase()
    )

    override fun deserialize(decoder: Decoder): String = decoder.decodeString()
}
