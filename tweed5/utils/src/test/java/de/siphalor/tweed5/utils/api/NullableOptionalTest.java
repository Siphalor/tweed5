package de.siphalor.tweed5.utils.api;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class NullableOptionalTest {
	@Test
	void flatMapRejectsNullMapperResult() {
		assertThatNullPointerException().isThrownBy(() -> NullableOptional.of("value").flatMap(value -> null));
	}
}
