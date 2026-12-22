package com.aizen.Bank_Management_Practice.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.aizen.Bank_Management_Practice.DTO.AccountRequest;
import com.aizen.Bank_Management_Practice.DTO.AccountResponse;
import com.aizen.Bank_Management_Practice.entity.Account;
import com.aizen.Bank_Management_Practice.service.AccountService;

import jakarta.validation.Valid;

@RestController
public class AccountController {
	private final AccountService accountService;
	
	public AccountController(AccountService accountService) {
		this.accountService = accountService;
	}
	@PostMapping("/account")
	public AccountResponse createAccount(@Valid @RequestBody AccountRequest request) {
		return accountService.createAccount(request);
	}
	@GetMapping("/account")
	public List<AccountResponse> getAllAccount(){
		return accountService.getAllAccount();
	}
	@GetMapping("/account/{id}")
	public AccountResponse getAccountById(@PathVariable Long id) {
		return accountService.getAccountById(id);
	}
	@PutMapping("/account/{id}")
	public AccountResponse updateAccount(@PathVariable Long id, @Valid @RequestBody AccountRequest request) {
		return accountService.updateAccount(id, request);
	}
	@DeleteMapping("/account/{id}")
	public String deleteAccount(@PathVariable Long id) {
		 accountService.deleteAccount(id);
		 return "Account Deleted Successfully";	
	}

}

