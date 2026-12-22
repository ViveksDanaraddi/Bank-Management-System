package com.aizen.Bank_Management_Practice.exception;

public class DuplicateAccountNumberException extends RuntimeException {
	
	public DuplicateAccountNumberException(String message) {
		super(message);
	}

}
