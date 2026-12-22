# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- `utils`: Add `NullableOptional` to distinguish absent values from present `null` values.

### Changed

- **Breaking**@`default-extensions`: Change `PresetsExtension#presetValue` to return `NullableOptional`, distinguishing
  missing presets from presets explicitly set to `null`.
- **Breaking**@`serde-extension`: Skip over non-fatal elements when reading collections. Issues are accumulated.

### Fixed

- `default-extensions`: Apply read and validation fallbacks only when the requested preset exists.
- `weaver-pojo-presets-extension`: Improvements to handling of `null` presets.

## [0.9.1] - 2026-11-22

### Added

- `weaver-pojo-serde-ext`: Allow declaring `@EntryReadWriteConfig` on type use.

### Fixed

- `serde-extension`: Fix empty collections not being read correctly by `CollectionReaderWriter`.

## [0.9.0] - 2026-05-24

### Added

- **Breaking**@`core`: Added `getEntry` method to `AddressableStructuredConfigEntry`
  that allows to get a subentry by its data key.
- `serde-extension`: Introduce a more generic `ReaderWriter` for `MutableStructuredConfigEntry`s.
- `weaver-pojo`: Make maps with string keys into their own weavable entry type.
- `weaver-pojo-serde-ext`: Such string map entries get serde using the `MutableStructuredConfigEntry` interface.

### Changed

- `minecraft-fabric-helper`: Add value paths to error log message.
- `serde-extension`, `default-extensions`: Integrate path tracking into `ReadWriteExtension`, deprecate the existing
  `PatherExtension`
- `serde-extension`: Expose entry and value path in `TweedReadIssue` and the message of `TweedEntryWriteException`.

### Fixed

- `core`: Fixed return type of `MutableStructuredConfigEntry#apply` to correctly be itself.
- `minecraft-fabric-helper`: Fixed missing new line in error log message.
- `type-utls`: Fixed missing `@Nullable` annotation on `ActualType#getAnnotation`.
- `weaver-pojo`: Fixed `StringMapPojoWeaver` weaving entries without `@StringMapWeaving` annotation.

## [0.8.1] - 2026-04-26

### Fixed
- `serde-api`: Fix before value write hooks for native value visits
- `default-extensions`: Fix native values not being delegated correctly in `PathTrackingDataVisitor`

## [0.8.0] - 2026-04-20

### Added
- `networking`: Added module for Minecraft networking.
- `coat-bridge`: Added experimental text mapper based on Tweed Serde.

### Changed
- **Breaking**: Added a context type and method paramter to all `Middleware`s.
- **Breaking**@`core`: Refactored type hierarchy and methods of `StructuredConfigEntry`.
- **Breaking**@`core`: Refactored the interface of `ConfigEntryValueVisitor` concerning structured entries.
- **Breaking**@`serde-*`: Repackaged all classes to bear `tweed5.serde` instead of `tweed5.data` in their packages.
- **Breaking**@`serde-extension`: Changed data reading and error handling to use a result class instead of exceptions.  
  The result class also allows returning an empty result for better differentiation from `null` values.
- **Breaking**@`serde-extension`: Removed `ReadWriteExtension#readerChain` and `ReadWriteExtension#writerChain`.  
  Instead, the newly introduced `readSubEntry` and `writeSubEntry` methods are provided on the respective contexts.
- `weaver-pojo-serde-extension`: Slightly changed the `SerdePojoReaderWriterSpec`
  to be more closely aligned with Java's identifier rules.
- `attributes-extension`: The `AttributesReadWriteFilterExtension` now correctly skips non-matching compound entries
  instead of returning `null` for them.
- `serde-hjson`: `inlineCommentType` on `HjsonWriter.Options` now correctly works builder-style.

## [0.7.2] - 2026-03-29

### Changed
- `minecraft`: Added support for Minecraft 26.1.
  This includes some required changes in the build process. So this release is published for all versions of Minecraft.

## [0.7.1] - 2026-02-08

### Changed
- Relicensed to MPL-2.0.

## [0.7.0] - 2025-12-19

### Changed
- **Breaking**: Inverted the order in which middlewares are applied.

### Fixed
- `default-extensions`: Fixed `ReadFallbackExtension` being applied too late.

## [0.6.0] - 2025-12-14

### Added
- `weaver-pojo`: Added an interface `TweedPojoWeaver` as the official way to weave POJOs.

### Fixed
- `construct`: Add error context to certain exceptions arising in `TweedConstructFactory`.

### Changed
- `weaver-pojo`: Renamed and refactored the internal weaver classes (especially `TweedPojoWeaverBootstrapper`).
