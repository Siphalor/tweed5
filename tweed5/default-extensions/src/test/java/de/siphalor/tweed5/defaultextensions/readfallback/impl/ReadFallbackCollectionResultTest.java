package de.siphalor.tweed5.defaultextensions.readfallback.impl;

import de.siphalor.tweed5.core.api.entry.CollectionConfigEntry;
import de.siphalor.tweed5.core.api.entry.ConfigEntry;
import de.siphalor.tweed5.core.impl.DefaultConfigContainer;
import de.siphalor.tweed5.core.impl.entry.CollectionConfigEntryImpl;
import de.siphalor.tweed5.core.impl.entry.SimpleConfigEntryImpl;
import de.siphalor.tweed5.defaultextensions.presets.api.PresetsExtension;
import de.siphalor.tweed5.defaultextensions.readfallback.api.ReadFallbackExtension;
import de.siphalor.tweed5.serde.extension.api.ReadWriteExtension;
import de.siphalor.tweed5.serde.extension.api.TweedReadContext;
import de.siphalor.tweed5.serde.extension.api.TweedWriteContext;
import de.siphalor.tweed5.serde.extension.api.read.result.TweedReadIssue;
import de.siphalor.tweed5.serde.extension.api.read.result.TweedReadResult;
import de.siphalor.tweed5.serde.extension.api.readwrite.TweedEntryReaderWriter;
import de.siphalor.tweed5.serde.hjson.HjsonLexer;
import de.siphalor.tweed5.serde.hjson.HjsonReader;
import de.siphalor.tweed5.serde_api.api.TweedDataReadException;
import de.siphalor.tweed5.serde_api.api.TweedDataReader;
import de.siphalor.tweed5.serde_api.api.TweedDataVisitor;
import de.siphalor.tweed5.serde_api.api.TweedDataWriteException;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import static de.siphalor.tweed5.serde.extension.api.ReadWriteExtension.entryReaderWriter;
import static de.siphalor.tweed5.serde.extension.api.ReadWriteExtension.read;
import static de.siphalor.tweed5.serde.extension.api.readwrite.TweedEntryReaderWriters.collectionReaderWriter;
import static org.assertj.core.api.Assertions.assertThat;

@NullMarked
class ReadFallbackCollectionResultTest {
	@Test
	void omitsErrorElementAndKeepsItsIssues() {
		var entry = collectionEntry(false);

		TweedReadResult<List<Integer>> result = entry.call(read(
				new HjsonReader(new HjsonLexer(new StringReader("[13]")))
		));

		assertThat(result.hasValue()).isTrue();
		assertThat(result.value()).isEmpty();
		assertThat(result.isError()).isFalse();
		assertThat(result.isFailed()).isFalse();
		assertThat(result.issues()).singleElement()
				.extracting(issue -> issue.exception().getMessage())
				.isEqualTo("Invalid element");
	}

	@Test
	void propagatesFailedElement() {
		var entry = collectionEntry(true);

		TweedReadResult<List<Integer>> result = entry.call(read(
				new HjsonReader(new HjsonLexer(new StringReader("[13]")))
		));

		assertThat(result.hasValue()).isFalse();
		assertThat(result.isFailed()).isTrue();
		assertThat(result.issues()).singleElement()
				.extracting(issue -> issue.exception().getMessage())
				.isEqualTo("Element read failed");
	}

	@SuppressWarnings("unchecked")
	private static CollectionConfigEntry<Integer, List<Integer>> collectionEntry(boolean failElement) {
		DefaultConfigContainer<List<Integer>> configContainer = new DefaultConfigContainer<>();
		configContainer.registerExtension(ReadWriteExtension.class);
		configContainer.registerExtension(PresetsExtension.class);
		configContainer.registerExtension(ReadFallbackExtension.DEFAULT);
		configContainer.finishExtensionSetup();

		ConfigEntry<Integer> elementEntry = new SimpleConfigEntryImpl<>(configContainer, Integer.class)
				.apply(entryReaderWriter(new InvalidIntReader(failElement)));
		CollectionConfigEntry<Integer, List<Integer>> entry = new CollectionConfigEntryImpl<>(
				configContainer,
				(Class<List<Integer>>) (Class<?>) List.class,
				ArrayList::new,
				elementEntry
		).apply(entryReaderWriter(collectionReaderWriter()));
		configContainer.attachTree(entry);
		configContainer.initialize();
		return entry;
	}

	private static class InvalidIntReader implements TweedEntryReaderWriter<Integer, ConfigEntry<Integer>> {
		private final boolean fail;

		private InvalidIntReader(boolean fail) {
			this.fail = fail;
		}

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
			if (fail) {
				return TweedReadResult.failed(TweedReadIssue.error("Element read failed", context));
			}
			return TweedReadResult.error(TweedReadIssue.error("Invalid element", context));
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
