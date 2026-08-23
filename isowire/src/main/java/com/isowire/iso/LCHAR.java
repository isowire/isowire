package com.isowire.iso;

import com.isowire.iso.packager.ISOBaseVariableLengthPackager;

import java.nio.charset.StandardCharsets;

/**
 * LCHAR - Variable length alphanumeric field with 1-digit length indicator
 * Extends ISOBaseVariableLengthPackager for LCHAR field processing
 */
public class LCHAR extends ISOBaseVariableLengthPackager<String> {

    public LCHAR() {
        super(1);
    }

    @Override
    public byte[] serialize(String value, ISOFieldConfig config) {
        return value.toString().getBytes(StandardCharsets.US_ASCII);
    }

    @Override
    public String deserialize(byte[] value, ISOFieldConfig config) {
        return new String(value, StandardCharsets.US_ASCII);
    }
}
