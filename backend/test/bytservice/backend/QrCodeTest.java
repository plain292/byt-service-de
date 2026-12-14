package bytservice.backend;

import bytservice.frontend.QrForm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class QrCodeTest {

    @Test
    public void shortTextUsesVersionOne() {
        assertEquals(21, new QrCode("test").getSize());
    }

    @Test
    public void surveyLinkUsesVersionSix() {
        assertEquals(41, new QrCode(QrForm.SURVEY_URL).getSize());
    }

    @Test
    public void finderPatternIsPresentInCorners() {
        QrCode code = new QrCode(QrForm.SURVEY_URL);
        int last = code.getSize() - 1;
        assertTrue(code.getModule(0, 0));
        assertTrue(code.getModule(last, 0));
        assertTrue(code.getModule(0, last));
    }

    @Test(expected = IllegalArgumentException.class)
    public void tooLongTextIsRejected() {
        new QrCode("a".repeat(300));
    }
}
