# AutoBind

AutoBind is a lightweight Java object conversion library focused on JavaBean-to-JavaBean, JavaBean-to-Map, and common type conversions. It supports complex nested objects, full generic type resolution, field-level annotation configuration, custom converter extensions, and provides high-performance conversion via bytecode generation (ByteBuddy + ASM).

- Repository: <https://atomgit.com/jackhou1987/autobind> (main branch: `master`)
- Java: 8+
- Build: Maven (multi-module)
- License: [MIT](LICENSE)

## Features

1. **JavaBean conversion**: field-mapping conversion between any JavaBeans with automatic same-name matching
2. **Bean ↔ Map conversion**: `beanToMap` / `mapToBean` for JSON, config, and dynamic data structures
3. **Nested object conversion**: recursive conversion with `deepSeek` mode for cross-level field lookup
4. **Full generic support**: `TypeReference` + Spring `ResolvableType` for `List<T>`, `Map<K,V>`, and nested generics
5. **Rich built-in converters**: numbers, strings, dates (`Date`/`LocalDate`/`LocalDateTime`/`LocalTime`/`SqlDate`), enums, arrays, collections, atomic types
6. **Field-level configuration**: `@AutoBindField` for field name mapping, date/decimal format, precision rounding, defaults, EL validation, Base64/URL/hex formatters
7. **Excel integration**: `@AutoBindExcelField` + `excelConvert` for one-line Excel-to-object-list conversion
8. **Extensible converters**: global registration and field-level custom Converter with clear priority
9. **High performance**: bytecode generation (ByteBuddy + ASM) enabled by default for direct conversion paths
10. **Safe conversion**: `safeConvert` / `deepConvert` return `Result<T>` without throwing on failure

## When to Use AutoBind

| Scenario | Recommendation | Reason |
|---------|---------------|--------|
| Compile-time known types, max performance, IDE support | **MapStruct** | Compile-time generation ≈ hand-written, ~1000+ ops/ms |
| Runtime dynamic types (post-JSON deserialization, multi-datasource) | **AutoBind** | No mapping interface needed, broad type coverage out of the box |
| Global config + field annotation merge semantics | **AutoBind** | `ResolveConfig` merge (unconditional override) + `@AutoBindField` |
| Simple bean↔bean, zero config, quick start | **Hutool BeanUtil** | One-liner, but slowest (pure reflection) |
| Excel import/export | **AutoBind** | `@AutoBindExcelField` + `excelConvert` one-liner |

**AutoBind's key differentiators**:
- Runtime type coverage is extremely broad (MapStruct requires a mapping interface per type pair; AutoBind works out of the box for dates/generics/collections/enums/atomic types)
- Flexible config merge semantics (global config + field annotations, runtime-mutable)
- Date codec performance (hand-written parse/format for common patterns, 3-5× faster than raw SDF/DateTimeFormatter)
- Zero compile-time dependencies (no annotation processor / code generation plugin needed)

## Quick Start

### Maven Dependency

Current version is `1.0-SNAPSHOT` (not yet published to Central). Build locally first:

```bash
git clone https://atomgit.com/jackhou1987/autobind.git
cd autobind
mvn clean install -DskipTests
```

Then use in your project:

```xml
<!-- API module only (brings core + integrations transitively) -->
<dependency>
    <groupId>cn.autobind</groupId>
    <artifactId>autobind-api</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

Or core only (no Excel integration):

```xml
<dependency>
    <groupId>cn.autobind</groupId>
    <artifactId>autobind-core</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### Basic Usage

```java
import cn.autobind.api.AutoBind;
import cn.autobind.core.TypeReference;

// Direct conversion: returns target, throws on failure
Target target = AutoBind.convert(source, Target.class);

// Safe conversion: returns Result<T>, no exception on failure
Result<Target> result = AutoBind.safeConvert(source, Target.class);
if (result.success()) {
    Target target = result.instance();
} else {
    String errorMsg = result.resultMsg();
}

// Deep conversion: deepSeek + failFast
Result<Target> deep = AutoBind.deepConvert(source, Target.class);
```

### Bean ↔ Map

```java
Map<String, Object> map = AutoBind.beanToMap(source);
Target target = AutoBind.mapToBean(map, Target.class);

// With config
Target target = AutoBind.mapToBean(map, Target.class, config);
Map<String, Object> map = AutoBind.beanToMap(source, config);
```

### Collections, Arrays, and Primitives

```java
List<Object> list = AutoBind.convertToList(sourceList);
List<Target> targets = AutoBind.convertToList(sourceList, new TypeReference<List<Target>>() {});
Object[] array = AutoBind.convertToArray(sourceArray);
Target[] typed = AutoBind.convertToArray(sourceArray, new TypeReference<Target[]>() {});

Long id = AutoBind.convertToLong(value);
Integer count = AutoBind.convertToInteger(value);
Date date = AutoBind.convertToDate(value);
LocalDateTime dateTime = AutoBind.convertToLocalDateTime(value);
```

### Generic Conversion

```java
TargetWithGeneric<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>> target =
        AutoBind.convert(genericSource, new TypeReference<TargetWithGeneric<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>>() {});
```

## Field-Level Configuration: `@AutoBindField`

Annotations work on both source and target fields:

```java
import cn.autobind.core.AutoBindField;
import cn.autobind.core.AutoBindField.Formatter;
import java.math.RoundingMode;

public class TargetWithAnnotation {

    @AutoBindField(fieldName = "firstName")
    private String fullName;

    @AutoBindField(condition = "userAge >= 18", defaultValue = "minor")
    private String ageGroup;

    @AutoBindField(dateFormat = "yyyy-MM-dd")
    private String date2;

    @AutoBindField(scale = 2, roundingMode = RoundingMode.HALF_UP)
    private BigDecimal money1;

    @AutoBindField(decimalFormat = "#,###.00")
    private String money3;

    @AutoBindField(formatter = Formatter.HEX)
    private String hexStr;

    @AutoBindField(formatter = Formatter.BASE64_ENCODE)
    private String base64Str;
}
```

| Attribute | Type | Description |
|---------|------|-------------|
| `fieldName` | String | Source field name mapping |
| `condition` | String | EL expression validation |
| `errorMsg` | String | Validation failure message |
| `scale` | int | Decimal places |
| `roundingMode` | RoundingMode | Rounding mode, default `HALF_UP` |
| `dateFormat` | String | Date format, default `yyyy-MM-dd HH:mm:ss` |
| `decimalFormat` | String | DecimalFormat pattern |
| `ignore` | boolean | Skip this field |
| `defaultValue` | String | Default value |
| `customConverter` | Class | Field-level custom converter (highest priority) |
| `formatter` | Formatter | Formatter enum (see below) |
| `charset` | String | Charset, default `UTF-8` |
| `deepSeek` | boolean | Nested lookup when field not found at current level |

`Formatter` values: `NONE` (default), `BASE64_DECODE`, `BASE64_DECODE_URL`, `BASE64_ENCODE`, `BASE64_ENCODE_URL`, `BASE64_ENCODE_MIME`, `BASE64_DECODE_MIME`, `URL_ENCODE`, `URL_DECODE`, `CURRENCY_FORMAT`, `PLAIN_STRING`, `BINARY`, `HEX`, `OCT`, `ABSOLUTE_PATH`, `NATIVE_BUFFER`.

## Global Configuration: `ResolveConfig`

```java
import cn.autobind.core.config.ResolveConfigs;

ResolveConfig config = ResolveConfigs.defaultConfig();
config.enableFailFast();
config.enableDeepSeek();

// Or use the fluent builder
Target target = AutoBind.create()
        .dateFormat("yyyy-MM-dd")
        .scale(2)
        .roundingMode(RoundingMode.HALF_UP)
        .deepSeek(true)
        .customConverter(MyConverter.class)
        .convert(source, Target.class);
```

| Setting | Description |
|---------|-------------|
| `failFast` / `enableFailFast()` | Throw on conversion failure instead of returning error Result |
| `deepSeek` / `enableDeepSeek()` | Nested lookup when target field is missing |
| `scale` / `setScale(int)` | Numeric precision |
| `roundingMode` / `setRoundingMode(...)` | Rounding mode |
| `dateFormat` / `setDateFormat(...)` | Date format |
| `decimalFormat` / `setDecimalFormat(...)` | Decimal format |
| `defaultValue` / `setDefaultValue(...)` | Default value |
| `charset` / `setCharset(...)` | Charset |
| `customConverter` / `setCustomConverter(...)` | Custom converter class (overrides built-in) |
| `formatter` / `setFormatter(...)` | Global formatter |
| `validator` / `setValidator(...)` | Validator |
| `validationEnable` / `enableValidation()` / `disableValidation()` | EL validation toggle |

**Merge semantics**: `@AutoBindField` field config uses **unconditional override** — if a field has an AutoBind annotation, ALL format attributes take the annotation value (even defaults override global config). Fields without annotations use global config values. See `ResolveConfigs.create` javadoc for details.

## Custom Converters

```java
import cn.autobind.api.AutoBind;
import cn.autobind.core.converter.Converter;

// Global registration
AutoBind.registerConverter(Source.class, Target.class, source -> {
    Target target = new Target();
    target.setName(source.getName().toUpperCase());
    return target;
});
```

Converter priority (high → low):
1. `ResolveConfig.customConverter` (global config)
2. `@AutoBindField#customConverter` (field-level)
3. SPI-registered converters (`ConverterProvider`)
4. Built-in converters (`ResolvableConverter` hierarchy)

## Performance

Benchmarks (3 threads, JMH 5×3s, `autobind-example` module):

| Direction | AutoBind | fastjson2 reference |
|-----------|---------|-------------------|
| bean→bean | ~372 ops/ms | ~350-420 ops/ms |
| map→bean | ~276 ops/ms | ~600-620 ops/ms |
| bean→map | ~266 ops/ms | ~605-620 ops/ms |

AutoBind enables bytecode generation by default: for bean→bean conversions meeting preconditions, straight-line bytecode is generated (direct target construction → getter read → format render → converter convert → setter write), bypassing intermediate Map and reflection overhead.

```bash
cd autobind-example
mvn clean install -DskipTests
java -cp "target/classes:$(cat target/cp.txt)" cn.autobind.example.AutoBindTestBenchmark
```

## Project Structure

```
autobind/
├── autobind-api/           # API: AutoBind facade, Builder, batch/conditional conversion
├── autobind-core/          # Core: type system, converters, config, BeanMapper, bytecode generation, validation
├── autobind-integrations/  # Integrations: Excel reading (POI)
├── autobind-example/       # Examples & tests: conversion cases, JMH benchmarks
├── pom.xml                 # Parent POM
├── CHANGELOG.md             # Changelog
└── LICENSE                 # MIT
```

## Build & Test

```bash
mvn clean install -DskipTests   # Build and install to local repo
mvn test                         # Run all tests (cases in autobind-example)
mvn clean install -pl autobind-core -am  # Build single module
```

## Tech Stack

| Dependency | Version | Purpose |
|------------|---------|---------|
| Java | 8+ | Runtime |
| ByteBuddy | 1.14.19 | Bytecode generation (embedded ASM) |
| ASM | 9.6 | Bytecode manipulation |
| Spring Framework | 5.3.23 | `ResolvableType` generic resolution |
| fastjson | 2.0.64 | JSON serialization helper |
| Apache POI | 5.2.5 | Excel reading (integrations) |
| Guava | 33.3.1-jre | Utilities |
| Hutool | 5.8.16 | Utilities |
| JMH | 1.37 | Benchmarks |

## Contributing

1. Fork the repository (<https://atomgit.com/jackhou1987/autobind>)
2. Create a feature branch: `git checkout -b feature/your-feature master`
3. Submit changes and open a Pull Request to `master`

See [CONTRIBUTING.md](CONTRIBUTING.md) for detailed guidelines.

## License

This project is licensed under the [MIT License](LICENSE). Copyright © 2026 Hou Qingqing.