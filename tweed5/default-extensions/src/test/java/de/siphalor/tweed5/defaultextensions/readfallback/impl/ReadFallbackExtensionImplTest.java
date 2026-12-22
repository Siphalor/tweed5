package de.siphalor.tweed5.defaultextensions.readfallback.impl;

import ch.qos.logback.classic.Level;
import de.siphalor.tweed5.core.api.entry.CollectionConfigEntry;
import de.siphalor.tweed5.core.api.entry.CompoundConfigEntry;
import de.siphalor.tweed5.core.api.entry.ConfigEntry;
import de.siphalor.tweed5.core.impl.DefaultConfigContainer;
import de.siphalor.tweed5.core.impl.entry.CollectionConfigEntryImpl;
import de.siphalor.tweed5.core.impl.entry.SimpleConfigEntryImpl;
import de.siphalor.tweed5.core.impl.entry.StaticMapCompoundConfigEntryImpl;
import de.siphalor.tweed5.defaultextensions.presets.api.PresetsExtension;
import de.siphalor.tweed5.defaultextensions.readfallback.api.ReadFallbackExtension;
import de.siphalor.tweed5.serde.extension.api.ReadWriteExtension;
import de.siphalor.tweed5.serde.extension.api.TweedReadContext;
import de.siphalor.tweed5.serde.extension.api.TweedWriteContext;
import de.siphalor.tweed5.serde.extension.api.read.result.TweedReadIssue;
import de.siphalor.tweed5.serde.extension.api.read.result.TweedReadResult;
import de.siphalor.tweed5.serde.extension.api.readwrite.TweedEntryReaderWriter;
import de.siphalor.tweed5.serde.extension.api.readwrite.TweedEntryReaderWriters;
import de.siphalor.tweed5.serde.hjson.HjsonLexer;
import de.siphalor.tweed5.serde.hjson.HjsonReader;
import de.siphalor.tweed5.serde_api.api.TweedDataReadException;
import de.siphalor.tweed5.serde_api.api.TweedDataReader;
import de.siphalor.tweed5.serde_api.api.TweedDataVisitor;
import de.siphalor.tweed5.serde_api.api.TweedDataWriteException;
import de.siphalor.tweed5.testutils.generic.log.LogCaptureJunitExtension;
import de.siphalor.tweed5.testutils.generic.log.LogsCaptor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static de.siphalor.tweed5.defaultextensions.presets.api.PresetsExtension.presetValue;
import static de.siphalor.tweed5.serde.extension.api.ReadWriteExtension.entryReaderWriter;
import static de.siphalor.tweed5.serde.extension.api.ReadWriteExtension.read;
import static de.siphalor.tweed5.serde.extension.api.readwrite.TweedEntryReaderWriters.collectionReaderWriter;
import static de.siphalor.tweed5.serde.extension.api.readwrite.TweedEntryReaderWriters.compoundReaderWriter;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(LogCaptureJunitExtension.class)
@NullMarked
class ReadFallbackExtensionImplTest {
	@Test
	void test(LogsCaptor<ReadFallbackExtensionImpl> logsCaptor) {
		DefaultConfigContainer<Integer> configContainer = new DefaultConfigContainer<>();
		configContainer.registerExtension(ReadWriteExtension.class);
		configContainer.registerExtension(PresetsExtension.class);
		configContainer.registerExtension(ReadFallbackExtension.DEFAULT);
		configContainer.finishExtensionSetup();

		ConfigEntry<Integer> entry = new SimpleConfigEntryImpl<>(configContainer, Integer.class)
				.apply(presetValue(PresetsExtension.DEFAULT_PRESET_NAME, -1))
				.apply(entryReaderWriter(new EvenIntReader()));

		configContainer.attachTree(entry);
		configContainer.initialize();

		assertThat(entry.call(read(new HjsonReader(new HjsonLexer(new StringReader("12"))))))
				.isEqualTo(TweedReadResult.ok(12));
		assertThat(logsCaptor.getLogsForLevel(Level.ERROR)).isEmpty();
		logsCaptor.clear();

		assertThat(entry.call(read(new HjsonReader(new HjsonLexer(new StringReader("13")))))).satisfies(
				r -> assertThat(r).extracting(TweedReadResult::value).isEqualTo(-1),
				r -> assertThat(r.issues()).singleElement()
						.extracting(TweedReadIssue::exception)
						.extracting(Throwable::getMessage)
						.isEqualTo("Value is not even")
				);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	@Test
	void nestedWithPather(LogsCaptor<ReadFallbackExtensionImpl> logsCaptor) {
		DefaultConfigContainer<Map<String, Object>> configContainer = new DefaultConfigContainer<>();
		configContainer.registerExtension(ReadWriteExtension.class);
		configContainer.registerExtension(PresetsExtension.class);
		configContainer.registerExtension(ReadFallbackExtension.DEFAULT);
		configContainer.finishExtensionSetup();

		CompoundConfigEntry<Map<String, Object>> root = new StaticMapCompoundConfigEntryImpl<>(
				configContainer,
				(Class<Map<String, Object>>) (Class) Map.class,
				HashMap::new,
				Collections.singletonMap(
						"first",
						new StaticMapCompoundConfigEntryImpl<>(
								configContainer,
								(Class<Map<String, Object>>) (Class) Map.class,
								HashMap::new,
								Collections.singletonMap(
										"second",
										new SimpleConfigEntryImpl<>(
												configContainer,
												Integer.class
										).apply(presetValue(PresetsExtension.DEFAULT_PRESET_NAME, -1))
												.apply(entryReaderWriter(new EvenIntReader()))
								)
						).apply(entryReaderWriter(TweedEntryReaderWriters.compoundReaderWriter()))
				)
		).apply(entryReaderWriter(compoundReaderWriter()));

		configContainer.attachTree(root);
		configContainer.initialize();

		assertThat(root.call(read(new HjsonReader(new HjsonLexer(new StringReader(
				"{first: {second: 12}}"
		))))))
				.extracting(TweedReadResult::value)
				.extracting(map -> (Map<String, Object>) map.get("first"))
				.extracting(map -> (Integer) map.get("second"))
				.isEqualTo(12);
		assertThat(logsCaptor.getLogsForLevel(Level.ERROR)).isEmpty();
		logsCaptor.clear();

		assertThat(root.call(read(new HjsonReader(new HjsonLexer(new StringReader(
				"{first: {second: 13}}"
		))))))
				.extracting(TweedReadResult::value)
				.extracting(map -> (Map<String, Object>) map.get("first"))
				.extracting(map -> (Integer) map.get("second"))
				.isEqualTo(-1);
		assertThat(logsCaptor.getLogsForLevel(Level.ERROR)).isEmpty();
	}

	@SuppressWarnings("unchecked")
	@Test
	void missingFallbackPropagatesCollectionIssues() {
		DefaultConfigContainer<List<Integer>> configContainer = new DefaultConfigContainer<>();
		configContainer.registerExtension(ReadWriteExtension.class);
		configContainer.registerExtension(PresetsExtension.class);
		configContainer.registerExtension(ReadFallbackExtension.DEFAULT);
		configContainer.finishExtensionSetup();

		ConfigEntry<Integer> elementEntry = new SimpleConfigEntryImpl<>(configContainer, Integer.class)
				.apply(entryReaderWriter(new EvenIntReader()));
		CollectionConfigEntry<Integer, List<Integer>> entry = new CollectionConfigEntryImpl<>(
				configContainer,
				(Class<List<Integer>>) (Class<?>) List.class,
				ArrayList::new,
				elementEntry
		).apply(entryReaderWriter(collectionReaderWriter()));
		configContainer.attachTree(entry);
		configContainer.initialize();

		TweedReadResult<List<Integer>> result = entry.call(read(
				new HjsonReader(new HjsonLexer(new StringReader("[2, 13, 4]")))
		));

		assertThat(result.isFailed()).isFalse();
		assertThat(result.value()).containsExactly(2, 4);
		assertThat(result.issues()).singleElement()
				.extracting(TweedReadIssue::exception)
				.extracting(Throwable::getMessage)
				.isEqualTo("Value is not even");
	}

	@Test
	void missingFallbackKeepsEntryErrorSeverity() {
		DefaultConfigContainer<Integer> configContainer = new DefaultConfigContainer<>();
		configContainer.registerExtension(ReadWriteExtension.class);
		configContainer.registerExtension(PresetsExtension.class);
		configContainer.registerExtension(ReadFallbackExtension.DEFAULT);
		configContainer.finishExtensionSetup();

		ConfigEntry<Integer> entry = new SimpleConfigEntryImpl<>(configContainer, Integer.class)
				.apply(entryReaderWriter(new EvenIntReader()));
		configContainer.attachTree(entry);
		configContainer.initialize();

		TweedReadResult<Integer> result = entry.call(read(
				new HjsonReader(new HjsonLexer(new StringReader("13")))
		));

		assertThat(result.isError()).isTrue();
		assertThat(result.hasValue()).isFalse();
		assertThat(result.issues()).singleElement()
				.extracting(TweedReadIssue::exception)
				.extracting(Throwable::getMessage)
				.isEqualTo("Value is not even");
	}

	@SuppressWarnings("unchecked")
	@Test
	void failedCollectionElementPropagatesFailure() {
		DefaultConfigContainer<List<Integer>> configContainer = new DefaultConfigContainer<>();
		configContainer.registerExtension(ReadWriteExtension.class);
		configContainer.registerExtension(PresetsExtension.class);
		configContainer.registerExtension(ReadFallbackExtension.DEFAULT);
		configContainer.finishExtensionSetup();

		ConfigEntry<Integer> elementEntry = new SimpleConfigEntryImpl<>(configContainer, Integer.class)
				.apply(entryReaderWriter(new FailedIntReader()));
		CollectionConfigEntry<Integer, List<Integer>> entry = new CollectionConfigEntryImpl<>(
				configContainer,
				(Class<List<Integer>>) (Class<?>) List.class,
				ArrayList::new,
				elementEntry
		).apply(entryReaderWriter(collectionReaderWriter()));
		configContainer.attachTree(entry);
		configContainer.initialize();

		TweedReadResult<List<Integer>> result = entry.call(read(
				new HjsonReader(new HjsonLexer(new StringReader("[2, 13, 4]")))
		));

		assertThat(result.isFailed()).isTrue();
		assertThat(result.hasValue()).isFalse();
		assertThat(result.issues()).singleElement()
				.extracting(TweedReadIssue::exception)
				.extracting(Throwable::getMessage)
				.isEqualTo("Value failed");
	}

	private static class EvenIntReader implements TweedEntryReaderWriter<Integer, ConfigEntry<Integer>> {
		@Override
		public TweedReadResult<Integer> read(
				TweedDataReader reader,
				ConfigEntry<Integer> entry,
				TweedReadContext context
		) {
			int value;
			try {
				value = reader.readToken().readAsInt();
			} catch (TweedDataReadException e) {
				throw new IllegalStateException("Should not be called", e);
			}
			if (value % 2 == 0) {
				return TweedReadResult.ok(value);
			} else {
				return TweedReadResult.error(TweedReadIssue.error("Value is not even", context));
			}
		}

		@Override
		public void write(
				TweedDataVisitor writer,
				@Nullable Integer value,
				ConfigEntry<Integer> entry,
				TweedWriteContext context
		) throws TweedDataWriteException {
			throw new IllegalStateException("Should not be called");
		}
	}

	private static class FailedIntReader implements TweedEntryReaderWriter<Integer, ConfigEntry<Integer>> {
		@Override
		public TweedReadResult<Integer> read(
				TweedDataReader reader,
				ConfigEntry<Integer> entry,
				TweedReadContext context
		) {
			try {
				reader.readToken().readAsInt();
			} catch (TweedDataReadException e) {
				return TweedReadResult.failed(TweedReadIssue.error(e, context));
			}
			return TweedReadResult.failed(TweedReadIssue.error("Value failed", context));
		}

		@Override
		public void write(
				TweedDataVisitor writer,
				@Nullable Integer value,
				ConfigEntry<Integer> entry,
				TweedWriteContext context
		) throws TweedDataWriteException {
			throw new IllegalStateException("Should not be called");
		}
	}
}
