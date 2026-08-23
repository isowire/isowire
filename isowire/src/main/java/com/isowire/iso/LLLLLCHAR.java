package com.isowire.iso;

import com.isowire.iso.packager.ISOBaseVariableLengthPackager;

import java.nio.charset.StandardCharsets;

/**
 * LLLLLCHAR - Variable length alphanumeric field with 5-digit length indicator
 * Extends ISOBaseVariableLengthPackager for very large variable-length character field processing
 */
public class LLLLLCHAR extends ISOBaseVariableLengthPackager<String> {

    public LLLLLCHAR() {
        super(5);
    }

    @Override
    public byte[] serialize(String value, ISOFieldConfig config) {
        return value == null ? new byte[0] : value.toString().getBytes(StandardCharsets.US_ASCII);
    }

    @Override
    public String deserialize(byte[] value, ISOFieldConfig config) {
        return value == null ? null : new String(value, StandardCharsets.US_ASCII);
    }
}
