package com.isowire.iso;

import com.isowire.iso.packager.ISOFixedValuePackager;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

public class SIGNED_AMOUNT extends ISOFixedValuePackager<String> {
    @Override
    public byte[] serialize(String value, ISOFieldConfig config) {

        String sign = "D";
        String amount = "";

        if (value == null) {
            amount = "0";
        } else {
            sign = value.substring(0,1);
            amount = value.substring(1);
        }

        long number = new BigDecimal(amount)
                .movePointRight(2)
                .longValueExact();

        String result = sign + String.format(
                "%0" + (config.getLength()-1) + "d",
                number
        );

        return result.getBytes(StandardCharsets.US_ASCII);
    }

    @Override
    public String deserialize(byte[] data, ISOFieldConfig config) {
        String value = new String(data, StandardCharsets.US_ASCII);

        String sign = value.substring(0,1);
        String amount = value.substring(1);

        return sign + new BigDecimal(amount).movePointLeft(2).toString();
    }
}
