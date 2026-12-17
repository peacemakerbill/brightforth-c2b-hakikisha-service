package com.brightforth.hakikisha.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class PhoneNumbersTest {

    @Test
    void everyWayOfWritingTheSameNumberGivesOneKey() {
        for (String form : new String[] {"254712345678", "+254712345678", "0712345678", "712345678", "0712 345 678", "+254-712-345-678"}) {
            assertEquals("254712345678", PhoneNumbers.normalize(form), form);
        }
        assertEquals("254112345678", PhoneNumbers.normalize("0112345678"));
    }

    @Test
    void anythingElseIsNotAPhoneNumber() {
        for (String bad : new String[] {null, "", "abc", "12345", "254212345678", "0212345678", "25471234567", "2547123456789", "user@example.com"}) {
            assertNull(PhoneNumbers.normalize(bad), String.valueOf(bad));
        }
    }

    @Test
    void maskHidesTheMiddle() {
        assertEquals("254712****78", PhoneNumbers.mask("254712345678"));
        assertEquals("****", PhoneNumbers.mask(null));
    }
}
