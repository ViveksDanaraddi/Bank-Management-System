package com.aizen.Bank_Management_Practice.exception;

public class TransactionNotFoundException extends RuntimeException {
	
	public TransactionNotFoundException(String message) {
		super(message);
	}

}
