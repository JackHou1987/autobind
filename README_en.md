# AutoBind

Lightweight Java runtime object conversion library: JavaBean-to-JavaBean, Bean-to-Map, generics, and common type conversions. No mapping interface, no compile-time plugin — works out of the box.

- Repository: <https://atomgit.com/jackhou1987/autobind> (main branch `master`)
- Java 8+ · Maven · [MIT](LICENSE)

## Features

- **Bean conversion**: same-name field mapping between any JavaBeans, multi-level nesting, `deepSeek` cross-level lookup
- **Bean ↔ Map**: for JSON, config, and dynamic data structures
- **Full generics**: `TypeReference` preserves generic info — `List<T>`, `Map<K,V>`, nested generics
- **Built-in converters**: numbers, strings, date family (`Date`/`LocalDate`/`LocalDateTime`/`LocalTime`/`SqlDate`), enums (name/ordinal/case-insensitive), arrays, collections (incl. Queue/Deque/concurrent Map), atomic types
- **Field annotations**: `@AutoBindField` for field name mapping, date/decimal format, precision rounding, defaults, EL validation, Base64/URL/HEX formatters
- **Excel integration**: `excelConvert` one-liner Excel-to-object-list
- **Safe conversion**: `safeConvert`/`deepConvert` return `Result<T>` — no exception on failure, carries error info
- **Extensible**: global registration and field-level custom Converter
- **High performance**: bytecode direct conversion paths enabled by default (bean→bean / map→bean / bean→map)

## Installation

Current version `1.0.0`; import from Maven Central once published. Build locally for now:

```bash
git clone https://atomgit.com/jackhou1987/autobind.git
cd autobind
mvn clean install -DskipTests
```

```xml
<!-- API module only (brings core + integrations transitively) -->
<dependency>
    <groupId>io.github.mjopen</groupId>
    <artifactId>autobind-api</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

```java
import cn.autobind.api.AutoBind;
import cn.autobind.core.TypeReference;

// Direct conversion: throws on failure
Target target = AutoBind.convert(source, Target.class);

// Safe conversion: returns Result, no exception on failure
Result<Target> result = AutoBind.safeConvert(source, Target.class);
if (result.success()) {
    Target t = result.instance();
} else {
    String errorMsg = result.resultMsg();
}

// Deep conversion: cross-level field lookup when target field missing
Result<Target> deep = AutoBind.deepConvert(source, Target.class);
```

### Bean ↔ Map

```java
Map<String, Object> map = AutoBind.beanToMap(source);
Target target = AutoBind.mapToBean(map, Target.class);
```

### Collections, Arrays, and Primitives

```java
// Generic list conversion
List<Target> targets = AutoBind.convertToList(sourceList, new TypeReference<List<Target>>() {});

// Array conversion
Target[] typed = AutoBind.convertToArray(sourceArray, new TypeReference<Target[]>() {});

// Primitive convenience methods (throw on failure by default)
Long id = AutoBind.convertToLong(value);
BigDecimal money = AutoBind.convertToBigDecimal(value);
Date date = AutoBind.convertToDate("2026-05-15 12:34:56");   // also 14-digit compact format
StatusEnum status = AutoBind.convertToEnum("SUCCESS", StatusEnum.class);
```

### Generic Conversion

```java
List<Map<String, List<String>>> deep = AutoBind.convert(source,
        new TypeReference<List<Map<String, List<String>>>() {});
```

## Configuration

```java
// Facade entry: no need to import internal config classes
Target target = AutoBind.convert(source, Target.class, AutoBind.config().withScale(2));

// Fluent builder (full config parity with ResolveConfig)
Target target = AutoBind.create()
        .dateFormat("yyyy-MM-dd")
        .scale(2)
        .roundingMode(RoundingMode.HALF_UP)
        .convert(source, Target.class);
```

Common settings (`with*` fluent methods):

| Setting | Description |
|---------|-------------|
| `withFailFast()` | Throw on failure (default off, returns error Result) |
| `withDeepSeek()` | Nested depth lookup |
| `withScale(int)` / `withRoundingMode(...)` | Numeric precision and rounding |
| `withDateFormat(...)` / `withDecimalFormat(...)` | Date / decimal format |
| `withDefaultValue(...)` / `withCharset(...)` | Default value / charset |
| `withCustomConverter(...)` / `withFormatter(...)` / `withValidator(...)` | Custom converter / formatter / validator |

## Field Annotation `@AutoBindField`

Works on both source and target fields:

```java
public class Target {
    @AutoBindField(fieldName = "firstName")     // field name mapping
    private String fullName;

    @AutoBindField(dateFormat = "yyyy-MM-dd")   // date format
    private Date birthday;

    @AutoBindField(scale = 2, roundingMode = RoundingMode.HALF_UP)
    private BigDecimal amount;

    @AutoBindField(condition = "userAge >= 18", defaultValue = "minor")  // EL validation + default
    private String ageGroup;

    @AutoBindField(formatter = Formatter.HEX)   // formatter
    private String hexStr;
}
```

Supported attributes: `fieldName`, `condition`/`errorMsg` (EL validation), `scale`/`roundingMode`, `dateFormat`, `decimalFormat`, `defaultValue`, `ignore`, `customConverter`, `formatter`, `charset`, `deepSeek`.

Priority: `@AutoBindField` field annotation > global config > built-in defaults.

## Custom Converters

```java
// Global registration (Converter is a functional interface)
AutoBind.registerConverter(MoneySource.class, MoneyTarget.class, source -> {
    MoneyTarget target = new MoneyTarget();
    target.setYuan(BigDecimal.valueOf(source.getCents(), 2));
    return target;
});

// Field-level: @AutoBindField(customConverter = MyFieldConverter.class)
```

## Advanced Features

```java
// Conditional conversion
Result<Target> r = AutoBind.when(source1.getAge() > 30)
        .from(source1).to(Target.class)
        .otherwise(source2, Target.class);

// Batch conversion: one input to multiple targets
Result<Map<String, Object>> batch = AutoBind.batch()
        .from(source).to("vo", TargetVO.class).to("dto", TargetDTO.class)
        .execute();

// Async conversion
Result<CompletableFuture<Target>> future = AutoBind.convertAsync(source, Target.class);
```

### Excel Conversion

```java
List<User> users = AutoBind.excelConvert("/path/to/users.xlsx", new TypeReference<List<User>>() {});

public class User {
    @AutoBindExcelField(excelName = "Name")
    private String name;

    @AutoBindExcelField(excelName = "Amount", scale = 2, decimalFormat = "#,###.00")
    private BigDecimal amount;
}
```

## Performance

JMH throughput benchmarks (3 threads):

| Direction | AutoBind | fastjson2 reference |
|-----------|---------|-------------------|
| bean→bean | ~1050 ops/ms | ~1300 ops/ms |
| map→bean | ~1250 ops/ms | ~1500-2100 ops/ms |
| bean→map | **~7800 ops/ms** | ~2100 ops/ms |

bean→map allocation: 576 B/op (fastjson2 1256 B/op). Benchmark code in `autobind-example` module, reproducible.

## Modules

| Module | Description |
|--------|-------------|
| `autobind-api` | Public API: `AutoBind` facade, Builder, batch/conditional conversion |
| `autobind-core` | Core: type system, converters, config, BeanMapper, validation |
| `autobind-integrations` | Excel integration (Apache POI) |
| `autobind-example` | Examples and JMH benchmarks (test cases live in api/core modules) |

## Build & Test

```bash
mvn clean install -DskipTests   # Build and install
mvn test                        # Full test suite (279 cases)
```

## Contributing

1. Fork the repository
2. `git checkout -b feature/your-feature master`
3. Submit changes and open a PR to `master`

See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines.

## License

[MIT](LICENSE) · Copyright © 2026 侯青青