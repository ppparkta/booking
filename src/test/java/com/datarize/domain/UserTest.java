package com.datarize.domain;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatCode;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UserTest {

    @Nested
    @DisplayName("회원가입 이름 유효성 검증")
    class NameValidation {

        @Test
        @DisplayName("이름이 null이면 예외가 발생한다.")
        void name_null() {
            // given
            String name = null;
            LocalDate birthDate = LocalDate.of(2000, 1, 1);

            // when
            // then
            assertThatThrownBy(() ->
                    User.register(name, birthDate)
            ).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("이름이 빈 문자열이면 예외가 발생한다.")
        void name_empty() {
            // given
            String name = "";
            LocalDate birthDate = LocalDate.of(2000, 1, 1);

            // when
            // then
            assertThatThrownBy(() ->
                    User.register(name, birthDate)
            ).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("이름이 공백 문자열이면 예외가 발생한다.")
        void name_blank() {
            // given
            String name = "   ";
            LocalDate birthDate = LocalDate.of(2000, 1, 1);

            // when
            // then
            assertThatThrownBy(() ->
                    User.register(name, birthDate)
            ).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("회원가입 생년월일 유효성 검증")
    class BirthDateValidation {

        @Test
        @DisplayName("생년월일이 null이면 예외가 발생한다.")
        void birthDate_null() {
            // given
            String name = "홍길동";
            LocalDate birthDate = null;

            // when
            // then
            assertThatThrownBy(() ->
                    User.register(name, birthDate)
            ).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("생년월일이 미래 날짜면 예외가 발생한다.")
        void birthDate_future() {
            // given
            String name = "홍길동";
            LocalDate birthDate = LocalDate.now().plusDays(1);

            // when
            // then
            assertThatThrownBy(() ->
                    User.register(name, birthDate)
            ).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    @DisplayName("이름과 생년월일이 정상이라면 예외 없이 생성된다.")
    void valid_input_success() {
        // given
        String name = "홍길동";
        LocalDate birthDate = LocalDate.of(2000, 1, 1);

        // when
        // then
        assertThatCode(() ->
                User.register(name, birthDate)
        ).doesNotThrowAnyException();
    }
}
