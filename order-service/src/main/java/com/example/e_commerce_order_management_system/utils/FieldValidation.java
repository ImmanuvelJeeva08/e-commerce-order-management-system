package com.example.e_commerce_order_management_system.utils;

import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Component
public class FieldValidation {

    public final static String NAME = "Name is mandatory";
    public final static String PRICE = "Product price is mandatory";
    public final static String STOCK_AVAILABLE = "Product price is mandatory";
    public final static String EMAIL = "EMAIL is mandatory";
    public final static String EMAIL_INVALID = "EMAIL is invalid";
    public final static String MOBILE_NUMBER = "MOBILE NUMBER is mandatory";
    public final static String PASSWORD = "Password is mandatory";

    public final static String ADDRESS_LINE = "ADDRESS_LINE Can not be empty";
    public final static String CITY = "City Can not be empty";
    public final static String STATE = "State Can not be empty";
    public final static String COUNTRY = "Country Can not be empty";
    public final static String POSTALCODE = "PostalCode Can not be empty";

}
