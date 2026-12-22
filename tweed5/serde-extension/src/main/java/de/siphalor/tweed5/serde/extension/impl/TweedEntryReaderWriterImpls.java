package de.siphalor.tweed5.serde.extension.impl;

import de.siphalor.tweed5.core.api.entry.*;
import de.siphalor.tweed5.serde.extension.api.*;
import de.siphalor.tweed5.serde.extension.api.read.result.ThrowingReadFunction;
import de.siphalor.tweed5.serde.extension.api.read.result.TweedReadIssue;
import de.siphalor.tweed5.serde.extension.api.read.result.TweedReadResult;
import de.siphalor.tweed5.serde.extension.api.readwrite.TweedEntryReaderWriter;
import de.siphalor.tweed5.serde_api.api.*;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class TweedEntryReaderWriterImpls {
	public static final TweedEntryReaderWriter<Boolean, ConfigEntry<Boolean>> BOOLEAN_READER_WRITER = new PrimitiveReaderWriter<>(
			TweedDataToken::readAsBoolean, TweedDataVisitor::visitBoolean);
	public static final TweedEntryReaderWriter<Byte, ConfigEntry<Byte>> BYTE_READER_WRITER = new PrimitiveReaderWriter<>(TweedDataToken::readAsByte, TweedDataVisitor::visitByte);
	public static final TweedEntryReaderWriter<Short, ConfigEntry<Short>> SHORT_READER_WRITER = new PrimitiveReaderWriter<>(TweedDataToken::readAsShort, TweedDataVisitor::visitShort);
	public static final TweedEntryReaderWriter<Integer, ConfigEntry<Integer>> INT_READER_WRITER = new PrimitiveReaderWriter<>(TweedDataToken::readAsInt, TweedDataVisitor::visitInt);
	public static final TweedEntryReaderWriter<Long, ConfigEntry<Long>> LONG_READER_WRITER = new PrimitiveReaderWriter<>(TweedDataToken::readAsLong, TweedDataVisitor::visitLong);
	public static final TweedEntryReaderWriter<Float, ConfigEntry<Float>> FLOAT_READER_WRITER = new PrimitiveReaderWriter<>(TweedDataToken::readAsFloat, TweedDataVisitor::visitFloat);
	public static final TweedEntryReaderWriter<Double, ConfigEntry<Double>> DOUBLE_READER_WRITER = new PrimitiveReaderWriter<>(TweedDataToken::readAsDouble, TweedDataVisitor::visitDouble);
	public static final TweedEntryReaderWriter<String, ConfigEntry<String>> STRING_READER_WRITER = new PrimitiveReaderWriter<>(TweedDataToken::readAsString, TweedDataVisitor::visitString);
	public static final TweedEntryReaderWriter<Enum<?>, ConfigEntry<Enum<?>>> ENUM_READER_WRITER = new EnumReaderWriter<>();

	public static final TweedEntryReaderWriter<Object, NullableConfigEntry<Object>> NULLABLE_READER_WRITER = new NullableReaderWriter<>();
	public static final TweedEntryReaderWriter<Collection<Object>, CollectionConfigEntry<Object, Collection<Object>>> COLLECTION_READER_WRITER = new CollectionReaderWriter<>();
	public static final TweedEntryReaderWriter<Object, MutableStructuredConfigEntry<Object>> MUTABLE_STRUCTURED_READER_WRITER = new MutableStructuredReaderWriter<>();
	public static final TweedEntryReaderWriter<Object, CompoundConfigEntry<Object>> COMPOUND_READER_WRITER = new MutableStructuredReaderWriter<>();

	public static final TweedEntryReaderWriter<Object, ConfigEntry<Object>> NOOP_READER_WRITER = new NoopReaderWriter();

	public static class NullableReaderWriter<T extends @Nullable Object> implements TweedEntryReaderWriter<T, NullableConfigEntry<T>> {
		@Override
		public TweedReadResult<T> read(TweedDataReader reader, NullableConfigEntry<T> entry, TweedReadContext context) {
			try {
				if (reader.peekToken().isNull()) {
					reader.readToken();
					return TweedReadResult.ok(null);
				}
			} catch (TweedDataReadException e) {
				return TweedReadResult.failed(TweedReadIssue.error(e, context));
			}

			return context.readSubEntry(reader, entry.nonNullEntry(), NullableConfigEntry.NON_NULL_SUB_ENTRY_KEY);
		}

		@Override
		public void write(
				TweedDataVisitor writer,
				@Nullable T value,
				NullableConfigEntry<T> entry,
				TweedWriteContext context
		) throws TweedEntryWriteException, TweedDataWriteException {
			if (value == null) {
				writer.visitNull();
			} else {
				context.writeSubEntry(writer, entry.nonNullEntry(), NullableConfigEntry.NON_NULL_SUB_ENTRY_KEY, value);
			}
		}
	}

	@Deprecated
	@RequiredArgsConstructor
	public static class FixedNullableReader<T extends @Nullable Object, C extends ConfigEntry<T>> implements TweedEntryReader<T, C> {
		private final TweedEntryReader<T, C> delegate;

		@Override
		public TweedReadResult<T> read(TweedDataReader reader, C entry, TweedReadContext context) {
			try {
				if (reader.peekToken().isNull()) {
					reader.readToken();
					return TweedReadResult.ok(null);
				}
			} catch (TweedDataReadException e) {
				return TweedReadResult.failed(TweedReadIssue.error(e, context));
			}
			return delegate.read(reader, entry, context);
		}
	}

	@Deprecated
	@RequiredArgsConstructor
	public static class FixedNullableWriter<T extends @Nullable Object, C extends ConfigEntry<T>> implements TweedEntryWriter<T, C> {
		private final TweedEntryWriter<T, C> delegate;

		@Override
		public void write(TweedDataVisitor writer, T value, C entry, TweedWriteContext context) throws TweedEntryWriteException, TweedDataWriteException {
			if (value == null) {
				writer.visitNull();
			} else {
				delegate.write(writer, value, entry, context);
			}
		}
	}

	@RequiredArgsConstructor
	private static class PrimitiveReaderWriter<T> implements TweedEntryReaderWriter<T, ConfigEntry<T>> {
		private final PrimitiveReadFunction<T> readerFunction;
		private final PrimitiveWriteFunction<T> writerFunction;

		@Override
		public TweedReadResult<T> read(TweedDataReader reader, ConfigEntry<T> entry, TweedReadContext context) {
			try {
				return TweedReadResult.ok(readerFunction.read(reader.readToken()));
			} catch (TweedDataReadException e) {
				return TweedReadResult.failed(TweedReadIssue.error(e, context));
			}
		}

		@Override
		public void write(TweedDataVisitor writer, @Nullable T value, ConfigEntry<T> entry, TweedWriteContext context) throws TweedEntryWriteException, TweedDataWriteException {
			requireNonNullWriteValue(value, context);
			writerFunction.write(writer, value);
		}
	}

	@RequiredArgsConstructor
	public static class EnumReaderWriter<T extends @Nullable Enum<?>> implements TweedEntryReaderWriter<T, ConfigEntry<T>> {
		@Override
		public TweedReadResult<T> read(TweedDataReader reader, ConfigEntry<T> entry, TweedReadContext context) {
			//noinspection unchecked,rawtypes
			return requireToken(reader, TweedDataToken::canReadAsString, "Expected string", context)
					.map(TweedDataToken::readAsString, context)
					.andThen(ThrowingReadFunction.any(
							context,
							value -> (T) Enum.valueOf(((Class) entry.valueClass()), value),
							value -> (T) Enum.valueOf(((Class) entry.valueClass()), value.toUpperCase(Locale.ROOT))
					), context);
		}

		@Override
		public void write(
				TweedDataVisitor writer,
				T value,
				ConfigEntry<T> entry,
				TweedWriteContext context
		) throws TweedEntryWriteException, TweedDataWriteException {
			requireNonNullWriteValue(value, context);
			writer.visitString(value.name());
		}
	}

	public static class CollectionReaderWriter<T extends @Nullable Object, C extends @Nullable Collection<T>> implements TweedEntryReaderWriter<C, CollectionConfigEntry<T, C>> {
		@Override
		public TweedReadResult<C> read(TweedDataReader reader, CollectionConfigEntry<T, C> entry, TweedReadContext context) {
			return requireToken(reader, TweedDataToken::isListStart, "Expected list start", context).andThen(_token -> {
				if (reader.peekToken().isListEnd()) {
					reader.readToken();
					return TweedReadResult.ok(entry.instantiateCollection(0));
				}

				ConfigEntry<T> elementEntry = entry.elementEntry();
				List<T> list = new ArrayList<>(20);
				List<TweedReadIssue> issues = new ArrayList<>();
				int i = 0;
				while (true) {
					try {
						TweedDataToken token = reader.peekToken();
						if (token.isListEnd()) {
							reader.readToken();
							break;
						} else if (token.isListValue()) {
							TweedReadResult<T> elementResult = context.readSubEntry(
									reader,
									elementEntry,
									SubEntryKey.structured(CollectionConfigEntry.ELEMENT_KEY, Integer.toString(i))
							);
							issues.addAll(Arrays.asList(elementResult.issues()));
							if (elementResult.isFailed()) {
								return TweedReadResult.failed(issues.toArray(new TweedReadIssue[0]));
							} else if (elementResult.hasValue()) {
								list.add(elementResult.value());
							}
						} else {
							issues.add(TweedReadIssue.error(
									"Unexpected token " + token + ": expected next list value or list end",
									context
							));
							return TweedReadResult.failed(issues.toArray(new TweedReadIssue[0]));
						}
					} catch (TweedDataReadException e) {
						issues.add(TweedReadIssue.error(e, context));
					}
					i++;
				}
				C result = entry.instantiateCollection(list.size());
				result.addAll(list);
				if (issues.isEmpty()) {
					return TweedReadResult.ok(result);
				}
				return TweedReadResult.withIssues(result, issues.toArray(new TweedReadIssue[0]));
			}, context);
		}

		@Override
		public void write(TweedDataVisitor writer, C value, CollectionConfigEntry<T, C> entry, TweedWriteContext context)
				throws TweedEntryWriteException, TweedDataWriteException {
			requireNonNullWriteValue(value, context);

			if (value.isEmpty()) {
				writer.visitEmptyList();
				return;
			}

			writer.visitListStart();

			visitStructuredEntryShallow(entry, value, new ShallowValueVisitor() {
				@Override
				public <U extends @Nullable Object> void visit(ConfigEntry<U> entry, SubEntryKey key, U value)
						throws TweedDataWriteException, TweedEntryWriteException {
					context.writeSubEntry(writer, entry, key, value);
				}
			});

			writer.visitListEnd();
		}
	}

	public static class MutableStructuredReaderWriter<T, E extends MutableStructuredConfigEntry<T>>
			implements TweedEntryReaderWriter<T, E> {
		@Override
		public TweedReadResult<T> read(
				TweedDataReader reader,
				E entry,
				TweedReadContext context
		) {
			return requireToken(reader, TweedDataToken::isMapStart, "Expected map start", context).andThen(_token -> {
				T compoundValue = entry.instantiateValue();
				List<TweedReadIssue> issues = new ArrayList<>();
				while (true) {
					try {
						TweedDataToken token = reader.readToken();
						if (token.isMapEnd()) {
							break;
						} else if (token.isMapEntryKey()) {
							String key = token.readAsString();

							//noinspection unchecked
							ConfigEntry<Object> subEntry = (ConfigEntry<Object>) entry.getEntry(key);
							if (subEntry == null) {
								TweedReadResult<Object> noopResult = NOOP_READER_WRITER.read(reader, null, context);
								issues.addAll(Arrays.asList(noopResult.issues()));
								if (noopResult.isFailed()) {
									return TweedReadResult.failed(issues.toArray(new TweedReadIssue[0]));
								}
								continue;
							}

							TweedReadResult<Object> subEntryResult = context.readSubEntry(
									reader,
									subEntry,
									SubEntryKey.addressable(key, key, key)
							);

							issues.addAll(Arrays.asList(subEntryResult.issues()));
							if (subEntryResult.isFailed() || subEntryResult.isError()) {
								return TweedReadResult.failed(issues.toArray(new TweedReadIssue[0]));
							} else if (subEntryResult.hasValue()) {
								entry.set(compoundValue, key, subEntryResult.value());
							}
						} else {
							issues.add(TweedReadIssue.error(
									"Unexpected token " + token + ": Expected map key or map end",
									context
							));
							return TweedReadResult.failed(issues.toArray(new TweedReadIssue[0]));
						}
					} catch (TweedDataReadException e) {
						throw new TweedEntryReadException("Failed reading compound entry", e, context);
					}
				}
				if (issues.isEmpty()) {
					return TweedReadResult.ok(compoundValue);
				} else {
					return TweedReadResult.withIssues(compoundValue, issues.toArray(new TweedReadIssue[0]));
				}
			}, context);
		}

		@Override
		public void write(
				TweedDataVisitor writer,
				@Nullable T value,
				E entry,
				TweedWriteContext context
		) throws TweedEntryWriteException, TweedDataWriteException {
			requireNonNullWriteValue(value, context);

			writer.visitMapStart();

			visitStructuredEntryShallow(entry, value, new ShallowValueVisitor() {
				@Override
				public <U extends @Nullable Object> void visit(ConfigEntry<U> subEntry, SubEntryKey key, U subValue)
						throws TweedDataWriteException, TweedEntryWriteException {
					if (key.value() != null) {
						writer.visitMapEntryKey(key.value());
						context.writeSubEntry(writer, subEntry, key, subValue);
					}
				}
			});

			writer.visitMapEnd();
		}
	}

	public static class NoopReaderWriter implements TweedEntryReaderWriter<@Nullable Object, ConfigEntry<Object>> {
		@Override
		public TweedReadResult<@Nullable Object> read(
				TweedDataReader reader,
				ConfigEntry<@Nullable Object> entry,
				TweedReadContext context
		) {
			try {
				TweedDataToken token = reader.readToken();
				if (!token.isListStart() && !token.isMapStart()) {
					return TweedReadResult.empty();
				}

				ArrayDeque<Context> stack = new ArrayDeque<>(20);
				if (token.isListStart()) {
					stack.push(Context.LIST);
				} else if (token.isMapStart()) {
					stack.push(Context.MAP);
				}

				while (true) {
					token = reader.readToken();
					if (token.isListStart()) {
						stack.push(Context.LIST);
					} else if (token.isMapStart()) {
						stack.push(Context.MAP);
					} else if (token.isListEnd() || token.isMapEnd()) {
						stack.pop();
					}
					if (stack.isEmpty()) {
						return TweedReadResult.empty();
					}
				}
			} catch (TweedDataReadException e) {
				return TweedReadResult.failed(TweedReadIssue.error(e, context));
			}
		}

		@Override
		public void write(
				TweedDataVisitor writer,
				@Nullable Object value,
				ConfigEntry<@Nullable Object> entry,
				TweedWriteContext context
		) throws TweedDataWriteException {
			writer.visitNull();
		}

		private enum Context {
			LIST, MAP,
		}
	}

	private interface PrimitiveReadFunction<T> {
		T read(TweedDataToken token) throws TweedDataReadException;
	}

	private interface PrimitiveWriteFunction<T> {
		void write(TweedDataVisitor writer, T value) throws TweedDataWriteException;
	}

	@Contract("null, _ -> fail")
	private static <T> void requireNonNullWriteValue(
			@Nullable T value,
			TweedWriteContext context
	) throws TweedEntryWriteException {
		if (value == null) {
			throw new TweedEntryWriteException("Unable to write null value", context);
		}
	}

	private static TweedReadResult<TweedDataToken> requireToken(
			TweedDataReader reader,
			Predicate<TweedDataToken> isToken,
			String description,
			TweedReadContext context
	) {
		try {
			TweedDataToken token = reader.readToken();
			if (isToken.test(token)) {
				return TweedReadResult.ok(token);
			}
			return TweedReadResult.failed(TweedReadIssue.error(
					"Unexpected token " + token + ": " + description,
					context
			));
		} catch (TweedDataReadException e) {
			return TweedReadResult.failed(TweedReadIssue.error(e, context));
		}
	}

	private static <T extends @Nullable Object> void visitStructuredEntryShallow(
			StructuredConfigEntry<T> entry,
			T value,
			ShallowValueVisitor shallowValueVisitor
	) throws TweedDataWriteException, TweedEntryWriteException {
		entry.visitInOrder(new ConfigEntryValueVisitor() {
			private @Nullable SubEntryKey currentSubEntryKey;

			@Override
			public <U> boolean enterStructuredEntry(StructuredConfigEntry<U> vEntry, U vValue) {
				if (entry == vEntry) {
					return true;
				}
				visitEntry(vEntry, vValue);
				return false;
			}

			@Override
			public boolean enterSubEntry(SubEntryKey subEntryKey) {
				currentSubEntryKey = subEntryKey;
				return true;
			}

			@Override
			@SneakyThrows
			public <U> void visitEntry(ConfigEntry<U> vEntry, U vValue) {
				if (currentSubEntryKey != null) {
					shallowValueVisitor.visit(vEntry, currentSubEntryKey, vValue);
					currentSubEntryKey = null;
				}
			}
		}, value);
	}

	@FunctionalInterface
	private interface ShallowValueVisitor {
		<T extends @Nullable Object> void visit(ConfigEntry<T> entry, SubEntryKey key, T value)
				throws TweedDataWriteException, TweedEntryWriteException;
	}
}
