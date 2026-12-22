package de.siphalor.tweed5.defaultextensions.readfallback.impl;

import de.siphalor.tweed5.core.api.container.ConfigContainer;
import de.siphalor.tweed5.core.api.entry.ConfigEntry;
import de.siphalor.tweed5.core.api.middleware.Middleware;
import de.siphalor.tweed5.serde.extension.api.TweedEntryReader;
import de.siphalor.tweed5.serde.extension.api.extension.ReadWriteExtensionSetupContext;
import de.siphalor.tweed5.serde.extension.api.extension.ReadWriteRelatedExtension;
import de.siphalor.tweed5.defaultextensions.presets.api.PresetsExtension;
import de.siphalor.tweed5.defaultextensions.readfallback.api.ReadFallbackExtension;
import de.siphalor.tweed5.defaultextensions.validation.api.ValidationExtension;
import de.siphalor.tweed5.serde.extension.api.extension.ReaderMiddlewareContext;
import de.siphalor.tweed5.serde.extension.api.read.result.TweedReadResult;
import de.siphalor.tweed5.utils.api.NullableOptional;
import org.jspecify.annotations.NonNull;

import java.util.Collections;
import java.util.Set;

public class ReadFallbackExtensionImpl implements ReadFallbackExtension, ReadWriteRelatedExtension {
	private final ConfigContainer<?> configContainer;

	public ReadFallbackExtensionImpl(ConfigContainer<?> configContainer) {
		this.configContainer = configContainer;
	}

	@Override
	public void setupReadWriteExtension(ReadWriteExtensionSetupContext context) {
		PresetsExtension presetsExtension = configContainer.extension(PresetsExtension.class)
				.orElseThrow(() -> new IllegalStateException(getClass().getSimpleName()
						+ " requires " + ReadFallbackExtension.class.getSimpleName()));
		context.registerReaderMiddleware(new Middleware<TweedEntryReader<?, ?>, ReaderMiddlewareContext>() {
			@Override
			public String id() {
				return EXTENSION_ID;
			}

			@Override
			public Set<String> mustComeBefore() {
				return Collections.emptySet();
			}

			@Override
			public Set<String> mustComeAfter() {
				return Collections.singleton(ValidationExtension.EXTENSION_ID);
			}

			@Override
			public TweedEntryReader<?, ?> process(TweedEntryReader<?, ?> inner, ReaderMiddlewareContext context) {
				//noinspection unchecked
				TweedEntryReader<Object, ConfigEntry<Object>> castedInner =
						(TweedEntryReader<Object, @NonNull ConfigEntry<Object>>) inner;
				return (TweedEntryReader<Object, @NonNull ConfigEntry<Object>>) (reader, entry, readContext) ->
						castedInner.read(reader, entry, readContext).catchError(
								issues -> {
									NullableOptional<Object> fallback
											= presetsExtension.presetValue(entry, PresetsExtension.DEFAULT_PRESET_NAME);
									if (fallback.exists()) {
										return TweedReadResult.withIssues(fallback.value(), issues);
									} else {
										return TweedReadResult.error(issues);
									}
								},
								readContext
						);
			}
		});
	}
}
