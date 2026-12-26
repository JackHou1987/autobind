# Changelog

本项目所有重要变更都记录在此文件。

格式基于 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## [1.0.0] - 2026-12-26

### 发布坐标确定
- **groupId `cn.autobind` → `io.github.mjopen`**：Maven Central Portal 要求 groupId 命名空间可验证；`io.github.<username>` 是 Central 官方为个人项目推荐的 GitHub 验证后缀（免费、即时、国际认可），替代需域名验证的 `cn.autobind`。5 个 pom（父 + 4 子模块的 groupId/parent 引用/dependencyManagement/模块间依赖）共 12 处同步更新；Java 包名 `cn.autobind.*` 不变（Maven 坐标与包名解耦）
- **version `1.0-SNAPSHOT` → `1.0.0`**：GA 正式发布（279 测试全绿、API 收口、文档齐备），5 个 pom 同步更新
- **README/README_en 安装坐标同步**：groupId/version/发布说明更新

### 发布准备 polish（三项）
- **javadoc 清零**：`maven-javadoc-plugin` 加 `<doclint>none</doclint>`——源码 Javadoc 头含大量 IDE 模板标签（`@date:`/`@Description:`/`@ClassName:` 等非标准标签，doclint 报 844 处 unknown tag），关闭 doclint 后 jar 正常生成（Central 只要求 jar 存在）；另修 2 处真实断链：`TypeReference` 移除跨模块不可达的 `@see AutoBind`、`Converter` 的 `{@link ResolveConfig.customConverter}` 修正为 `{@link ResolveConfig#customConverter()}`。`mvn clean javadoc:javadoc` 错误 848 → **0**
- **删除废弃 ossrh `distributionManagement` 注释块**：Central Portal 插件走 API 部署不依赖它，legacy 残留易误导
- **`central-publishing-maven-plugin` 0.4.0 → 0.12.0**：0.12.0 修复 Maven 3.10 兼容（`Bundle has content that does NOT have a .pom file`）；移除 0.12.0 已删除的 `tokenAuth` 参数（凭据改从 settings.xml 的 `central` server 读取）；默认 autoPublish=false（上传+校验后 portal 手动发布）
- **模块级元数据补齐**：core/api/integrations/example 四个子模块 pom 补 `<description>` 并把占位 `<url>http://maven.apache.org</url>`（archetype 模板残留）修正为仓库地址——Central 要求 per-artifact 元数据
- **验证**：全量测试 279 全绿（0 失败 0 错误），BUILD SUCCESS

### 重构：测试归属按模块拆分
- **测试迁出 example**：29 个门面/转换器/配置端到端测试 + 14 个测试 pojo 自 `autobind-example/src/test` 迁至 `autobind-api/src/test`（api 依赖 core+integrations，门面测试与所测 API 同模块）；`GenericTypesTest`（纯核心类型解析，不依赖门面）迁至 `autobind-core/src/test`
- **动机**：此前全部测试集中于 example，三个库模块 src/test 为零，违反 Maven 惯例、单模块不可测。门面聚合 core+integrations（`AutoBind.excelConvert` 依赖 `ExcelReader`），故 api 不可并入 core（会制造 core↔integrations 循环依赖）——门面测试归 api 是架构正确的归属，纯核心测试归 core
- **pom 调整**：core 加 junit（test）；api 加 junit/mockito/fastjson/hutool（test）；example 移除已无测试引用的 junit/mockito/assertj（src/main 基准依赖 jmh/fastjson/hutool/guava 保留）
- **文档同步**：README/README_en 模块表与用例数（234→279）、CONTRIBUTING 测试位置/命令/架构概览更新
- **验证**：clean 后全 reactor `mvn test` = **279 用例全绿**（core 10 + api 269，与迁移前基线一致，无丢失），四模块 SUCCESS

### 性能优化
- **map→bean 转换优化**（`8bea922`）：消除每调用重复开销，2.7× 吞吐提升，分配率 -73%，并发安全修复
- **bean→bean 直接转换字节码生成**（`bc62123`）：直线式字节码（无反射/无中间 Map），+40% 吞吐，-40% 分配
- **日期快速 codec**（`4232f9f`）：内置定长模式手写解析/格式化（year≥1970 快速路径 + DST 守卫），bean→bean 2.8× 追平 fastjson
- **扩大直接路径覆盖面**（`18aafb7`）：source 侧格式化渲染内联到字节码，带注解 bean→bean 不再回退两段式

### 缺陷修复
- **全局配置传导**（`c247e82`）：`ResolveConfig` 的 dateFormat/scale/roundingMode/decimalFormat/defaultValue/deepSeek/failFast/customConverter 现在真正作用于 bean 字段级转换
- **转换实例隔离**（`c247e82`）：每次转换新建目标实例 + 独立 BeanValidator，修复集合/数组多次转换时后元素覆盖前元素
- **source 侧注解生效**（`c247e82`）：bean→bean 中间 map 按 source 字段 `@AutoBindField` 渲染 dateFormat/scale/decimalFormat
- **BeanClass 递归缓存**（`c247e82`）：嵌套 CHM computeIfAbsent 递归改为 get+putIfAbsent，修复 JDK 17 Recursive update
- **BeanToMapInterceptor null 防护**（`c247e82`）：嵌套 bean 字段为 null 时字节码级判空，修复 NPE
- **SqlDateConverter 擦除 CCE**（`c247e82`）：String→sql.Date/Timestamp 因泛型擦除强转恒 null 的修复
- **AtomicConverter 成败判断**（`c247e82`）：六个分支成败写反导致原子类型转换必然失败
- **ParameterizedTypeConverter 容器类查转换器**（`c247e82`）：Optional/ThreadLocal/CompletableFuture/引用类型全失败
- **NumberConverter roundingMode 兜底**（`c247e82`）：四处空值兜底 HALF_UP，防止配置传导后 NPE
- **AbstractResolvableConverter 父类链查找**（`c247e82`）：GregorianCalendar 等子类实例导致 Calendar 系转换全部失败
- **NormalConverter Boolean 直传**（`bc62123`）：boolean 字段（Boolean→boolean/Boolean）直接报 "unsupport source type" 失败
- **bean→map source 侧注解渲染**（`f98b9cc`）：独立 bean→map 路径输出原始 getter 值，与 beanToBean 中间 map 语义不一致
- **渲染合并语义**（`c41d8c3`）：无注解字段全局配置格式化值生效（对齐 mapToBean 合并行为），beanToBean 保持仅注解渲染（避免 Date→Date 丢毫秒）
- **NormalConverter Locale 空源类型错误**：null 源误返回 `StandardCharsets.UTF_8`（Charset 对象），写入 Locale 字段运行时必抛 ClassCastException，改为返回 `Locale.getDefault()`
- **StringConverter primitive 数组转 String 崩溃**：int[]/long[]/short[]/boolean[]/double[]/float[] 等 primitive 一维数组强转 Object[] 直接 ClassCastException，按组件类型分发到 Arrays.toString 对应重载
- **NormalConverter UUID 空源随机副作用**：null 源不再生成 randomUUID（非确定性副作用，同源两次转换结果不同），返回空结果
- **StringConverter byte[]/char[] 解码**：转字符串不再走默认 toString（输出 "[B@hash" 不可读），byte[] 按 config.charset() 解码为内容字符串，char[] 按字符序列还原

### 语义增强
- **enableValidation() 补入口**（`b0ec951`）：`@AutoBindField.condition` 条件校验特性从此可达（此前 validationEnable 永远 false）
- **ResolveConfigs.create 合并语义文档**（`740b701`）：明确"无条件覆盖"（注解默认值同样屏蔽全局值）
- **EnumConverter 序号转换**：Number 源按 ordinal 定位（补齐 README 宣称的"按序号"能力），越界/负数报错；枚举名不可能是纯数字（Java 标识符限制），序号与名称路径互不冲突
- **EnumConverter 大小写兜底**：名称精确匹配失败后忽略大小写匹配（"active" 可命中 ACTIVE），精确匹配优先级不变
- **EnumConverter defaultValue 兜底**：匹配失败且配置 defaultValue 时按名称/序号兜底定位（null 源已由上层入口覆盖，本次补齐非空源无匹配场景）

### 语义增强（第二批）
- **ResolvableConverters assignable 路由升级**：精确匹配未命中时按最具体 key 回溯（Deque/自定义 List 子类 → CollectionConverter 等），回溯结果缓存进注册表，热路径零遍历；`Object.class` 仅精确匹配生效、永不参与回溯（否则拦截一切类型）；白名单外的接口（如 BlockingQueue）不回溯，保持 converter not found 的明确失败语义
- **集合/Map 家族注册补全**：Queue/Deque/ArrayDeque/PriorityQueue/ConcurrentLinkedQueue/ConcurrentSkipListSet 与 ConcurrentMap/ConcurrentNavigableMap/ConcurrentSkipListMap/Hashtable/Properties/WeakHashMap/IdentityHashMap 共 13 个此前缺失的目标类型
- **TypeUtils 实例化预分派**：Spring CollectionFactory 的接口枚举不含 Deque/Queue/ConcurrentNavigableMap（仅具体类有反射兜底），createCollection/createMap 按接口预分派补齐
- **SPI Converter source 侧 assignable 回溯**：注册键为声明类型（如 Number.class）时运行时子类源（Integer）可命中；最具体注册键优先；注册/覆盖时失效 assignable 匹配缓存；target 侧保持精确——converter 返回类型无法保证是 target 子类，回溯会引入 ClassCastException 风险
- **getConverter(TypeInfo) 消除 NPE**：resolve() 为 null 时返回 null，不再触发注册表 get(null)；两个 getConverter 重载收敛为单一解析路径

### 测试（第二批）
- 新增 `AssignableRoutingTest`（9）：Queue/Deque 族、并发与遗留 Map 族、自定义 List 子类 assignable 回溯、SPI source 回溯/最具体键/缓存失效/target 不回溯、精确路由回归

### 语义增强（第三批：Class 字节内容转换）
- **新增 `ClassBytesConverter`**：补齐 Class 源 → byte[]/Byte[] 目标的转换语义——读取源类的 .class 字节内容（资源路径由 `ClassUtils.classResourcePath` 派生：getName() 包分隔符 '.' → '/'、嵌套类 '$' 保留，经 ClassLoader.getResourceAsStream 读取）；源类 ClassLoader 为 null（bootstrap 加载）回退系统 ClassLoader，再回退上下文 ClassLoader；Byte[] 目标逐元素装箱，byte[] 目标直接返回字节数组
- **`ResolvableConverters` 注册 byte[]/Byte[] 目标到 ClassBytesConverter**：精确注册优先于 resolveConverter 的数组回溯；非 Class 源在 ClassBytesConverter 内回退 ArrayConverter 既有数组语义（元素逐个转换），其他源类型行为不变
- **`ClassUtils.classResourcePath`**：新增类资源路径派生方法（顶层类/内部类/局部类统一处理）
- **测试**：新增 `ClassBytesConverterTest`（7）：顶层类/内部类字节读取与 CAFEBABE magic 校验、局部类不崩溃、Byte[] 装箱与 byte[] 逐字节一致、非 Class 源回退语义、null 源、bean 字段级 Class→byte[]

### API 重构：ResolveConfig 方法 with* 风格统一
- **`ResolveConfig`/`AutoBindResolveConfig` 接口及实现方法改名**：`set*` → `with*`（setScale→withScale、setDateFormat→withDateFormat、setDecimalFormat→withDecimalFormat、setRoundingMode→withRoundingMode、setDefaultValue→withDefaultValue、setCharset→withCharset、setCustomConverter→withCustomConverter、setValidator→withValidator、setFormatter→withFormatter），`enableFailFast`→`withFailFast`、`enableValidation`→`withValidation`、`disableValidation`→`withoutValidation`、`enableDeepSeek`→`withDeepSeek`——流式构建语义统一为 with* 前缀（不可变视角的"带某配置返回自身"）
- **实现类同步**：`AbstractResolveConfig`、`AutoBindFieldResolveConfig`（含 merge 内部调用点）、`AutoBindExcelFieldResolveConfig` 全部对齐
- **全库调用点迁移**：88 处源码调用 + README/README_en 文档示例全部迁移；JDK `BigDecimal.setScale` 调用点（CastUtils/NumberConverter 共 11 处）精确保护不受影响
- **验证**：全量 167 测试全绿（0 失败 0 错误），行为等价

### 语义增强：日期族扩展与时间解析修复
- **时间解析回退修复**：`CastUtils.parseLocalTime` 两个重载（带格式/无格式）自定义模式解析失败后回退内置时间模式（TIME_PATTERNS：HH:mm:ss / HH:mm:ss.SSS / HH:mm）——修复纯时间串（如 "12:34:56"）在默认 datetime 格式下返回 null 的缺陷；`DateConverter` String→OffsetTime 增加 ISO 偏移时间串回退解析（如 "12:34:56+08:00"）；sql.Time 经 LocalTime 委托自动修复
- **Duration/Period/YearMonth/Year 注册**：`DateConverter` 新增四组注册方法（String 源 ISO-8601 解析 + Number 秒数源 + LocalDate/LocalDateTime 提取 + 同类型直传），`ResolvableConverters` DATE_TYPES 数组补入四类型路由
- **测试**：新增 `DateExtendedCoverageTest`（16）：Duration ISO/秒数/直传/非法、Period ISO/直传/非法、YearMonth/Year 多源解析、纯时间串/毫秒/偏移时间/sql.Time 修复回归、既有 datetime 语义保持、bean 字段级 Duration；全量测试 234 → **250 全绿**（0 失败 0 错误）

### 语义增强：接口路由补全（CharSequence/Future/CompletionStage）
- **CharSequence 接口目标路由**：`ResolvableConverters` 注册 CharSequence → StringConverter，`StringConverter.doConvert` 新增 CharSequence 分支——String/Integer/StringBuilder 等源统一转 String 返回（String 实现 CharSequence），修复此前 CharSequence 目标无转换器返回 null 的缺口
- **Future/CompletionStage 接口目标路由**：二者为 CompletableFuture 父接口，注册到 ParameterizedTypeConverter 并复用其 CompletableFuture 构建分支（CompletableFuture 实现两者，返回类型兼容），修复此前 Future/CompletionStage 目标无转换器返回 null 的缺口
- **IntStream/LongStream/DoubleStream 核实结论（不补全）**：原始类型特化流非泛型容器，`ParameterizedTypeConverter` 的 Stream 分支依赖 `getGeneric(0)` 元素类型解析，对 IntStream 无元素类型语义；且"值→原始流"转换场景罕见——保持 converter not found 的明确失败语义，不强行支持
- **测试**：新增 `IfaceRouteCoverageTest`（7）：CharSequence 三源转换、Future/CompletionStage 目标 instanceof CompletableFuture + 取值验证、CompletableFuture 对照、bean 字段级 CharSequence；全量测试 250 → **257 全绿**（0 失败 0 错误）

### 缺陷修复：Bean 访问器解析（is 前缀 + 字段健壮性）
- **is 前缀回退**：`TypeUtils.findGetterMethod` 与 `BeanClass.findReadMethod` 在 get 前缀未命中时回退查找 `is<FieldName>`（JavaBeans 规范 boolean 属性惯例 getter）——修复纯 boolean is-getter bean 被误判非 bean（isJavaBeanClass=false）的缺陷
- **initFields 健壮性守卫**：`BeanClass.initFields` 跳过静态字段与缺 getter/setter 的字段——此前 `AbstractBeanField` 构造对静态字段抛 IllegalArgumentException、对缺访问器字段抛 IllegalStateException，导致含此类字段的 bean 整体转换崩溃；现跳过无法映射的字段，完整字段正常转换
- **测试**：新增 `BeanAccessorCoverageTest`（7）：纯 is-getter 判定+转换、混合 bean 不崩溃、Boolean 包装 is-getter、静态字段跳过、不完整字段跳过完整映射、get-getter 回归保护、bean 字段级 is-getter；全量测试 257 → **264 全绿**（0 失败 0 错误）

### 缺陷修复：SPI 可达性（不可变类编程式转换）
- **`AutoBind.doConvert` SPI 回退**：目标无内置转换器（`getConverter(target)==null`，如不可变类：无 setter/无无参构造器致 `isJavaBeanClass=false`）时，此前直接短路返回 "converter not found"，`registerConverter` 注册的 SPI 转换器与 `config.customConverter` 全局转换器**不可达**——源/目标源码均不可改的不可变类场景无法编程式转换。现回退顺序与 `AbstractResolvableConverter.convert` 一致：`config.customConverter` > SPI（`registerConverter`）> 内置转换器；仅影响此前短路的 converter==null 路径，有内置转换器的目标行为不变
- **使用方式（编程式，无需注解）**：`AutoBind.registerConverter(ImmutableSource.class, ImmutableTarget.class, s -> new ImmutableTarget(s.getName(), s.getAge()))`——适用于源/目标均为不可变类且源码不可修改的场景
- **测试**：新增 `SpiReachabilityTest`（6）：不可变源→不可变目标、可变源→不可变目标、无 SPI 注册错误语义（Result/异常双路径）、可变目标经 SPI 回归保护（SPI 优先于内置 bean 映射）、`config.customConverter` 全局转换器对无内置转换器目标生效；全量测试 264 → **270 全绿**（0 失败 0 错误）

### 特性：Excel 注解扩展点（@AutoBindExcelField 生效）
- **core 扩展点接口 + 注册表**：`BeanFieldFactory`/`BeanFieldFactoryRegistry`（字段实现分派）与 `BeanFieldConfigMerger`/`BeanFieldConfigMergerRegistry`（配置合并分派），均 ServiceLoader 懒加载——core 不能依赖 integrations（分层约束），故 @AutoBindExcelField 的字段实现与配置合并经扩展点由 integrations 注册分派；无注册时回退默认 `AutoBindFieldImpl`/`AutoBindFieldResolveConfig`，core 单独使用行为不变
- **integrations 注册 Excel 扩展**：`ExcelBeanFieldFactory`（@AutoBindExcelField 字段创建 `AutoBindExcelFieldImpl`，getFieldName 返回 excelName 匹配 Excel 列头）+ `ExcelConfigMerger`（dateFormat/scale/decimalFormat 等经 `AutoBindExcelFieldResolveConfig.merge` 合并）+ `META-INF/services` 声明；此前 `AutoBindExcelFieldImpl`/`AutoBindExcelFieldResolveConfig` 为无调用死代码，@AutoBindExcelField 完全失效（excelName 列映射全字段 null）
- **NumberConverter Number→BigDecimal scale 修复**：此前 Number→BigDecimal 不做 scale（仅 String→BigDecimal 做），`@AutoBindField(scale=n)`/`@AutoBindExcelField(scale=n)` 对 Number 源（如 Excel 数值单元格）不生效；新增 `bigDecimalFromNumber` 提取器对齐 scale 语义（scale=0 默认不变，仅 scale>0 舍入）
- **BeanClass ignore 字段过滤**：initFields 注解无关检测 AutoBind 系注解 `ignore()` 属性（反射，与既有 `startsWith("AutoBind")` 风格一致，core 不依赖 integrations）——修复 `@AutoBindField(ignore=true)` 构造抛 IllegalStateException 崩溃、`@AutoBindExcelField(ignore=true)` 未被排除
- **测试**：新增 `ExcelExtensionCoverageTest`（9）：excelName 列映射、dateFormat 注解解析、scale Number→BigDecimal（默认不变/scale>0 舍入）、ignore 排除（Excel + AutoBindField 不崩溃）、@AutoBindField fieldName/无注解 bean 回归；全量测试 270 → **279 全绿**（0 失败 0 错误）

### 测试覆盖补强（四层：类型解析/converter/配置/API）
- **新增 `NestedGenericResolutionTest`（12）**：类型解析层深度覆盖——多维数组 ↔ 嵌套泛型容器（int[][] ↔ List&lt;List&lt;Integer&gt;&gt;、List&lt;int[]&gt; → List&lt;List&lt;Integer&gt;&gt;、int[][] → Integer[][]）、深层嵌套泛型（List&lt;Map&lt;String, List&lt;String&gt;&gt;&gt; 三层、Map&lt;String, List&lt;Integer&gt;&gt; 值元素类型转换）、泛型容器 ↔ 数组互转、TypeReference 泛型 bean 实参解析驱动字段转换
- **新增 `ConverterSemanticsTest`（21）**：converter 层语义固化——数值越界（failFast 关闭返回 null / 开启抛 ConvertException，与枚举越界抛异常语义不同）、边界值精确解析、BigDecimal scale 与 roundingMode 生效、枚举序号/名称/忽略大小写/越界、Boolean 族（"true"/"1"/数值仅 1 为 true）、Character 取首字符、TreeSet 去重排序、原子类型、日期紧凑格式与历史日期回退、字符串族 null/空语义、safeConvert 错误语义
- **新增 `ConfigWithSemanticsTest`（10）**：配置层 with* 语义——链式叠加与顺序无关、withValidation/withoutValidation 可逆、withFailFast 幂等、withCustomConverter(null/Void) 不置入转换器、字段注解 scale 优先（String 源渲染路径）、全局 scale 对无注解字段生效、withDefaultValue 缺失字段兜底
- **新增 `ApiFacadeSemanticsTest`（14）**：API 层门面语义——batch 批量多目标聚合、when 条件成立/不成立分支、convertAsync 异步、create() 流式构建器与 failFast、safeConvert 成功/null 源（bean 目标 null 源实例化空目标）、convertToXxx 便捷方法默认 failFast 抛异常、convertToList/convertToArray
- **新增测试 pojo `Holder<T>`**：独立 public 泛型 bean（内嵌静态类因包访问限制无法被生成的 DirectMapper 子类实例化，故采用独立 public 类模式）
- **验证**：全量测试 167 → **224 全绿**（0 失败 0 错误）

### API 易用性改进
- **`AutoBind.config()` 门面收口**：新增静态配置入口，用户配置无需 import `core.config.ResolveConfigs`——`AutoBind.convert(source, Target.class, AutoBind.config().withScale(2))` 即可
- **`AutoBindBuilder` 配置补齐**：新增 defaultValue/charset/decimalFormat/validator/formatter 链式方法，与 ResolveConfig 全量配置能力对齐（此前流式构建器缺这些方法，用户被迫回退内部类）
- **safeConvert failFast 语义统一**：Class 与 TypeReference 两重载默认 failFast 关闭——失败返回错误 Result 而非抛异常（兑现 README"转换失败不抛异常"承诺；此前两重载默认行为不一致且与命名语义相悖），显式 `withFailFast()` 可切换抛异常模式
- **测试**：新增 `ApiErgonomicsTest`（10）：config() 门面链式、builder 补齐方法可达、safeConvert 默认不抛/显式 withFailFast 抛、deepConvert 语义保持；全量测试 224 → **234 全绿**（0 失败 0 错误）

### 性能优化：map↔bean 转换管线
- **map→bean 直线路径**：新增 `MapToBeanDirectInterceptor`（手写 ASM，对齐 bean→bean DirectConversionInterceptor 模式），满足门控（Map 源、目标 JavaBean、无 deepSeek/校验/全局校验器/无 "." 路径字段）时生成直线式 mapToBean：直接构造目标实例 → map.get → 字段计划转换器 → 类型检查 → setter 直调，绕过 BeanValidator 构造、LinkedHashMap valueMap 二次传递与循环内逐字段校验器登记；validator 非 null 或 map 为 null 时运行时回退原实现保证语义
- **BeanValidator SpEL 上下文懒构造**：`StandardEvaluationContext`（SpEL 内部多重集合）延迟到首个校验器加入时创建——无校验场景（占转换调用绝大多数）零构造开销，行为不变
- **无参构造器缓存**：`newTarget` 从 `Class.newInstance()`（弃用 API、每次内部查找）改为 setAccessible 后缓存 `Constructor` 直调
- **实测效果**（JMH 3 线程，基线 849 → 优化后 1254/1291 两轮复现）：map→bean 吞吐 **+52%**，单次转换分配 **3056 → 2088 B/op（-32%）**；bean→map 路径本批未调整（分配 3168 B/op 待 profile）
- **直线路径格式化语义回归**：新增 `DirectPathFormatSemanticsTest`（7）——两条直线路径（mapToBean/beanToBean 直线）中 dateFormat/scale/decimalFormat 经合并 fieldConfig 在转换器内生效后再 setter，与原路径行为一致；mapper 类名断言确认命中直线生成（beanToBean 的 source 侧注解内联渲染同样覆盖）

### 性能优化：bean→map 转换管线
- **分段分配诊断**（ThreadMXBean.getThreadAllocatedBytes 字节级测量）：全程 3447 B/op 构成 = getMapper 的 cacheKey/配置指纹计算 **1144**（33%）+ MapConverter 双程（直线生成中间 map 后逐对 Result 包装复制进结果 map）**~1700** + 直线本体 576 + render 类级缓存 0
- **AutoBind.beanToMap 直转**：`Map<String, Object>` 语义下 MapConverter 的逐对转换（String→String、Object→Object）均为直传，双程等价冗余——直接使用 bean→map 直线 mapper 输出并按原语义渲染 source 侧格式化属性；非 JavaBean 源（Map/集合）回退原 TypeReference→MapConverter 路径保留逐对转换语义；自定义 config 版本走 getMapper 原路径保证配置入缓存键
- **bean→map mapper 二级缓存**：`BeanMappers.getBeanToMapMapper(sourceClass)` 按 sourceClass 直接缓存 mapper 实例（内部共享只读默认配置），热路径零 cacheKey 拼接与指纹计算
- **beanToBean 中间 mapper 实例缓存**：AbstractBeanMapper 按 sourceClass 缓存（源类→Map）mapper，非直线 beanToBean（deepSeek/校验场景）的中间 map 不再每次经过 getMapper 键计算
- **实测效果**（JMH 3 线程）：bean→map 吞吐 **~900 → 7796 ops/ms（8.7 倍）**，单次转换分配 **3168 → 576 B/op（-82%）**——已反超 fastjson2（2103 ops/ms / 1256 B/op）3.7 倍

### 内置转换器整理（refactor/number-converter 分支）
- **NumberConverter 矩阵化**：671 行手工展开的 82 个重复 lambda（源×目标笛卡尔积，同一模式最多复制 8 遍）重构为数据驱动的矩阵注册——数字目标提取器表（14 目标原子函数）+ String 解析表（parse 语义绑定目标类型，无法统一归一化）+ Optional 目标构建 helper，**671 → 266 行（-60%）**；`ConfigurableConverter` 注册机制与查找路径不变，150 测试全绿行为等价
- **空值语义单点收敛**：primitive 目标零值、包装类目标 null、Optional 目标 empty——此前四种约定散落在 82 个 lambda 中
- **行为统一点**（原实现的三处不一致，矩阵化时收敛）：
  1. String→`long.class`/`double.class` 空串：此前 `""` 触发 NumberFormatException（仅做 null 检查），统一为与 int/float 一致的零值语义
  2. Optional 源→`byte.class`/`short.class` 空值：此前返回 null（写入 primitive 字段必抛拆箱 NPE），统一为零值
  3. lambda 内 value==null 分支为死代码（doConvert 入口已拦截 null 源），统一收敛到矩阵空值层
- **现状 scale 语义保留**：float 目标经 BigDecimal.setScale（历史行为）、double 目标不做 scale（历史行为）、Number→BigDecimal 无 scale（历史行为）——逐字对齐，未做语义修正

### 依赖收敛（第四批：ResolvableType 自研替换）
- **core 直接依赖 4 → 3**：spring-core 移除（泛型解析内核自研化），剩 byte-buddy + spring-expression（SpEL condition 校验）+ asm；spring-core 仅作为 spring-expression 的传递实现细节存在，autobind 源码零直接引用
- **新增 `GenericTypes` 泛型解析内核**（纯 JDK 反射，~250 行）：resolve（Type→Class，变量按上下文替换）、resolveActual（变量替换不收敛，防自引用死循环）、findSuperclassGeneric（继承链泛型声明解析，含多级泛型链逐层变量绑定 Impl&gt;Middle&gt;Base 与接口场景）、buildContext（参数化声明→变量绑定）、componentType（数组组件）、自定义不可变 ParameterizedType 实现（JDK 无公共实现）
- **ClassType/FieldType 内部模型迁移**：ResolvableType 实例 → Type+context 直解模型，对外 TypeInfo 接口与行为语义完全对齐（forClass(base,impl) 的 getType/resolve 仍为 base、字段变量无绑定时 actualType 兜底机制不变、resolveVariableContext 链路不变）
- **getArrayClass 一行化**：`Array.newInstance(componentClass, new int[dimension])` 构建 N 维数组类，替代 ResolvableType.forClass/forArrayComponent 递归（ClassUtils/TypeUtils 各删一段递归实现）
- **测试**：新增 `GenericTypesTest`（10）覆盖直连/多级变量绑定/接口/非泛型继承/变量解析/自引用防循环/数组类边界；全量 143→153 全绿

### 依赖收敛（第三批）
- **core 直接依赖 9 → 4**：移除 Guava、commons-collections4、commons-lang3、javassist（零使用）、spring-context、fastjson；保留 byte-buddy、spring-core（仅剩 ResolvableType，自研替换后移除）、spring-expression（SpEL condition 校验）、asm
- **新增 `StringUtils`**：替代 Guava Strings 的最小实现（isNullOrEmpty，21 处调用点全部迁移）
- **新增 `ReflectionTools`**：替代 Spring ReflectionUtils 的最小实现（doWithFields 沿父类链遍历声明字段直至 Object、findMethod 接口走 getMethods/类走 getDeclaredMethods 且参数精确匹配，语义与 Spring 对齐）
- **TypeUtils 容器工厂全自研**：createCollection/createMap 接口分派 + 具体类无参构造反射实例化，替代 Spring CollectionFactory（行为对齐：不支持的类型抛 IllegalArgumentException）
- **spring-asm → 独立 asm**：三个字节码拦截器的 `org.springframework.asm.Type` 迁移至 `org.objectweb.asm.Type`（API 完全一致）
- **fastjson 仅剩使用点消除**：DefaultResult.toString 改为手动拼接（原 JSONObject.toJSONString 需要 fastjson 依赖）
- **lang3 全限定名调用清除**：TypeUtils/ClassUtils 的 getCanonicalName 改为 `cls.getCanonicalName()`（lang3 该方法即 Class.getCanonicalName 的 null 包装）
- **integrations Guava 引用迁移**：ExcelReader/AutoBindExcelFieldImpl 改用 core 的 StringUtils
- **example 显式声明基准对比依赖**：fastjson/guava 原由 core 传递，收敛后补显式声明（基准代码保留第三方对比参照）

### 代码清理
- **死代码删除 ~316 行**（`b0ec951`）：DirectConvertible/FieldEditor/FieldConverter/BeanFieldConverter/BeanFieldNode/CACHE_OBJECTS/doSearchFieldNodeByFieldName/beanFieldMap/注释掉的旧 appender
- **DEFAULT_DATE_FORMAT 去重**（`b0ec951`）：迁入 Constants 公共常量类
- **异常吞没注释 ×7**（`740b701`）：日期解析模式回退的 catch(Exception ignored) 加注释说明预期行为
- **fastMode 移除**（`8439678`，用户提交）：去除 DefaultResolveConfig/DirectConvertInterceptor 等冗余类

### 测试
- 测试从 26 个（6 失败）增长到 **153 个全绿**（依赖收敛三批全程保持全绿）
- 新增测试类：`ScalarTypeCoverageTest`（13）、`DateTypeCoverageTest`（10）、`CollectionMapCoverageTest`（12）、`GenericTypeCoverageTest`（10）、`ConfigPropagationTest`（11）、`DirectConversionTest`（10）、`DateCodecTest`（7）、`BeanToMapRenderTest`（16）、`ConverterBugFixTest`（9）、`EnumConverterEnhancementTest`（10）、`AssignableRoutingTest`（9）、`GenericTypesTest`（10）

### 新增基准测试
- `MapBeanBenchmark`：bean↔map vs fastjson2 对比
- `ConversionCostBenchmark`：标量 vs 日期隔离诊断基准

## [1.0-SNAPSHOT] - 初始版本

### 核心功能
- JavaBean 互转、Bean↔Map 互转、复杂嵌套转换
- 完整泛型支持（TypeReference + Spring ResolvableType）
- 丰富的内置转换器（数值/字符串/日期/枚举/数组/集合/原子类型）
- 字段级配置 `@AutoBindField`（字段名映射/日期格式/精度舍入/默认值/EL 校验/格式化器）
- Excel 集成 `@AutoBindExcelField` + `excelConvert`
- 可扩展转换器（全局注册 + 字段级自定义 + SPI）
- 安全转换 `safeConvert`/`deepConvert` 返回 `Result<T>`
- 条件转换、批量转换、异步转换

---

**提交历史**（master 分支，按时间倒序）：

| 提交 | 说明 |
|------|------|
| `18aafb7` | 扩大直接路径覆盖面：source 侧格式化渲染内联到字节码 |
| `740b701` | 异常吞没注释 + ResolveConfigs.create 合并语义文档 |
| `b0ec951` | 死代码删除 + validationEnable 补开启入口 + DEFAULT_DATE_FORMAT 去重 |
| `8439678` | 去除多余的类 & 去除 fastMode 特性（用户提交） |
| `c41d8c3` | source 侧格式渲染合并语义 |
| `f98b9cc` | bean→map 路径 source 侧格式化注解渲染 |
| `4232f9f` | 日期快速 codec |
| `bc62123` | bean→bean 直接转换字节码生成 |
| `c247e82` | 全局配置传导 + 6 项缺陷修复 + 56 测试 |
| `8bea922` | map→bean 性能优化 + 并发安全 |