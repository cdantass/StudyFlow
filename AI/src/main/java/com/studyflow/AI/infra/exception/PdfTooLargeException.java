package com.studyflow.AI.infra.exception;

public class PdfTooLargeException extends RuntimeException {
    public PdfTooLargeException(String message) {
        super(message);
    }
}
