package com.maduka.rentmanager.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PhoneFormatTest {
    @Test
    public void display_formatsNineDigitTzMobile() {
        assertEquals("+255 712 345 678", PhoneFormat.display("712345678"));
    }

    @Test
    public void display_formatsLocalZeroPrefix() {
        assertEquals("+255 754 209 663", PhoneFormat.display("0754 209 663"));
    }

    @Test
    public void display_formatsAlreadyInternational() {
        assertEquals("+255 713 776 025", PhoneFormat.display("+255713776025"));
    }

    @Test
    public void e164_stripsFormatting() {
        assertEquals("255712345678", PhoneFormat.e164Digits("+255 712 345 678"));
    }

    @Test
    public void display_blankStaysBlank() {
        assertEquals("", PhoneFormat.display("  "));
        assertEquals("", PhoneFormat.e164Digits(null));
    }
}
