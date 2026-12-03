package com.example.spendwise;

import org.junit.Test;

import static org.junit.Assert.*;

public class ExampleUnitTest {

    @Test
    public void testPasswordValidation() {
        assertTrue(ValidationUtils.isValidPassword("Student@123"));
        assertTrue(ValidationUtils.isValidPassword("pass123"));
        assertFalse(ValidationUtils.isValidPassword("short"));
        assertFalse(ValidationUtils.isValidPassword("123456"));
        assertFalse(ValidationUtils.isValidPassword("abcdef"));
        assertFalse(ValidationUtils.isValidPassword(null));
    }

    @Test
    public void testMoneyFormatting() {
        assertEquals("12,345", ExpenseDb.money(12345));
        assertEquals("0", ExpenseDb.money(0));
        assertEquals("1,000,000", ExpenseDb.money(1000000));
    }

    @Test
    public void testDateHelpers() {
        assertNotNull(ExpenseDb.currentMonth());
        assertTrue(ExpenseDb.currentMonth().matches("\\d{4}-\\d{2}"));
        assertNotNull(ExpenseDb.today());
        assertTrue(ExpenseDb.today().matches("\\d{4}-\\d{2}-\\d{2}"));
    }
}