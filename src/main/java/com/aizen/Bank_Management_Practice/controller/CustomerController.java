package com.aizen.Bank_Management_Practice.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.aizen.Bank_Management_Practice.DTO.CustomerRequest;
import com.aizen.Bank_Management_Practice.DTO.CustomerResponse;
import com.aizen.Bank_Management_Practice.entity.Customer;
import com.aizen.Bank_Management_Practice.service.CustomerService;

import jakarta.validation.Valid;

@RestController
//This class handles HTTP requests and returns data as the response
public class CustomerController {
	
	private final CustomerService customerService;
	
	 public CustomerController(CustomerService customerService) {
	        this.customerService = customerService;
	    }
	// POST /customers -> Create customer 
	 @PostMapping("/customers")
	 public CustomerResponse createCustomer(@Valid @RequestBody CustomerRequest request) {
		 return customerService.createCustomer(request);
	 }
	 
	 // GET/customer -> Backend, give me the customers
	 @GetMapping("/customers")
	 public List<CustomerResponse> getAllCustomers(){
		 return customerService.getAllCustomers();
	 }
	 /*"The client sends a GET request to /customers.
	 The CustomerController receives it using @GetMapping and calls 
	 the service layer. The service calls findAll() from CustomerRepository.
	 Since the repository extends JpaRepository, Spring Data JPA provides
	 findAll() automatically. Hibernate retrieves the customer records
	 from MySQL and converts them into Customer entities. The controller
	 then returns the list, which Spring serializes into JSON." */
	 
	 //The {id} in:this is a path variable placeholder.
	 @GetMapping("customers/{id}")
	 public CustomerResponse getCustomerById(@PathVariable Long id){
		 return customerService.getCustomerById(id);
	 }
	 @PutMapping("/customers/{id}")
	 public CustomerResponse updateCustomer(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
		 return customerService.updateCustomer(id, request);
	 }
	 @DeleteMapping("/customers/{id}")
	 public String deleteCustomer(@PathVariable Long id) {
		 customerService.deleteCustomer(id);
		 return "Customer deleted successfully";
	 }
	 

}

