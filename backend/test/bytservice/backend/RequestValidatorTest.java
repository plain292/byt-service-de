package bytservice.backend;

import bytservice.frontend.QrForm;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.time.LocalDate;
import org.junit.Test;

public class RequestValidatorTest {

    @Test
    public void correctRequestHasNoError() {
        assertNull(RequestValidator.validateRequest("Фен", "Ладомир", "Не включается"));
    }

    @Test
    public void emptyTypeIsRejected() {
        assertNotNull(RequestValidator.validateRequest("  ", "Ладомир", "Не включается"));
    }

    @Test
    public void emptyModelIsRejected() {
        assertNotNull(RequestValidator.validateRequest("Фен", "", "Не включается"));
    }

    @Test
    public void emptyProblemIsRejected() {
        assertNotNull(RequestValidator.validateRequest("Фен", "Ладомир", ""));
    }

    @Test
    public void tooLongProblemIsRejected() {
        String longText = "а".repeat(RequestValidator.MAX_TEXT_LENGTH + 1);
        assertNotNull(RequestValidator.validateRequest("Фен", "Ладомир", longText));
    }

    @Test
    public void phoneMustHaveElevenDigits() {
        assertNull(RequestValidator.validatePhone("89991234567"));
        assertNotNull(RequestValidator.validatePhone("8999123"));
        assertNotNull(RequestValidator.validatePhone("8999abc4567"));
        assertNotNull(RequestValidator.validatePhone(null));
    }

    @Test
    public void newDeadlineMustBeLater() {
        LocalDate current = LocalDate.parse("2023-06-20");
        assertNull(RequestValidator.validateNewDeadline(current, LocalDate.parse("2023-06-30")));
        assertNotNull(RequestValidator.validateNewDeadline(current, LocalDate.parse("2023-06-20")));
        assertNotNull(RequestValidator.validateNewDeadline(current, LocalDate.parse("2023-06-01")));
        assertNotNull(RequestValidator.validateNewDeadline(current, null));
    }
}
