package com.aizen.Bank_Management_Practice.service;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.aizen.Bank_Management_Practice.DTO.CustomerRequest;
import com.aizen.Bank_Management_Practice.DTO.CustomerResponse;
import com.aizen.Bank_Management_Practice.entity.Customer;
import com.aizen.Bank_Management_Practice.exception.ConflictException;
import com.aizen.Bank_Management_Practice.exception.CustomerNotFoundException;
import com.aizen.Bank_Management_Practice.repository.AccountRepository;
import com.aizen.Bank_Management_Practice.repository.CustomerRepository;

@Service
@Transactional(readOnly = true)
public class CustomerService {
    private final CustomerRepository customers;
    private final AccountRepository accounts;

    public CustomerService(CustomerRepository customers, AccountRepository accounts) {
        this.customers = customers;
        this.accounts = accounts;
    }

    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        Customer customer = new Customer();
        apply(customer, request);
        return response(customers.save(customer));
    }

    public List<CustomerResponse> getAllCustomers() {
        return customers.findAll().stream().map(this::response).toList();
    }

    public CustomerResponse getCustomerById(Long id) {
        return response(find(id));
    }

    @Transactional
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        Customer customer = find(id);
        apply(customer, request);
        return response(customer);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = find(id);
        if (accounts.existsByCustomerId(id)) throw new ConflictException("This customer still owns accounts.");
        customers.delete(customer);
    }

    private Customer find(Long id) {
        return customers.findById(id).orElseThrow(() -> new CustomerNotFoundException("Customer " + id + " was not found."));
    }

    private void apply(Customer customer, CustomerRequest request) {
        customer.setName(request.name().strip());
        customer.setEmail(request.email().toLowerCase(Locale.ROOT));
        customer.setPhone(request.phone());
    }

    private CustomerResponse response(Customer customer) {
        CustomerResponse result = new CustomerResponse();
        result.setId(customer.getId());
        result.setName(customer.getName());
        result.setEmail(customer.getEmail());
        result.setPhone(customer.getPhone());
        return result;
    }
}
