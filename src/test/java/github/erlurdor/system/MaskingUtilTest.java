package github.erlurdor.system;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MaskingUtilTest {

    @Test
    @DisplayName("Should mask middle characters of 16-digit card number")
    void shouldMaskStandardCardNumber() {
        assertThat(MaskingUtil.maskCardNumber("1234567890123456")).isEqualTo("1234********3456");
    }

    @Test
    @DisplayName("Should mask alphanumeric card number")
    void shouldMaskAlphanumericCard() {
        assertThat(MaskingUtil.maskCardNumber("TEST-CARD-001")).isEqualTo("TEST*****-001");
    }

    @Test
    @DisplayName("Should return null for null input")
    void shouldReturnNullForNull() {
        assertThat(MaskingUtil.maskCardNumber(null)).isNull();
    }

    @Test
    @DisplayName("Should not mask short card numbers (8 chars or fewer)")
    void shouldNotMaskShortNumbers() {
        assertThat(MaskingUtil.maskCardNumber("12345678")).isEqualTo("12345678");
        assertThat(MaskingUtil.maskCardNumber("SHORT")).isEqualTo("SHORT");
    }

    @Test
    @DisplayName("Should mask 9-character card number correctly")
    void shouldMask9CharNumber() {
        assertThat(MaskingUtil.maskCardNumber("123456789")).isEqualTo("1234*6789");
    }
}
