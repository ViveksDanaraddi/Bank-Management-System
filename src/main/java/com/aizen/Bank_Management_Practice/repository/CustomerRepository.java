package com.aizen.Bank_Management_Practice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aizen.Bank_Management_Practice.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer,Long>{

}
