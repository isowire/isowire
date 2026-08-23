package com.isowire.iso.packager;

import com.isowire.iso.ISOMessage;

public class ISOMessageProcessException extends ISOException {
    private final ISOMessage isoMessage;

    public ISOMessageProcessException(String message, Throwable cause, ISOMessage isoMessage) {
        super(message, cause);
        this.isoMessage = isoMessage;
    }

    public ISOMessage getISOMessage() {
        return isoMessage;
    }

}
