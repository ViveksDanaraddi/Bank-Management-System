package com.aizen.Bank_Management_Practice.exception;

public class InsufficientBalanceException extends RuntimeException{
	
	public InsufficientBalanceException(String message){
		super(message);
	}

}
