package com.isowire.iso;

import com.isowire.iso.packager.ISOPackager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Serializable;
import java.util.*;

/**
 * ISOMessage - ISO8583 message data holder.
 * Contains MTI, bitmap, and field data. Packing/unpacking is handled by ISOPackager.
 */
public class ISOMessage extends ISODataElement implements Cloneable, Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger logger = LoggerFactory.getLogger(ISOMessage.class);
    private static final int MAX_FIELDS = 128;

    private final ISOPackager packager;

    private String mti;
    private ISOBitMap bitmap;
    private byte[] rawData;
    private int maxField = 0;

    public ISOMessage(ISOPackager packager) {
        super(new HashMap<>());
        this.bitmap = new ISOBitMap(MAX_FIELDS);
        this.packager = packager;
    }

    public void setMTI(String mti) {
        this.mti = mti;
    }

    public String getMTI() {
        return mti;
    }

    public byte[] getRawData() {
        return rawData;
    }

    public void setRawData(byte[] rawData) {
        this.rawData = rawData;
    }

    public void set(int fieldNumber, Object value) {
        super.set(fieldNumber, value);

        if (value == null || value.toString().isEmpty()) {
            bitmap.clearField(fieldNumber);
            if (fieldNumber == maxField) {
                recalculateMaxField();
            }
        } else {
            bitmap.setField(fieldNumber);
            if (fieldNumber > maxField) {
                maxField = fieldNumber;
            }
        }
    }

    public boolean hasField(int fieldNumber) {
        return bitmap.hasField(fieldNumber);
    }

    public int[] getFieldNumbers() {
        List<Integer> present = new ArrayList<>();
        for (int i = 1; i <= maxField; i++) {
            if (hasField(i)) {
                present.add(i);
            }
        }
        int[] result = new int[present.size()];
        for (int i = 0; i < present.size(); i++) {
            result[i] = present.get(i);
        }
        return result;
    }

    public void unset(int fieldNumber) {
        set(fieldNumber, null);
    }

    public ISOBitMap getBitmap() {
        return bitmap;
    }

    @Override
    public Object get(int fieldNumber) {
        return super.get(fieldNumber);
    }

    public void setBitmap(ISOBitMap bitmap) {
        this.bitmap = bitmap;
    }

    public void recalculateMaxField() {
        maxField = bitmap.getMaxField();
    }

    public int getMaxField() {
        return maxField;
    }

    @Override
    public Object clone() {
        ISOMessage cloned = (ISOMessage) super.clone();
        cloned.bitmap = this.bitmap.clone();
        cloned.maxField = this.maxField;
        cloned.mti = this.mti;
        return cloned;
    }

    /**
     * Creates a response message from this request message.
     * The request MTI is converted to its corresponding response MTI
     * (e.g. 0100 -> 0110, 0200 -> 0210).
     *
     * @return a cloned message with response MTI
     */
    public ISOMessage createResponse() {
        ISOMessage response = (ISOMessage) clone();
        response.setMTI(toResponseMTI(mti));
        return response;
    }

    /**
     * Creates a response message containing only the specified fields.
     * The request MTI is converted to its corresponding response MTI.
     *
     * @param fieldsToCopy field numbers to copy from the request
     * @return a new response message containing the specified fields
     */
    public ISOMessage createResponse(int... fieldsToCopy) {
        ISOMessage response = new ISOMessage(packager);
        response.setMTI(toResponseMTI(mti));

        if (fieldsToCopy != null) {
            for (int fieldNum : fieldsToCopy) {
                if (hasField(fieldNum)) {
                    response.set(fieldNum, get(fieldNum));
                }
            }
        }

        return response;
    }

    public ISOPackager getPackager() {
        return packager;
    }

    /**
     * Converts a request MTI to its response MTI.
     *
     * Examples:
     * 0100 -> 0110
     * 0200 -> 0210
     * 0220 -> 0230
     *
     * @param mti request MTI
     * @return response MTI, or null if the input MTI is invalid
     */
    private String toResponseMTI(String mti) {
        if (mti == null || mti.length() != 4) {
            return null;
        }

        char messageFunction = mti.charAt(2);

        if (messageFunction == '0' || messageFunction == '2') {
            messageFunction++;
        } else {
            return null; // Prevents generating responses for things that are already responses
        }

        return mti.substring(0, 2) + messageFunction + mti.charAt(3);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("ISOMessage{");
        sb.append("MTI='").append(mti).append('\'');

        int[] fieldNumbers = getFieldNumbers();
        if (fieldNumbers.length > 0) {
            sb.append(", fields=[");
            for (int i = 0; i < fieldNumbers.length; i++) {
                if (i > 0) sb.append(", ");
                sb.append(fieldNumbers[i]).append("='").append(get(fieldNumbers[i])).append('\'');
            }
            sb.append("]");
        }

        sb.append("}");
        return sb.toString();
    }
}
