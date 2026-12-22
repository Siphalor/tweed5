package de.siphalor.tweed5.weaver.pojoext.presets.api;

import ch.qos.logback.classic.Level;
import de.siphalor.tweed5.core.api.container.ConfigContainer;
import de.siphalor.tweed5.core.api.entry.CompoundConfigEntry;
import de.siphalor.tweed5.core.api.entry.ConfigEntry;
import de.siphalor.tweed5.defaultextensions.presets.api.PresetsExtension;
import de.siphalor.tweed5.testutils.generic.log.LogCaptureJunitExtension;
import de.siphalor.tweed5.testutils.generic.log.LogsCaptor;
import de.siphalor.tweed5.utils.api.NullableOptional;
import de.siphalor.tweed5.weaver.pojo.api.TweedPojoWeaver;
import de.siphalor.tweed5.weaver.pojo.api.annotation.*;
import de.siphalor.tweed5.weaver.pojo.impl.weaving.TweedPojoWeaverImpl;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static de.siphalor.tweed5.defaultextensions.presets.api.PresetsExtension.presetValue;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.type;

@ExtendWith(LogCaptureJunitExtension.class)
class PresetsWeavingProcessorTest {

	@Test
	@SuppressWarnings("rawtypes")
	void test(LogsCaptor<TweedPojoWeaverImpl> logsCaptor) {
		ConfigContainer<Config> configContainer = TweedPojoWeaver.forClass(Config.class).weave();
		configContainer.initialize();
		PresetsExtension presetsExtension = configContainer.extension(PresetsExtension.class).orElseThrow();

		Config defaultPreset =
				presetsExtension.presetValue(configContainer.rootEntry(), PresetsExtension.DEFAULT_PRESET_NAME).value();
		Config presetA = presetsExtension.presetValue(configContainer.rootEntry(), "a").value();
		Config presetB = presetsExtension.presetValue(configContainer.rootEntry(), "b").value();
		NullableOptional<Config> unknownPreset = presetsExtension.presetValue(configContainer.rootEntry(), "special");

		assertThat(defaultPreset).isEqualTo(new Config());
		assertThat(presetA).isSameAs(Config.PRESET_A);
		assertThat(presetB).isSameAs(Config.PRESET_B);
		assertThat(unknownPreset).isEqualTo(NullableOptional.empty());

		//noinspection rawtypes,unchecked
		assertThat(configContainer.rootEntry()).asInstanceOf(type(CompoundConfigEntry.class)).satisfies(
				compound -> assertThat(compound.subEntries().get("subConfig"))
								.asInstanceOf(type((Class<ConfigEntry<SubConfig>>)(Class) ConfigEntry.class))
										.satisfies(
										entry -> assertThat(entry.call(presetValue(PresetsExtension.DEFAULT_PRESET_NAME)).value())
											.isEqualTo(new SubConfig("DEFAULT")),
										entry -> assertThat(entry.call(presetValue("a")).value())
											.isEqualTo(new SubConfig("AAA")),
										entry -> assertThat(entry.call(presetValue("b")).value())
											.isEqualTo(new SubConfig("BBB")),
								entry -> assertThat(entry.call(presetValue("special")).value())
										.isEqualTo(SubConfig.SPECIAL_PRESET),
								entry -> assertThat(entry.call(presetValue("null")))
										.as("should handle null preset values")
										.isEqualTo(NullableOptional.of(null)),
								entry -> assertThat(entry.call(presetValue("unknown")))
										.as("should handle absent presets")
										.isEqualTo(NullableOptional.empty())
						)
		);
		assertThat(logsCaptor.getLogsForLevel(Level.ERROR)).isEmpty();
	}

	@PojoWeaving
	@TweedExtension(PresetsExtension.class)
	@PojoWeavingExtension(DefaultPresetWeavingProcessor.class)
	@PojoWeavingExtension(PresetsWeavingProcessor.class)
	@DefaultWeavingExtensions
	@CompoundWeaving
	@NoArgsConstructor
	@AllArgsConstructor
	@EqualsAndHashCode
	@ToString
	public static class Config {
		@Preset("a")
		public static final Config PRESET_A = new Config("a", 1, true, new SubConfig("AAA"));
		@Preset("b")
		public static final Config PRESET_B = new Config("b", 2, false, new SubConfig("BBB"));

		public String string = "default";
		public int integer = 1234;
		public boolean bool;
		public SubConfig subConfig = new SubConfig("DEFAULT");

	}

	@CompoundWeaving
	@NoArgsConstructor
	@AllArgsConstructor
	@EqualsAndHashCode
	@ToString
	public static class SubConfig {
		@Preset("special")
		public static final SubConfig SPECIAL_PRESET = new SubConfig("SPECIAL");
		@Preset("null")
		public static final SubConfig NULL_PRESET = null;
		public String value;
	}
}
