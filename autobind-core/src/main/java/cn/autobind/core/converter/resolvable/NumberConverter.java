package cn.autobind.core.converter.resolvable;


import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.function.BiFunction;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ConfigurableConverter;
import cn.autobind.core.result.Result;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.StringUtils;


/**
 * 数值类型转换器：数据驱动的矩阵注册（源类型 × 目标类型），
 * 替代逐对手工展开的 82 个重复 lambda。
 * <p>结构分三层：</p>
 * <ol>
 * <li>数字目标提取器表：源归一化为 {@link Number} 后按目标类型提取（含各自的历史 scale 语义）</li>
 * <li>String 解析表：String 源无法统一归一化（parse 语义绑定目标类型，如 Byte.parseByte 的范围校验），按目标注册解析函数</li>
 * <li>Optional 目标构建：源归一化为包装类型后按空值转 empty</li>
 * </ol>
 * <p>空值语义单点收敛：primitive 目标零值、包装类目标 null、Optional 目标 empty；
 * Optional 源统一为 isPresent 后归一化为 Number 复用提取器。</p>
 *
 * @author houqq
 * @date: 2025年7月11日
 */
public class NumberConverter extends AbstractResolvableConverter {

    /**
     * 数字目标提取器表：Number 归一化值 → 目标类型实例。
     * scale 语义按现状保留：float 目标经 BigDecimal.setScale（历史行为），
     * double 目标不做 scale 处理（历史行为），BigDecimal 目标由 String/Optional 源各自处理
     */
    private static final Map<Class<?>, BiFunction<Number, ResolveConfig, Object>> NUMBER_TARGETS = new LinkedHashMap<>();

    static {
        NUMBER_TARGETS.put(Byte.class, (n, c) -> n.byteValue());
        NUMBER_TARGETS.put(byte.class, (n, c) -> n.byteValue());
        NUMBER_TARGETS.put(Short.class, (n, c) -> n.shortValue());
        NUMBER_TARGETS.put(short.class, (n, c) -> n.shortValue());
        NUMBER_TARGETS.put(Integer.class, (n, c) -> n.intValue());
        NUMBER_TARGETS.put(int.class, (n, c) -> n.intValue());
        NUMBER_TARGETS.put(Long.class, (n, c) -> n.longValue());
        NUMBER_TARGETS.put(long.class, (n, c) -> n.longValue());
        NUMBER_TARGETS.put(Float.class, NumberConverter::floatWithScale);
        NUMBER_TARGETS.put(float.class, NumberConverter::floatWithScale);
        NUMBER_TARGETS.put(Double.class, (n, c) -> n.doubleValue());
        NUMBER_TARGETS.put(double.class, (n, c) -> n.doubleValue());
        NUMBER_TARGETS.put(BigInteger.class, (n, c) -> BigInteger.valueOf(n.longValue()));
        NUMBER_TARGETS.put(BigDecimal.class, NumberConverter::bigDecimalFromNumber);
    }

    /**
     * String 解析表：parse 语义绑定目标类型（Byte.parseByte 有范围校验，统一 BigDecimal 解析会改变
     * 越界行为），无法归一化为 Number 桥，按目标类型注册；空值语义与现状对齐
     * （primitive 目标零值、包装目标 null），long/double 原始目标的空串行为统一为零值
     */
    private static final Map<Class<?>, ConfigurableConverter<String, Object>> STRING_TARGETS = new LinkedHashMap<>();

    static {
        STRING_TARGETS.put(Byte.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? null : Byte.parseByte(v));
        STRING_TARGETS.put(byte.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? null : Byte.parseByte(v));
        STRING_TARGETS.put(Short.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? null : Short.parseShort(v));
        STRING_TARGETS.put(short.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? null : Short.parseShort(v));
        STRING_TARGETS.put(Integer.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? null : Integer.parseInt(v));
        STRING_TARGETS.put(int.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? 0 : Integer.parseInt(v));
        STRING_TARGETS.put(Long.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? null : Long.parseLong(v));
        STRING_TARGETS.put(long.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? 0L : Long.parseLong(v));
        STRING_TARGETS.put(Float.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? null : Float.parseFloat(v));
        STRING_TARGETS.put(float.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? 0f : Float.parseFloat(v));
        STRING_TARGETS.put(Double.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? null : Double.parseDouble(v));
        STRING_TARGETS.put(double.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? 0d : Double.parseDouble(v));
        STRING_TARGETS.put(BigInteger.class, (v, c) -> StringUtils.isNullOrEmpty(v) ? null : new BigInteger(v));
        STRING_TARGETS.put(BigDecimal.class, NumberConverter::bigDecimalFromString);
    }

    /**
     * 单例声明置于静态表之后：构造器内的矩阵注册依赖 NUMBER_TARGETS/STRING_TARGETS 已完成初始化
     * （JVM 按源码顺序执行静态初始化）
     */
    public static NumberConverter instance = new NumberConverter();

    private NumberConverter() {
        registerNumberTargetMatrix();
        registerOptionalTargetMatrix();
    }

    /**
     * 数字目标矩阵注册：Number 源直接走提取器；
     * Optional 源归一化（isPresent 后 orElse 装箱为 Number）后复用同一提取器；
     * String 源走解析表。空值语义单点收敛：primitive 零值、包装 null。
     * targetType 循环变量为通配 Class&lt;?&gt;，lambda 先赋显式 Object 泛型再 castSafe 注册
     * （注册表本身为擦除存储，行为不受影响）
     */
    private void registerNumberTargetMatrix() {
        for (Map.Entry<Class<?>, BiFunction<Number, ResolveConfig, Object>> target : NUMBER_TARGETS.entrySet()) {
            Class<?> targetType = target.getKey();
            BiFunction<Number, ResolveConfig, Object> extractor = target.getValue();
            ConfigurableConverter<Object, Object> numberConverter =
                    (value, config) -> extractor.apply((Number) value, config);
            registerConfigurableConverter(Number.class, targetType, CastUtils.castSafe(numberConverter));
            ConfigurableConverter<Object, Object> optionalIntConverter =
                    (value, config) -> {
                        OptionalInt optional = (OptionalInt) value;
                        return extractFromOptional(
                                optional.isPresent() ? Integer.valueOf(optional.getAsInt()) : null, targetType, extractor, config);
                    };
            registerConfigurableConverter(OptionalInt.class, targetType, CastUtils.castSafe(optionalIntConverter));
            ConfigurableConverter<Object, Object> optionalLongConverter =
                    (value, config) -> {
                        OptionalLong optional = (OptionalLong) value;
                        return extractFromOptional(
                                optional.isPresent() ? Long.valueOf(optional.getAsLong()) : null, targetType, extractor, config);
                    };
            registerConfigurableConverter(OptionalLong.class, targetType, CastUtils.castSafe(optionalLongConverter));
            ConfigurableConverter<Object, Object> optionalDoubleConverter =
                    (value, config) -> {
                        OptionalDouble optional = (OptionalDouble) value;
                        return extractFromOptional(
                                optional.isPresent() ? Double.valueOf(optional.getAsDouble()) : null, targetType, extractor, config);
                    };
            registerConfigurableConverter(OptionalDouble.class, targetType, CastUtils.castSafe(optionalDoubleConverter));
            ConfigurableConverter<String, Object> stringConverter = STRING_TARGETS.get(targetType);
            if (stringConverter != null) {
                registerConfigurableConverter(String.class, targetType, CastUtils.castSafe(stringConverter));
            }
        }
    }

    /**
     * Optional 目标矩阵注册：OptionalInt/OptionalLong/OptionalDouble 各自接收
     * String/Number/互转共 5 类源，空值统一转 empty
     */
    private void registerOptionalTargetMatrix() {
        registerConfigurableConverter(Number.class, OptionalInt.class,
                (value, config) -> optionalInt(value == null ? null : value.intValue()));
        registerConfigurableConverter(String.class, OptionalInt.class,
                (value, config) -> optionalInt(StringUtils.isNullOrEmpty(value) ? null : Integer.parseInt(value)));
        registerConfigurableConverter(OptionalLong.class, OptionalInt.class,
                (value, config) -> optionalInt(!value.isPresent() ? null : (int) value.getAsLong()));
        registerConfigurableConverter(OptionalDouble.class, OptionalInt.class,
                (value, config) -> optionalInt(!value.isPresent() ? null : (int) value.getAsDouble()));
        registerConfigurableConverter(OptionalInt.class, OptionalInt.class, (value, config) -> value);

        registerConfigurableConverter(Number.class, OptionalLong.class,
                (value, config) -> optionalLong(value == null ? null : value.longValue()));
        registerConfigurableConverter(String.class, OptionalLong.class,
                (value, config) -> optionalLong(StringUtils.isNullOrEmpty(value) ? null : Long.parseLong(value)));
        registerConfigurableConverter(OptionalInt.class, OptionalLong.class,
                (value, config) -> optionalLong(!value.isPresent() ? null : (long) value.getAsInt()));
        registerConfigurableConverter(OptionalDouble.class, OptionalLong.class,
                (value, config) -> optionalLong(!value.isPresent() ? null : (long) value.getAsDouble()));
        registerConfigurableConverter(OptionalLong.class, OptionalLong.class, (value, config) -> value);

        registerConfigurableConverter(Number.class, OptionalDouble.class,
                (value, config) -> optionalDouble(value == null ? null : value.doubleValue()));
        registerConfigurableConverter(String.class, OptionalDouble.class,
                (value, config) -> optionalDouble(StringUtils.isNullOrEmpty(value) ? null : Double.parseDouble(value)));
        registerConfigurableConverter(OptionalLong.class, OptionalDouble.class,
                (value, config) -> optionalDouble(!value.isPresent() ? null : (double) value.getAsLong()));
        registerConfigurableConverter(OptionalInt.class, OptionalDouble.class,
                (value, config) -> optionalDouble(!value.isPresent() ? null : Double.valueOf(value.getAsInt())));
        registerConfigurableConverter(OptionalDouble.class, OptionalDouble.class, (value, config) -> value);
    }

    private static Object extractFromOptional(Number number, Class<?> targetType,
            BiFunction<Number, ResolveConfig, Object> extractor, ResolveConfig config) {
        // Optional 空值语义单点收敛：primitive 目标零值（写入字段可安全拆箱）、包装目标 null
        if (number == null) {
            return primitiveZero(targetType);
        }
        return extractor.apply(number, config);
    }

    private static Object primitiveZero(Class<?> targetType) {
        if (targetType == byte.class) {
            return (byte) 0;
        } else if (targetType == short.class) {
            return (short) 0;
        } else if (targetType == int.class) {
            return 0;
        } else if (targetType == long.class) {
            return 0L;
        } else if (targetType == float.class) {
            return 0f;
        } else if (targetType == double.class) {
            return 0d;
        }
        return null;
    }

    /**
     * Number → float：scale &gt; 0 时经 BigDecimal.setScale 后取 float（历史行为保留）
     */
    private static Float floatWithScale(Number number, ResolveConfig config) {
        if (config != null && config.scale() > 0) {
            BigDecimal decimal = BigDecimal.valueOf(number.doubleValue());
            return decimal.setScale(config.scale(), Optional.ofNullable(config.roundingMode()).orElse(RoundingMode.HALF_UP)).floatValue();
        }
        return number.floatValue();
    }

    /**
     * String → BigDecimal：scale &gt; 0 时 setScale（历史行为保留）
     */
    private static BigDecimal bigDecimalFromString(String value, ResolveConfig config) {
        if (StringUtils.isNullOrEmpty(value)) {
            return null;
        }
        BigDecimal decimal = new BigDecimal(value);
        if (config != null && config.scale() > 0) {
            return decimal.setScale(config.scale(), Optional.ofNullable(config.roundingMode()).orElse(RoundingMode.HALF_UP));
        }
        return decimal;
    }

    /**
     * Number → BigDecimal：scale &gt; 0 时经 BigDecimal.setScale 后返回（对齐 String→BigDecimal 的 scale 语义）。
     * 此前 Number→BigDecimal 不做 scale，导致 @AutoBindField(scale=n)/@AutoBindExcelField(scale=n) 对
     * Number 源（如 Excel 数值单元格）不生效；scale=0（默认）行为不变，仅 scale&gt;0 时舍入
     */
    private static BigDecimal bigDecimalFromNumber(Number number, ResolveConfig config) {
        BigDecimal decimal = BigDecimal.valueOf(number.doubleValue());
        if (config != null && config.scale() > 0) {
            return decimal.setScale(config.scale(), Optional.ofNullable(config.roundingMode()).orElse(RoundingMode.HALF_UP));
        }
        return decimal;
    }

    private static OptionalInt optionalInt(Integer value) {
        return value == null ? OptionalInt.empty() : OptionalInt.of(value);
    }

    private static OptionalLong optionalLong(Long value) {
        return value == null ? OptionalLong.empty() : OptionalLong.of(value);
    }

    private static OptionalDouble optionalDouble(Double value) {
        return value == null ? OptionalDouble.empty() : OptionalDouble.of(value);
    }

    /**
     * OptionalInt/OptionalLong/OptionalDouble 源按运行时类查表（注册键即运行时类型），
     * Number 源保持 Number.class 快捷键（避免 Integer 等子类的父类链回溯）
     */
    @Override
    protected <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config) {
        if (source == null) {
            return DefaultResult.successResult();
        }
        try {
            Class<?> targetCls = targetType.resolve();
            Class<?> sourceKey = source instanceof Number ? Number.class : source.getClass();
            ConfigurableConverter<Object, Object> converter =
                    CastUtils.castSafe(getConfigurableConverter(sourceKey, targetCls));
            if (converter == null) {
                throw new IllegalStateException("can not convert source to number");
            }
            Object target = converter.convert(source, config);
            return DefaultResult.successResult(CastUtils.castSafe(target));
        } catch (Exception e) {
            return DefaultResult.errorResult(e.getMessage());
        }
    }

}
