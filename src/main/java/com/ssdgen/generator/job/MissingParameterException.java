package com.ssdgen.generator.job;

/** A request parameter is missing or not valid. The API answers with HTTP 400 and the message. */
public class MissingParameterException extends Exception {

    public MissingParameterException(String message) {
        super(message);
    }
}
