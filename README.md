

# AutoBind

AutoBind 是一个强大的 Java 对象转换工具库，支持复杂嵌套对象转换、泛型转换、类型转换，并提供高度可配置的转换功能和字节码优化性能。

## 功能特性

1. **复杂嵌套对象转换**：支持多层嵌套的 JavaBean 对象之间相互转换
2. **泛型支持**：完整支持复杂泛型对象类型的转换
3. **常见类型转换**：内置丰富的类型转换器，支持常见 Java 类型之间的转换
4. **字段级配置**：提供 `@AutoBindField` 注解，支持精细到字段级别的转换配置
5. **简单易用的 API**：通过 `AutoBind` 工具类提供便捷的 `convertXXX` 方法
6. **高性能**：基于字节码生成技术，显著提升转换性能

## 工程架构
![输入图片说明](.workflow/%E6%9E%B6%E6%9E%84%E6%A8%A1%E5%9E%8B.jpg)

| 模块 | 说明 |
|------|------|
| **Meta** | 封装 `java.lang.reflect.Type`，结合 Spring ResolvableType 提供完善的嵌套类型包括泛型类型解析支持，同时提供java bean 字段及类型解析 |
| **Converter** | 提供用户自定义 Converter 和内置 Converter，支持多种类型转换 |
| **Config** | 提供精细的转换配置能力 |
| **BeanMapper** | 封装 JavaBean 与 JavaBean、JavaBean 与 Map 之间的转换功能 |
| **Generater** | 基于字节码生成本地代码，支持数组及java bean生成本地代码代替反射，优化转换性能 |
| **Validator** | 支持el表达式及自定义校验 |

## 快速开始

### Maven 依赖

```xml
<dependency>
    <groupId>cn.autobind</groupId>
    <artifactId>autobind-api</artifactId>
    <version>最新版本</version>
</dependency>
<dependency>
    <groupId>cn.autobind</groupId>
    <artifactId>autobind-core</artifactId>
    <version>最新版本</version>
</dependency>
```

### 基本使用

```java
// 简单对象转换
Source source = new Source();
Target target = AutoBind.convert(source, Target.class).instance();

// 转换为列表
List<Target> list = AutoBind.convertToList(sourceList).instance();

// 对象转 Map
Map<String, Object> map = AutoBind.beanToMap(source).instance();

// Map 转对象
Target target = AutoBind.mapToBean(map, Target.class).instance();

// 使用配置进行转换
ResolveConfig config = ResolveConfig.create()
    .dateFormat("yyyy-MM-dd")
    .scale(2)
    .deepSeek(true)
    .build();
Target result = AutoBind.convert(source, Target.class, config).instance();
```

### 字段级配置

使用 `@AutoBindField` 注解精细控制字段转换：

```java
public class Target {
    @AutoBindField(recvFieldName = "src2")
    private BigInteger targetField;
    
    @AutoBindField(condition = "amount > 0", errorMsg = "值必须大于0")
    private int amount;
    
    @AutoBindField(format = "yyyy-MM-dd")
    private Date dateField;
}
```

### 自定义转换器

```java
// 注册自定义转换器
AutoBind.registerConverter(SourceClass.class, TargetClass.class, 
    (source, target) -> {
        // 自定义转换逻辑
        return new TargetClass();
    });

// 使用条件转换
AutoBind.when(condition)
    .from(source)
    .to(TargetClass.class)
    .otherwise(otherSource, TargetClass.class);
```

### 批量转换

```java
BatchBuilder batch = AutoBind.batch()
    .from(source)
    .to(TargetClass1.class, "result1")
    .to(TargetClass2.class, "result2")
    .to(TargetClass3.class, "result3");

Map<String, Result<?>> results = batch.execute();
```

## 配置选项

`ResolveConfig`&`AutoBindField` 提供以下配置项：

| 配置项 | 说明 |
|--------|------|
| `format` | 日期格式 |
| `decimalFormat` | 金额格式 |
| `scale` | 数值精度 |
| `roundingMode` | 舍入模式 |
| `deepSeek` | 当目标对象没有匹配字段时，是否继续匹配目标对象中嵌套对象的字段 |
| `fastMode` | 启用快速模式（字节码优化） |
| `failFast` | 快速失败模式 |
| `charset` | 字符编码 |
| `defaultValue` | 默认值 |
| `customConverter` | 自定义转换器会覆盖默认转换器 |
| `validator` | 校验器 |

## 高级特性

### 字节码优化

启用快速模式以获得最佳性能：

```java
AutoBindBuilder builder = AutoBind.create();
builder.fastMode(true);
builder.convert(...)
```

### 条件转换

```java
AutoBind.when(condition)
    .from(source)
    .to(TargetClass.class)
    .otherwise(otherSource, TargetClass.class);
```

### 集合与数组转换

```java
// 转换为列表
List<Target> targets = AutoBind.convertToList(sourceList).instance();

// 转换为数组
Target[] array = AutoBind.convertToArray(sourceArray).instance();

// 带泛型的列表
TypeReference<List<Target>> typeRef = new TypeReference<List<Target>>() {};
List<Target> result = AutoBind.convertToList(sourceList, typeRef).instance();
```

## 项目结构

```
autobind/
├── autobind-api/         # API 模块，对外提供调用接口
├── autobind-core/        # 核心模块，包含类型系统、转换器、绑定器等
├── autobind-example/     # 使用示例
└── autobind-integrations/ # 集成模块
```

## 技术栈

- **Java 8+**
- **Javassist** - 字节码生成
- **Spring ResolvableType** - 类型解析

## License

本项目采用 [MIT License](LICENSE) 开源协议。