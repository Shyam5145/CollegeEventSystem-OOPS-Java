package utilities;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("StringUtils: input validation and text helpers")
class StringUtilsTest {

    @Test
    @DisplayName("accepts valid email addresses")
    void validEmails() {
        assertTrue(StringUtils.isValidEmail("asha@college.edu"));
        assertTrue(StringUtils.isValidEmail("a.b@dept.college.ac.in"));
    }

    @Test
    @DisplayName("rejects invalid email addresses")
    void invalidEmails() {
        assertFalse(StringUtils.isValidEmail(null));
        assertFalse(StringUtils.isValidEmail("ashacollege.edu"));     // no @
        assertFalse(StringUtils.isValidEmail("asha@@college.edu"));   // two @
        assertFalse(StringUtils.isValidEmail("@college.edu"));        // nothing before @
        assertFalse(StringUtils.isValidEmail("asha@college"));        // no dot in domain
        assertFalse(StringUtils.isValidEmail("asha@college."));       // ends with dot
        assertFalse(StringUtils.isValidEmail("as ha@college.edu"));   // space
    }

    @Test
    @DisplayName("formats names in title case")
    void titleCase() {
        assertEquals("Asha Rao", StringUtils.toTitleCase("  aSha   RAO "));
    }

    @Test
    @DisplayName("formats announcements with a capital letter and full stop")
    void announcement() {
        assertEquals("Welcome to the new semester.",
                StringUtils.formatAnnouncement("welcome to the new semester"));
        assertEquals("Contest today!", StringUtils.formatAnnouncement("contest today!"));
        assertEquals("", StringUtils.formatAnnouncement("   "));
    }

    @Test
    @DisplayName("password hash is repeatable, salted by user ID, and never the plain password")
    void passwordHash() {
        String hash = StringUtils.hashPassword("S001", "stud123");
        assertEquals(64, hash.length());                                     // SHA-256 in hex
        assertEquals(hash, StringUtils.hashPassword("S001", "stud123"));
        assertNotEquals(hash, StringUtils.hashPassword("S002", "stud123"));  // salt differs
        assertFalse(hash.contains("stud123"));
    }

    @Test
    @DisplayName("encode/decode round trip keeps '|', '\\' and line breaks")
    void encodeDecode() {
        String[] fields = {"E001", "Fest | Night", "C:\\path", "line1\nline2"};
        String line = StringUtils.encode((Object[]) fields);
        assertFalse(line.contains("\n"));
        assertArrayEquals(fields, StringUtils.decode(line));
    }
}
