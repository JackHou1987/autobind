# AutoBind

轻量级 Java 运行时对象转换库：JavaBean 互转、Bean ↔ Map 互转、泛型与常见类型转换。无需映射接口、无编译期插件，开箱即用。

- 仓库：<https://atomgit.com/jackhou1987/autobind>（主分支 `master`）
- 环境：Java 8+ · Maven · [MIT](LICENSE)

## 特性

- **Bean 互转**：任意 JavaBean 之间按同名字段自动映射，支持多层嵌套与 `deepSeek` 跨层查找
- **Bean ↔ Map**：适配 JSON、配置、动态数据结构场景
- **完整泛型**：`TypeReference` 保留泛型信息，支持 `List<T>`、`Map<K,V>` 及嵌套泛型
- **内置转换器**：数值、字符串、日期族（`Date`/`LocalDate`/`LocalDateTime`/`LocalTime`/`SqlDate`）、枚举（名称/序号/忽略大小写）、数组、集合（含 Queue/Deque/并发 Map 族）、原子类型等
- **字段级注解**：`@AutoBindField` 支持字段名映射、日期/小数格式、精度舍入、默认值、EL 校验、Base64/URL/HEX 格式化器
- **Excel 集成**：`excelConvert` 一行代码将 Excel 转为对象列表
- **安全转换**：`safeConvert`/`deepConvert` 返回 `Result<T>`，失败不抛异常、携带错误信息
- **可扩展**：全局注册与字段级自定义 Converter
- **高性能**：默认启用字节码直接转换路径（bean→bean / map→bean / bean→map），基准数据见下文

## 安装

当前版本 `1.0.0`，发布至 Maven Central 后直接引入；发布前可本地构建：

```bash
git clone https://atomgit.com/jackhou1987/autobind.git
cd autobind
mvn clean install -DskipTests
```

```xml
<!-- 仅需 API 模块（自动携带 core 与 integrations） -->
<dependency>
    <groupId>io.github.mjopen</groupId>
    <artifactId>autobind-api</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

```java
import cn.autobind.api.AutoBind;
import cn.autobind.core.TypeReference;

// 直接转换，失败抛异常
Target target = AutoBind.convert(source, Target.class);

// 安全转换：返回 Result，失败不抛异常
Result<Target> result = AutoBind.safeConvert(source, Target.class);
if (result.success()) {
    Target t = result.instance();
} else {
    String errorMsg = result.resultMsg();
}

// 深度转换：目标字段缺失时向嵌套对象继续查找
Result<Target> deep = AutoBind.deepConvert(source, Target.class);
```

### Bean ↔ Map

```java
Map<String, Object> map = AutoBind.beanToMap(source);
Target target = AutoBind.mapToBean(map, Target.class);
```

### 集合、数组与基础类型

```java
// 带泛型的列表转换
List<Target> targets = AutoBind.convertToList(sourceList, new TypeReference<List<Target>>() {});

// 数组转换
Target[] typed = AutoBind.convertToArray(sourceArray, new TypeReference<Target[]>() {});

// 基础类型便捷方法（默认失败抛异常）
Long id = AutoBind.convertToLong(value);
BigDecimal money = AutoBind.convertToBigDecimal(value);
Date date = AutoBind.convertToDate("2026-05-15 12:34:56");   // 支持 14 位紧凑格式
StatusEnum status = AutoBind.convertToEnum("SUCCESS", StatusEnum.class);
```

### 泛型转换

```java
List<Map<String, List<String>>> deep = AutoBind.convert(source,
        new TypeReference<List<Map<String, List<String>>>() {});
```

## 配置

```java
// 门面入口：无需 import 内部配置类
Target target = AutoBind.convert(source, Target.class, AutoBind.config().withScale(2));

// 流式构建器（配置能力与 ResolveConfig 全量对齐）
Target target = AutoBind.create()
        .dateFormat("yyyy-MM-dd")
        .scale(2)
        .roundingMode(RoundingMode.HALF_UP)
        .convert(source, Target.class);
```

常用配置项（`with*` 链式方法）：

| 配置 | 说明 |
|------|------|
| `withFailFast()` | 失败抛异常（默认关闭，返回错误 Result） |
| `withDeepSeek()` | 嵌套深度查找 |
| `withScale(int)` / `withRoundingMode(...)` | 数值精度与舍入 |
| `withDateFormat(...)` / `withDecimalFormat(...)` | 日期 / 十进制格式 |
| `withDefaultValue(...)` / `withCharset(...)` | 默认值 / 字符编码 |
| `withCustomConverter(...)` / `withFormatter(...)` / `withValidator(...)` | 自定义转换器 / 格式化器 / 校验器 |

## 字段注解 `@AutoBindField`

可标注在 source 或 target 的字段上：

```java
public class Target {
    @AutoBindField(fieldName = "firstName")     // 字段名映射
    private String fullName;

    @AutoBindField(dateFormat = "yyyy-MM-dd")   // 日期格式
    private Date birthday;

    @AutoBindField(scale = 2, roundingMode = RoundingMode.HALF_UP)
    private BigDecimal amount;

    @AutoBindField(condition = "userAge >= 18", defaultValue = "未成年")  // EL 校验 + 默认值
    private String ageGroup;

    @AutoBindField(formatter = Formatter.HEX)   // 格式化器
    private String hexStr;
}
```

支持属性：`fieldName`、`condition`/`errorMsg`（EL 校验）、`scale`/`roundingMode`、`dateFormat`、`decimalFormat`、`defaultValue`、`ignore`、`customConverter`、`formatter`、`charset`、`deepSeek`。

优先级：`@AutoBindField` 字段注解 > 全局配置 > 内置默认值。

## 自定义转换器

```java
// 全局注册（Converter 为函数式接口）
AutoBind.registerConverter(MoneySource.class, MoneyTarget.class, source -> {
    MoneyTarget target = new MoneyTarget();
    target.setYuan(BigDecimal.valueOf(source.getCents(), 2));
    return target;
});

// 字段级：@AutoBindField(customConverter = MyFieldConverter.class)
```

## 高级特性

```java
// 条件转换
Result<Target> r = AutoBind.when(source1.getAge() > 30)
        .from(source1).to(Target.class)
        .otherwise(source2, Target.class);

// 批量转换：一次输入转多目标
Result<Map<String, Object>> batch = AutoBind.batch()
        .from(source).to("vo", TargetVO.class).to("dto", TargetDTO.class)
        .execute();

// 异步转换
Result<CompletableFuture<Target>> future = AutoBind.convertAsync(source, Target.class);
```

### Excel 转换

```java
List<User> users = AutoBind.excelConvert("/path/to/users.xlsx", new TypeReference<List<User>>() {});

public class User {
    @AutoBindExcelField(excelName = "姓名")
    private String name;

    @AutoBindExcelField(excelName = "金额", scale = 2, decimalFormat = "#,###.00")
    private BigDecimal amount;
}
```

## 性能

JMH 吞吐基准（3 线程）：

| 方向 | AutoBind | fastjson2 参照 |
|------|---------|---------------|
| bean→bean | ~1050 ops/ms | ~1300 ops/ms |
| map→bean | ~1250 ops/ms | ~1500-2100 ops/ms |
| bean→map | **~7800 ops/ms** | ~2100 ops/ms |

bean→map 单次分配 576 B/op（fastjson2 1256 B/op）。基准代码在 `autobind-example` 模块，可复现。

## 模块

| 模块 | 说明 |
|------|------|
| `autobind-api` | 对外 API：`AutoBind` 门面、Builder、批量/条件转换 |
| `autobind-core` | 核心：类型系统、转换器、配置、BeanMapper、校验 |
| `autobind-integrations` | Excel 集成（Apache POI） |
| `autobind-example` | 示例与 JMH 基准（测试用例分布于 api/core 模块） |

## 构建与测试

```bash
mvn clean install -DskipTests   # 编译安装
mvn test                        # 全量测试（279 用例）
```

## 参与贡献

1. Fork 仓库
2. `git checkout -b feature/your-feature master`
3. 提交改动并发起 PR 至 `master`

## License

[MIT](LICENSE) · Copyright © 2026 侯青青