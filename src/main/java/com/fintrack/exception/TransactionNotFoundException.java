package com.fintrack.exception;

public class TransactionNotFoundException extends ResourceNotFoundException {
    public TransactionNotFoundException(Long id) {
        super("Transaction", id);
    }
}
