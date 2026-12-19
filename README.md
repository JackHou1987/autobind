# AutoBind

AutoBind 是一个轻量级 Java 对象转换工具库，专注于解决 JavaBean 之间、JavaBean 与 Map 之间以及各类常见类型之间的转换问题。支持复杂嵌套对象、完整泛型类型解析、字段级注解配置、自定义转换器扩展，并基于字节码生成技术（ByteBuddy + ASM）提供高性能转换能力。

- 仓库地址：<https://atomgit.com/jackhou1987/autobind>（主分支：`master`）
- 运行环境：Java 8+
- 构建工具：Maven（多模块工程）
- 开源协议：[MIT](LICENSE)

## 功能特性

1. **JavaBean 互转**：支持任意 JavaBean 之间的字段映射转换，自动匹配同名字段
2. **Bean ↔ Map 互转**：`beanToMap` / `mapToBean`，适配 JSON、配置、动态数据结构等场景
3. **复杂嵌套转换**：支持多层嵌套对象递归转换，`deepSeek` 模式可跨层查找字段
4. **完整泛型支持**：基于 `TypeReference` 与 Spring `ResolvableType`，支持 `List<T>`、`Map<K, V>` 及嵌套泛型类型的转换
5. **丰富的内置转换器 + assignable 路由**：数值、字符串、日期（`Date` / `LocalDate` / `LocalDateTime` / `LocalTime` / `SqlDate`）、枚举（名称/序号/忽略大小写/默认值兜底）、数组、集合（含 `Queue` / `Deque` / 并发与遗留 Map 族 13 类目标类型）、原子类型等；未精确注册的类型按最具体 assignable 键回溯路由
6. **字段级配置**：`@AutoBindField` 注解支持字段名映射、日期/小数格式、精度舍入、默认值、EL 表达式校验、Base64/URL/十六进制等格式化器
7. **Excel 集成**：`@AutoBindExcelField` + `excelConvert`，一行代码将 Excel 文件转换为对象列表
8. **可扩展转换器**：支持全局注册与字段级自定义 Converter，SPI 扩展支持 source 侧 assignable 匹配（注册声明类型、运行时子类自动命中），优先级清晰
9. **高性能**：基于字节码生成技术（ByteBuddy + ASM）默认启用三条直接转换路径（bean→bean / map→bean / bean→map），全局配置格式化语义（dateFormat/scale/decimalFormat）在直线路径下同样生效，无需额外配置
10. **安全转换**：`safeConvert` / `deepConvert` 返回 `Result<T>`，转换失败不抛异常，携带错误信息

## 工程架构


| 模块 | 说明 |
|------|------|
| **autobind-core** | 核心模块：类型系统（`TypeInfo` / `Types`）、转换器体系（`ResolvableConverter` / `Converter`）、配置（`ResolveConfig`）、BeanMapper、字节码生成、校验器 |
| **autobind-api** | 对外 API 模块：`AutoBind` 静态门面、`AutoBindBuilder` 流式构建器、`BatchBuilder` 批量转换、`ConditionBuilder` 条件转换 |
| **autobind-integrations** | 集成模块：Excel 读取与转换（`ExcelReader`、`@AutoBindExcelField`） |
| **autobind-example** | 示例与测试模块：各类转换场景的用例、JMH 基准测试 |

模块依赖关系：`autobind-example` → `autobind-api` → (`autobind-core` + `autobind-integrations`) → `autobind-core`

## 选型：AutoBind vs 同类框架

| 场景 | 推荐 | 理由 |
|------|------|------|
| 编译期已知类型、极致性能、IDE 支持 | **MapStruct** | 编译期生成接近手写代码，~1000+ ops/ms |
| 运行时动态类型（JSON 反序列化后转换、多数据源适配） | **AutoBind** | 无需映射接口，开箱覆盖日期族/泛型/集合/枚举/原子类型 |
| 全局配置 + 字段注解混合语义 | **AutoBind** | `ResolveConfig` 合并语义（无条件覆盖）+ `@AutoBindField` 字段级配置 |
| 简单 bean↔bean、零配置、快速上手 | **Hutool BeanUtil** | 一行代码，但性能最慢（纯反射） |
| 复杂约定映射、运行时反射 | **ModelMapper** | 约定优于配置，但泛型/日期支持弱 |
| Excel 导入导出 | **AutoBind** | `@AutoBindExcelField` + `excelConvert` 一行代码 |

**AutoBind 的核心差异化**：
- 运行时类型覆盖极广（MapStruct 需为每对类型写映射接口；AutoBind 开箱即用）
- 配置合并语义灵活（全局配置 + 字段注解，运行时可变）
- 日期 codec 性能（手写解析/格式化，比 SDF/DateTimeFormatter 直接调用快 3-5×）
- 运行时转换性能（bean→map 直线字节码反超 fastjson2；bean→bean/map→bean 接近 fastjson2 同环境水平）
- 零编译期依赖（不需要注解处理器/代码生成插件）

## 快速开始

### Maven 依赖

当前版本为 `1.0-SNAPSHOT`，尚未发布到中央仓库，需先本地构建安装：

```bash
git clone https://atomgit.com/jackhou1987/autobind.git
cd autobind
mvn clean install -DskipTests
```

然后在项目中使用：

```xml
<!-- 仅需 API 模块（会自动携带 core 与 integrations） -->
<dependency>
    <groupId>cn.autobind</groupId>
    <artifactId>autobind-api</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

如只需核心转换能力、不关心 Excel 集成，也可单独引入：

```xml
<dependency>
    <groupId>cn.autobind</groupId>
    <artifactId>autobind-core</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### 基本使用

```java
import cn.autobind.api.AutoBind;
import cn.autobind.core.TypeReference;

// 简单对象转换：convert 直接返回目标对象，转换失败抛异常
Target target = AutoBind.convert(source, Target.class);

// 安全转换：返回 Result<T>，失败不抛异常
Result<Target> result = AutoBind.safeConvert(source, Target.class);
if (result.success()) {
    Target target = result.instance();
} else {
    String errorMsg = result.resultMsg();
}

// 深度转换：开启 deepSeek（目标字段找不到时继续向嵌套对象中查找）+ failFast
Result<Target> deep = AutoBind.deepConvert(source, Target.class);
```

### Bean 与 Map 互转

```java
// Bean → Map
Map<String, Object> map = AutoBind.beanToMap(source);

// Map → Bean
Target target = AutoBind.mapToBean(map, Target.class);

// 带配置的 Map 转换
Target target = AutoBind.mapToBean(map, Target.class, config);
Map<String, Object> map = AutoBind.beanToMap(source, config);
```

### 集合、数组与基础类型转换

```java
// 转换为列表（无泛型信息时元素类型为 Object）
List<Object> list = AutoBind.convertToList(sourceList);

// 带泛型的列表转换
List<Target> targets = AutoBind.convertToList(sourceList, new TypeReference<List<Target>>() {});

// 数组转换
Object[] array = AutoBind.convertToArray(sourceArray);
Target[] typed = AutoBind.convertToArray(sourceArray, new TypeReference<Target[]>() {});

// 基础类型便捷方法（均默认开启 failFast）
Long id = AutoBind.convertToLong(value);
Integer count = AutoBind.convertToInteger(value);
Double ratio = AutoBind.convertToDouble(value);
BigDecimal money = AutoBind.convertToBigDecimal(value);
Date date = AutoBind.convertToDate(value);
LocalDateTime dateTime = AutoBind.convertToLocalDateTime(value);
String text = AutoBind.convertToString(value);

// 枚举转换（支持按名称/序号等）
StatusEnum status = AutoBind.convertToEnum("SUCCESS", StatusEnum.class);
```

### 泛型转换

通过 `TypeReference` 保留完整泛型信息，支持嵌套泛型：

```java
TargetWithGeneric<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>> target =
        AutoBind.convert(genericSource, new TypeReference<TargetWithGeneric<TargetWithGeneric.TargetWithGenericSub<Integer, List<String>, Map<String, Object>>>() {});
```

## 实战示例

### 示例 1：基础 bean 转换

```java
import cn.autobind.api.AutoBind;

public class Demo {
    public static void main(String[] args) {
        UserSource source = new UserSource();
        source.setName("张三");
        source.setAge(25);

        // 直接转换，失败抛异常
        UserTarget target = AutoBind.convert(source, UserTarget.class);

        // 安全转换，失败返回 Result 不抛异常
        Result<UserTarget> result = AutoBind.safeConvert(source, UserTarget.class);
        if (result.success()) {
            System.out.println(result.instance().getName());
        }
    }
}
```

### 示例 2：JSON 反序列化后的动态类型转换

```java
import cn.autobind.api.AutoBind;
import cn.autobind.core.TypeReference;

public class DynamicConversion {
    public static void main(String[] args) {
        // JSON 字符串 → 动态 Map → 目标对象（类型运行时才确定）
        String json = "{\"name\":\"李四\",\"createTime\":\"2026-01-15 10:30:00\"}";
        Map<String, Object> map = JSON.parseObject(json); // 任意 JSON 库

        OrderTarget order = AutoBind.mapToBean(map, OrderTarget.class);
        // createTime 自动按默认格式解析为 Date

        // 带自定义日期格式
        OrderTarget order2 = AutoBind.mapToBean(map, OrderTarget.class,
                ResolveConfigs.defaultConfig().withDateFormat("yyyy-MM-dd HH:mm:ss"));
    }
}
```

### 示例 3：全局配置 + 字段注解合并

```java
import cn.autobind.api.AutoBind;
import cn.autobind.core.config.ResolveConfigs;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class ConfigMerge {
    public static class Source {
        @AutoBindField(dateFormat = "yyyy/MM/dd")  // 字段注解：非默认格式
        private Date birthday;

        private BigDecimal amount;  // 无注解：走全局配置
    }

    public static void main(String[] args) {
        Source source = new Source();
        source.setBirthday(new Date());
        source.setAmount(new BigDecimal("27.638"));

        // 全局配置：scale=2 对无注解的 amount 生效；birthday 被字段注解覆盖
        Result<Target> result = AutoBind.safeConvert(source, Target.class,
                ResolveConfigs.defaultConfig().withScale(2).withRoundingMode(RoundingMode.HALF_UP));

        // 合并语义：有注解字段全取注解值（全局被屏蔽）；无注解字段走全局值
    }
}
```

### 示例 4：日期 codec 性能（String ↔ Date/LocalDate）

```java
import cn.autobind.api.AutoBind;
import java.time.LocalDate;
import java.util.Date;

public class DateCodec {
    public static void main(String[] args) {
        // 内置定长模式手写解析（year≥1970 快速路径，~100ns vs SDF ~1-2µs）
        Date date = AutoBind.convertToDate("2026-05-15 12:34:56");
        LocalDate localDate = AutoBind.convertToLocalDate("2026-05-15");

        // 14 位紧凑格式
        Date date2 = AutoBind.convertToDate("20260515123456");

        // 历史日期（year<1970）自动回退 SDF 路径，行为一致
        Date historical = AutoBind.convertToDate("1949-10-01 00:00:00");
    }
}
```

### 示例 5：自定义转换器 + SPI 扩展

```java
import cn.autobind.api.AutoBind;
import cn.autobind.core.converter.Converter;

public class CustomConverter {
    public static class MoneySource {
        private long cents;  // 分
    }

    public static class MoneyTarget {
        private BigDecimal yuan;  // 元
    }

    public static void main(String[] args) {
        // 全局注册：MoneySource → MoneyTarget
        AutoBind.registerConverter(MoneySource.class, MoneyTarget.class, source -> {
            MoneyTarget target = new MoneyTarget();
            target.setYuan(BigDecimal.valueOf(source.getCents(), 2));
            return target;
        });

        MoneySource source = new MoneySource();
        source.setCents(12345);
        MoneyTarget target = AutoBind.convert(source, MoneyTarget.class);
        // target.yuan = 123.45

        // 字段级自定义转换器（优先级高于全局注册）
        // @AutoBindField(customConverter = MyFieldConverter.class)
    }
}
```

## 字段级配置 `@AutoBindField`

注解可标注在 source 或 target 的 JavaBean 字段上，不配置时按默认规则转换：

```java
import cn.autobind.core.AutoBindField;
import cn.autobind.core.AutoBindField.Formatter;
import java.math.RoundingMode;

public class TargetWithAnnotation {

    // 字段名映射：从源对象/Map 的 firstName 字段取值
    @AutoBindField(fieldName = "firstName")
    private String fullName;

    // EL 表达式校验 + 校验不通过时的默认值
    @AutoBindField(condition = "userAge >= 18", defaultValue = "未成年")
    private String ageGroup;

    // 日期格式
    @AutoBindField(dateFormat = "yyyy-MM-dd")
    private String date2;

    // 数值精度与舍入模式
    @AutoBindField(scale = 2, roundingMode = RoundingMode.HALF_UP)
    private BigDecimal money1;

    // 十进制格式化（DecimalFormat 模式）
    @AutoBindField(decimalFormat = "#,###.00")
    private String money3;

    // 格式化器：十六进制 / Base64 等
    @AutoBindField(formatter = Formatter.HEX)
    private String hexStr;

    @AutoBindField(formatter = Formatter.BASE64_ENCODE)
    private String base64Str;
}
```

`@AutoBindField` 支持的属性：

| 属性 | 类型 | 说明 |
|------|------|------|
| `fieldName` | String | 字段名映射（源字段名） |
| `condition` | String | EL 表达式校验 |
| `errorMsg` | String | 校验失败时的错误信息 |
| `scale` | int | 数值保留小数位数 |
| `roundingMode` | RoundingMode | 舍入模式，默认 `HALF_UP` |
| `dateFormat` | String | 日期格式，默认 `yyyy-MM-dd HH:mm:ss` |
| `decimalFormat` | String | 十进制格式化模式 |
| `ignore` | boolean | 忽略该字段 |
| `defaultValue` | String | 默认值 |
| `customConverter` | Class | 字段级自定义转换器（优先于内置转换器） |
| `formatter` | Formatter | 格式化器枚举，见下表 |
| `charset` | String | 字符编码，默认 `UTF-8` |
| `deepSeek` | boolean | 嵌套查找：当前层找不到字段时向嵌套结构继续查找 |

`Formatter` 可选值：`NONE`（默认）、`BASE64_DECODE`、`BASE64_DECODE_URL`、`BASE64_ENCODE`、`BASE64_ENCODE_URL`、`BASE64_ENCODE_MIME`、`BASE64_DECODE_MIME`、`URL_ENCODE`、`URL_DECODE`、`CURRENCY_FORMAT`、`PLAIN_STRING`、`BINARY`、`HEX`、`OCT`、`ABSOLUTE_PATH`、`NATIVE_BUFFER`。

## 全局配置 `ResolveConfig`

```java
import cn.autobind.core.config.ResolveConfigs;

// 默认配置
ResolveConfig config = ResolveConfigs.defaultConfig();

// 常用开关
config.withFailFast();    // 转换失败抛异常，而不是返回错误 Result
config.withDeepSeek();    // 嵌套深度查找

// 或使用流式构建器
Target target = AutoBind.create()
        .dateFormat("yyyy-MM-dd")
        .scale(2)
        .roundingMode(RoundingMode.HALF_UP)
        .deepSeek(true)
        .customConverter(MyConverter.class)
        .convert(source, Target.class);

AutoBindBuilder builder = AutoBind.create();
builder.failFast(true);
```

`ResolveConfig` / `AutoBindResolveConfig` 主要配置项：

| 配置项 | 说明 |
|--------|------|
| `failFast` / `withFailFast()` | 快速失败：转换失败直接抛异常 |
| `deepSeek` / `withDeepSeek()` | 目标字段缺失时向嵌套对象继续查找 |
| `scale` / `withScale(int)` | 数值精度 |
| `roundingMode` / `withRoundingMode(...)` | 舍入模式 |
| `dateFormat` / `withDateFormat(...)` | 日期格式 |
| `decimalFormat` / `withDecimalFormat(...)` | 十进制格式 |
| `defaultValue` / `withDefaultValue(...)` | 默认值 |
| `charset` / `withCharset(...)` | 字符编码 |
| `customConverter` / `withCustomConverter(...)` | 自定义转换器类（覆盖内置转换器） |
| `formatter` / `withFormatter(...)` | 全局格式化器 |
| `validator` / `withValidator(...)` | 校验器 |
| `validationEnable` / `withValidation()` / `withoutValidation()` | 条件校验开关（EL 表达式） |

字段注解与全局配置的合并优先级：`@AutoBindField` 字段级配置 > `ResolveConfig` 全局配置 > 内置默认值。

## 自定义转换器

### 注册转换器

```java
import cn.autobind.api.AutoBind;
import cn.autobind.core.converter.Converter;

// 全局注册：Source → Target 的自定义转换逻辑
AutoBind.registerConverter(Source.class, Target.class, source -> {
    Target target = new Target();
    target.setName(source.getName().toUpperCase());
    return target;
});
```

`Converter<S, T>` 为函数式接口，只需实现 `T convert(S source)`。

### 转换器优先级

从高到低：

1. `ResolveConfig.customConverter` 全局配置的转换器
2. `@AutoBindField#customConverter` 字段级指定转换器
3. SPI 方式注册的转换器（`ConverterProvider`）
4. 内置转换器（`ResolvableConverter` 体系）

### 内置转换器一览

| 类别 | 转换器 |
|------|--------|
| 对象 | `JavaBeanConverter`、`ObjectConverter`、`VariableConverter` |
| 集合/数组 | `CollectionConverter`、`ArrayConverter`、`MapConverter` |
| 数值 | `NumberConverter`、`AtomicConverter` |
| 文本 | `StringConverter`、`Base64Converter`、`URLConverter` |
| 日期 | `DateConverter`、`SqlDateConverter` |
| 枚举 | `EnumConverter`（名称精确匹配 → 忽略大小写 → defaultValue 兜底；Number 源按序号定位） |
| 泛型/容器 | `ParameterizedTypeConverter`、`NormalConverter` |

路由规则：目标类型先按注册表精确匹配，未命中按最具体 assignable 键回溯（如 `Deque` / 自定义 List 子类 → `CollectionConverter`），再按 数组 → 枚举 → JavaBean 兜底。

## 高级特性

### 条件转换

```java
Result<Target> result = AutoBind.when(source1.getAge() > 30)
        .from(source1)
        .to(Target.class)
        .otherwise(source2, Target.class);
// 条件成立转换 source1，否则转换 source2
```

### 批量转换

一次输入，同时转换为多个目标类型：

```java
Result<Map<String, Object>> batch = AutoBind.batch()
        .from(source)
        .to("vo", TargetVO.class)
        .to("dto", TargetDTO.class)
        .execute();

TargetVO vo = (TargetVO) batch.instance().get("vo");
```

### 异步转换

```java
Result<CompletableFuture<Target>> future = AutoBind.convertAsync(source, Target.class);
Target target = future.instance().get();
```

### Excel 转换

`autobind-integrations` 模块基于 Apache POI 提供 Excel 读取与转换：

```java
import cn.autobind.api.AutoBind;
import cn.autobind.core.TypeReference;

// 直接读取 Excel 文件并转换为对象列表
List<User> users = AutoBind.excelConvert("/path/to/users.xlsx", new TypeReference<List<User>>() {});
```

Excel 列可通过 `@AutoBindExcelField` 配置：

```java
import cn.autobind.excel.AutoBindExcelField;

public class User {
    @AutoBindExcelField(excelName = "姓名")
    private String name;

    @AutoBindExcelField(excelName = "创建时间", dateFormat = "yyyy-MM-dd")
    private Date createTime;

    @AutoBindExcelField(excelName = "金额", scale = 2, decimalFormat = "#,###.00")
    private BigDecimal amount;

    @AutoBindExcelField(ignore = true)
    private String internalField;
}
```

`@AutoBindExcelField` 支持：`excelName`（列名）、`dateFormat`、`decimalFormat`、`defaultValue`、`condition` / `errorMsg`（EL 校验）、`ignore`、`scale`、`roundingMode` 等属性。

### 字节码性能优化

AutoBind 默认启用字节码生成（ByteBuddy + ASM），对满足前置条件的转换组合生成直线式字节码，绕过中间 Map、校验器构造、反射实例化与重复的缓存键计算开销：

| 方向 | 直线路径 | 直线生成内容 |
|------|---------|-------------|
| bean→bean | `DirectConversionInterceptor` | 直接构造目标实例 → getter 读取 → source 侧格式化内联渲染 → 转换器转换 → setter 写入 |
| map→bean | `MapToBeanDirectInterceptor` | 直接构造目标实例 → `map.get` → 字段计划转换器 → 类型检查 → setter 写入 |
| bean→map | `BeanToMapInterceptor` + 直转入口 | getter 读取 → 嵌套递归生成 → `HashMap.put`，`beanToMap` 便捷方法绕过逐对转换双程 |

直线路径的门控条件：未开启 `deepSeek`、未开启校验、无全局校验器、无 "." 路径字段（不满足时自动回退反射路径，语义完整保留）。全局格式化语义（`dateFormat` / `scale` / `decimalFormat`）经合并后的字段配置在转换器内生效后再写入，与反射路径行为一致。

基准数据（JMH 吞吐模式，3 线程，`MapBeanBenchmark` / `AutoBindTestBenchmark` 实测）：

| 转换方向 | AutoBind (3线程) | fastjson2 参照 | Hutool 参照 |
|---------|-----------------|---------------|------------|
| bean→bean | ~1050 ops/ms | ~1300 ops/ms | ~80 ops/ms |
| map→bean | ~1250 ops/ms | ~1500-2100 ops/ms | — |
| bean→map | **~7800 ops/ms** | ~2100 ops/ms | — |

单次转换内存分配：bean→map **576 B/op**（fastjson2 1256 B/op）、map→bean 2088 B/op（fastjson2 1280 B/op）。

```bash
cd autobind-example
mvn clean install -DskipTests
# bean→bean / map→bean / bean→map 三方向基准（含 fastjson2/Hutool 参照）
java -cp "target/classes:$(cat target/cp.txt)" cn.autobind.example.AutoBindTestBenchmark
java -cp "target/classes:$(cat target/cp.txt)" cn.autobind.example.MapBeanBenchmark
# 标量/日期隔离诊断
java -cp "target/classes:$(cat target/cp.txt)" cn.autobind.example.ConversionCostBenchmark
```

## 项目结构

```
autobind/
├── autobind-api/           # API 模块：AutoBind 门面、Builder、批量/条件转换
├── autobind-core/          # 核心模块：类型系统、转换器、配置、BeanMapper、字节码生成、校验
├── autobind-integrations/  # 集成模块：Excel 读取转换（POI）
├── autobind-example/       # 示例与测试：转换用例、JMH 基准测试
├── .workflow/             # 流水线配置与架构模型图
├── pom.xml                 # 父 POM（依赖版本管理）
└── LICENSE                 # MIT 协议
```

核心包结构（`autobind-core`）：

```
cn.autobind.core
├── AutoBindField          # 字段级配置注解
├── ResolveConfig          # 全局转换配置接口
├── TypeInfo / TypeReference / Types   # 类型系统
├── bean/                  # JavaBean 与字段解析
├── config/                 # 配置实现与合并
├── converter/             # 转换器体系（normal / resolvable / spi）
├── mapper/                # BeanMapper 与拦截器（含字节码生成）
├── result/                 # Result<T> 转换结果
├── validator/             # EL 表达式及自定义校验
└── utils/                 # 工具类
```

## 构建与测试

```bash
# 编译并安装到本地仓库
mvn clean install -DskipTests

# 运行全部测试（用例集中在 autobind-example）
mvn test

# 仅构建某模块
mvn clean install -pl autobind-core -am
```

测试规模：**150 个用例全绿**，覆盖标量/日期/集合/泛型/配置传导/直接转换/Assignable 路由/格式化语义等场景。

## 技术栈

| 依赖 | 版本 | 归属模块 | 用途 |
|------|------|---------|------|
| Java | 8+ | — | 运行环境 |
| ByteBuddy | 1.14.19 | core | 字节码生成（内嵌 ASM） |
| ASM | 9.6 | core | 字节码操作 |
| spring-core | 5.3.23 | core | `ResolvableType` 泛型类型解析 |
| spring-expression | 5.3.23 | core | SpEL 条件校验表达式引擎 |
| Apache POI | 5.2.5 | integrations | Excel 读取 |
| fastjson2 | 2.0.64 | example | 基准测试对比参照 |
| Guava | 33.3.1-jre | example | 基准测试计时 |
| Hutool | 5.8.16 | example | 基准测试对比参照 |
| JMH | 1.37 | example | 基准测试 |

核心模块依赖精简：`autobind-core` 直接依赖仅 4 个（byte-buddy / spring-core / spring-expression / asm），工具能力（字符串、反射、容器工厂）均由内置最小实现提供。

## 参与贡献

1. Fork 本仓库（<https://atomgit.com/jackhou1987/autobind>）
2. 新建特性分支：`git checkout -b feature/your-feature master`
3. 提交改动并发起 Pull Request 至 `master` 分支

## License

本项目基于 [MIT License](LICENSE) 开源，Copyright © 2026 侯青青。