package com.aizen.Bank_Management_Practice.exception;

public class AccountNotFoundException extends RuntimeException{
	
	public AccountNotFoundException(String message) {
		super(message);
	}

}
