package com.attendance.app.data.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

/**
 * Decodes a JSON primitive (string, number, boolean) into a String safely.
 */
object FlexibleStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }

    override fun deserialize(decoder: Decoder): String {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
        val element = jsonDecoder.decodeJsonElement()
        return when (element) {
            is JsonNull -> ""
            is JsonPrimitive -> element.contentOrNull ?: ""
            else -> element.toString()
        }
    }
}

/**
 * Decodes a nullable JSON primitive into a String? safely.
 */
@OptIn(ExperimentalSerializationApi::class)
object FlexibleNullableStringSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleNullableString", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value)
    }

    override fun deserialize(decoder: Decoder): String? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
        val element = jsonDecoder.decodeJsonElement()
        return when (element) {
            is JsonNull -> null
            is JsonPrimitive -> element.contentOrNull
            else -> element.toString()
        }
    }
}

/**
 * Decodes an integer from JSON numbers, floating-point numbers, or numeric strings.
 * Defaults to 0 on malformed values instead of throwing.
 */
object FlexibleIntSerializer : KSerializer<Int> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleInt", PrimitiveKind.INT)

    override fun serialize(encoder: Encoder, value: Int) {
        encoder.encodeInt(value)
    }

    override fun deserialize(decoder: Decoder): Int {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeInt()
        val element = jsonDecoder.decodeJsonElement()
        if (element !is JsonPrimitive || element is JsonNull) return 0
        element.intOrNull?.let { return it }
        element.doubleOrNull?.let { return it.toInt() }
        val text = element.contentOrNull?.trim() ?: return 0
        return text.toIntOrNull() ?: text.toDoubleOrNull()?.toInt() ?: 0
    }
}

/**
 * Decodes a nullable integer from JSON numbers, floating-point numbers, or numeric strings.
 */
@OptIn(ExperimentalSerializationApi::class)
object FlexibleNullableIntSerializer : KSerializer<Int?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleNullableInt", PrimitiveKind.INT)

    override fun serialize(encoder: Encoder, value: Int?) {
        if (value == null) encoder.encodeNull() else encoder.encodeInt(value)
    }

    override fun deserialize(decoder: Decoder): Int? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeInt()
        val element = jsonDecoder.decodeJsonElement()
        if (element !is JsonPrimitive || element is JsonNull) return null
        element.intOrNull?.let { return it }
        element.doubleOrNull?.let { return it.toInt() }
        val text = element.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return text.toIntOrNull() ?: text.toDoubleOrNull()?.toInt() ?: 0
    }
}

/**
 * Decodes a list of table rows where individual cells may be strings, numbers, booleans, or null.
 */
@OptIn(ExperimentalSerializationApi::class)
object FlexibleTableRowsSerializer : KSerializer<List<List<String>>?> {
    private val delegate = ListSerializer(ListSerializer(FlexibleStringSerializer))
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("FlexibleTableRows")

    override fun serialize(encoder: Encoder, value: List<List<String>>?) {
        if (value == null) {
            encoder.encodeNull()
        } else {
            delegate.serialize(encoder, value)
        }
    }

    override fun deserialize(decoder: Decoder): List<List<String>>? {
        val jsonDecoder = decoder as? JsonDecoder ?: return delegate.deserialize(decoder)
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull || element !is JsonArray) return null
        return element.mapNotNull { rowElement ->
            (rowElement as? JsonArray)?.map { cell ->
                when (cell) {
                    is JsonNull -> ""
                    is JsonPrimitive -> when {
                        cell.isString -> cell.content
                        cell.booleanOrNull != null -> cell.booleanOrNull.toString()
                        else -> cell.contentOrNull ?: ""
                    }
                    else -> cell.toString()
                }
            }
        }
    }
}

/**
 * Decodes a list of strings where elements may be numbers or null.
 */
@OptIn(ExperimentalSerializationApi::class)
object FlexibleStringListSerializer : KSerializer<List<String>?> {
    private val delegate = ListSerializer(FlexibleStringSerializer)
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("FlexibleStringList")

    override fun serialize(encoder: Encoder, value: List<String>?) {
        if (value == null) {
            encoder.encodeNull()
        } else {
            delegate.serialize(encoder, value)
        }
    }

    override fun deserialize(decoder: Decoder): List<String>? {
        val jsonDecoder = decoder as? JsonDecoder ?: return delegate.deserialize(decoder)
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull || element !is JsonArray) return null
        return element.map { item ->
            when (item) {
                is JsonNull -> ""
                is JsonPrimitive -> item.contentOrNull ?: ""
                else -> item.toString()
            }
        }
    }
}
