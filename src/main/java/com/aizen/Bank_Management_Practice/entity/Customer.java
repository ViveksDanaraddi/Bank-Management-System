package com.aizen.Bank_Management_Practice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

@Entity
public class Customer {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY) //we use it to generate the id values automatically
//	why we use private because to provide controlled access 
	private Long id;
	@NotBlank(message = "Name Is Required")
	private String name;
	@NotBlank(message = "Email Is Required")
	@Email(message = "Invalid Email Format")
	private String email;
	@NotBlank(message = "Phone No Is Required")
	private String phone;
	@OneToMany(mappedBy = "customer")
	private List<Account> accounts;
	  public Customer() {
	    }
	public Long getId() {
		return id;
	}
	public void setAccounts(List<Account> accounts) {
	    this.accounts = accounts;
	}
	public void setId(Long id) {
		this.id = id;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getEmail() {
		return email;
	}
	public void setEmail(String email) {
		this.email = email;
	}
	public String getPhone() {
		return phone;
	}
	public void setPhone(String phone) {
		this.phone = phone;
	}

}
