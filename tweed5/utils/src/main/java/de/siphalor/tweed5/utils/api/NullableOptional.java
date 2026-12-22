package de.siphalor.tweed5.utils.api;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.Objects;
import java.util.function.Function;

/**
 * An optional that can hold null values.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@EqualsAndHashCode
public class NullableOptional<T extends @Nullable Object> {
	private static final NullableOptional<?> EMPTY = new NullableOptional<>(null, false);

	@Getter
	private final T value;
	private final boolean present;

	public static <T extends @Nullable Object> NullableOptional<T> of(T value) {
		return new NullableOptional<>(value, true);
	}

	public static <T extends @Nullable Object> NullableOptional<T> empty() {
		//noinspection unchecked
		return (NullableOptional<T>) EMPTY;
	}

	public boolean exists() {
		return present;
	}

	public Optional<@NonNull T> flatten() {
		return Optional.ofNullable(value);
	}

	public <U extends @Nullable Object> NullableOptional<U> map(Function<T, U> mapper) {
		if (!present) {
			return empty();
		}
		return of(mapper.apply(value));
	}

	public <U extends @Nullable Object> NullableOptional<U> flatMap(Function<T, NullableOptional<U>> mapper) {
		if (!present) {
			return empty();
		}
		return Objects.requireNonNull(mapper.apply(value), "mapper returned null");
	}

	public String toString() {
		if (!present) {
			return "NullableOptional(empty)";
		}
		return "NullableOptional(value=" + this.value + ")";
	}
}
