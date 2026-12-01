// LoginKeyUtilTest.java
package com.maduka.rentmanager.util;

import org.junit.Test;
import static org.junit.Assert.*;

public class LoginKeyUtilTest {
    @Test
    public void sanitize_lowercasesAndStripsRtdbIllegalChars() {
        assertEquals("elias_nyoni_gmail_com", LoginKeyUtil.sanitize("Elias.Nyoni@Gmail.com"));
    }

    @Test
    public void sanitize_normalizesTzMobilesToCountryCode() {
        assertEquals("255713220441", LoginKeyUtil.sanitize("0713 220 441"));
        assertEquals("255712345678", LoginKeyUtil.sanitize("712 345 678"));
    }

    @Test
    public void sanitize_lowercasesUsernames() {
        assertEquals("elias", LoginKeyUtil.sanitize("Elias"));
    }

    @Test
    public void authEmailFor_usesHiddenDomain() {
        assertEquals("255795259567@maduka.app", LoginKeyUtil.authEmailFor("255795259567"));
    }

    @Test
    public void isDeliverableEmail_rejectsHiddenMailbox() {
        assertFalse(LoginKeyUtil.isDeliverableEmail("255795259567@maduka.app"));
        assertFalse(LoginKeyUtil.isDeliverableEmail("not-an-email"));
        assertTrue(LoginKeyUtil.isDeliverableEmail("datiusdanieldamian@gmail.com"));
    }

    @Test
    public void maskEmail_keepsDomainVisible() {
        assertEquals("d•••n@gmail.com", LoginKeyUtil.maskEmail("datiusdanieldamian@gmail.com"));
    }
}
