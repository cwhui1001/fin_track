package com.fintrack.exception;

public class TransactionNotFoundException extends RuntimeException {
    public TransactionNotFoundException(Long id) {
        super("Transaction " + id + " was not found");
    }
}
