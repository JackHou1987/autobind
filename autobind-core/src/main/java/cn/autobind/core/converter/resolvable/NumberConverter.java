package cn.autobind.core.converter.resolvable;


import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ConfigurableConverter;
import cn.autobind.core.result.Result;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.StringUtils;


/**
 *   数值类型转换器
 * @author houqq
 * @date: 2025年7月11日
 */
public class NumberConverter extends AbstractResolvableConverter {

    public static NumberConverter instance = new NumberConverter();

    private NumberConverter() {
        registerConfigurableConverter(Number.class, Byte.class, (value, config) -> {
            if (value == null) {
                return null;
            } else {
                return value.byteValue();
            }
        });
        registerConfigurableConverter(Number.class, byte.class, (value, config) -> {
            if (value == null) {
                return null;
            } else {
                return value.byteValue();
            }
        });
        registerConfigurableConverter(String.class, Byte.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            } else {
                return Byte.parseByte(value);
            }

        });
        registerConfigurableConverter(String.class, byte.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            } else {
                return Byte.parseByte(value);
            }
        });
        registerConfigurableConverter(OptionalInt.class, Byte.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (byte) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalInt.class, byte.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (byte) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, Byte.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (byte) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, byte.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (byte) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, Byte.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (byte) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, byte.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (byte) value.orElse(0);
            }
        });
        registerConfigurableConverter(Number.class, Short.class, (value, config) -> {
            if (value == null) {
                return null;
            } else {
                return value.shortValue();
            }
        });
        registerConfigurableConverter(Number.class, short.class, (value, config) -> {
            if (value == null) {
                return null;
            } else {
                return value.shortValue();
            }
        });
        registerConfigurableConverter(String.class, Short.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            } else {
                return Short.parseShort(value);
            }
        });
        registerConfigurableConverter(String.class, short.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            } else {
                return Short.parseShort(value);
            }
        });
        registerConfigurableConverter(OptionalInt.class, Short.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (short) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, Short.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (short) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, Short.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (short) value.orElse(0);
            }
        });
        registerConfigurableConverter(Number.class, int.class, (value, config) -> {
            if (value == null) {
                return 0;
            } else {
                return value.intValue();
            }
        });
        registerConfigurableConverter(String.class, int.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return 0;
            } else {
                return Integer.parseInt(value);
            }
        });
        registerConfigurableConverter(Number.class, Integer.class, (value, config) -> {
            if (value == null) {
                return null;
            } else {
                return value.intValue();
            }
        });
        registerConfigurableConverter(String.class, Integer.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            } else {
                return Integer.parseInt(value);
            }
        });
        registerConfigurableConverter(OptionalInt.class, int.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0;
            } else {
                return value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalInt.class, Integer.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, int.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0;
            } else {
                return (int) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, Integer.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (int) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, int.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0;
            } else {
                return (int) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, Integer.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (int) value.orElse(0);
            }
        });
        registerConfigurableConverter(Number.class, long.class, (value, config) -> {
            if (value == null) {
                return 0L;
            } else {
                return value.longValue();
            }
        });
        registerConfigurableConverter(String.class, long.class, (value, config) -> {
            if (value == null) {
                return 0L;
            } else {
                return Long.parseLong(value);
            }
        });
        registerConfigurableConverter(Number.class, Long.class, (value, config) -> {
            if (value == null) {
                return null;
            } else {
                return value.longValue();
            }
        });
        registerConfigurableConverter(String.class, Long.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            } else {
                return Long.parseLong(value);
            }
        });
        registerConfigurableConverter(OptionalInt.class, long.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0L;
            } else {
                return (long) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalInt.class, Long.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (long) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, long.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0L;
            } else {
                return (long) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, Long.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0L;
            } else {
                return value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, long.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0L;
            } else {
                return (long) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, Long.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (long) value.orElse(0);
            }
        });
        registerConfigurableConverter(Number.class, float.class, (value, config) -> {
            if (value == null) {
                return 0f;
            } else {
                if (config != null && config.scale() > 0) {
                    BigDecimal decimal = BigDecimal.valueOf(value.doubleValue());
                    return decimal.setScale(config.scale(), Optional.ofNullable(config.roundingMode()).orElse(RoundingMode.HALF_UP)).floatValue();
                } else {
                    return value.floatValue();
                }
            }
        });
        registerConfigurableConverter(String.class, float.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return 0f;
            } else {
                return Float.parseFloat(value);
            }
        });
        registerConfigurableConverter(Number.class, Float.class, (value, config) -> {
            if (value == null) {
                return null;
            } else {
                if (config != null && config.scale() > 0) {
                    BigDecimal decimal = BigDecimal.valueOf(value.doubleValue());
                    return decimal.setScale(config.scale(), Optional.ofNullable(config.roundingMode()).orElse(RoundingMode.HALF_UP)).floatValue();
                } else {
                    return value.floatValue();
                }
            }
        });
        registerConfigurableConverter(String.class, Float.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            } else {
                return Float.parseFloat(value);
            }
        });
        registerConfigurableConverter(OptionalInt.class, float.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0f;
            } else {
                return (float) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalInt.class, Float.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (float) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, float.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0f;
            } else {
                return (float) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, Float.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (float) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, float.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0f;
            } else {
                return (float) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, Float.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (float) value.orElse(0);
            }
        });
        registerConfigurableConverter(Number.class, double.class, (value, config) -> {
            if (value == null) {
                return 0d;
            } else {
                return value.doubleValue();
            }
        });
        registerConfigurableConverter(String.class, double.class, (value, config) -> {
            if (value == null) {
                return 0d;
            } else {
                return Double.parseDouble(value);
            }
        });
        registerConfigurableConverter(Number.class, Double.class, (value, config) -> {
            if (value == null) {
                return null;
            } else {
                return value.doubleValue();
            }
        });
        registerConfigurableConverter(String.class, Double.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            } else {
                return Double.parseDouble(value);
            }
        });
        registerConfigurableConverter(OptionalInt.class, double.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0d;
            } else {
                return (double) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalInt.class, Double.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (double) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, double.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0d;
            } else {
                return (double) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalLong.class, Double.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return (double) value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, double.class, (value, config) -> {
            if (!value.isPresent()) {
                return 0d;
            } else {
                return value.orElse(0);
            }
        });
        registerConfigurableConverter(OptionalDouble.class, Double.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return value.orElse(0);
            }
        });
        registerConfigurableConverter(Number.class, BigInteger.class, (value, config) -> {
            if (value == null) {
                return null;
            } else {
                return BigInteger.valueOf(value.longValue());
            }
        });
        registerConfigurableConverter(String.class, BigInteger.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            } else {
                return new BigInteger(value);
            }
        });
        registerConfigurableConverter(OptionalInt.class, BigInteger.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return BigInteger.valueOf(value.orElse(0));
            }
        });
        registerConfigurableConverter(OptionalLong.class, BigInteger.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return BigInteger.valueOf(value.orElse(0));
            }
        });
        registerConfigurableConverter(OptionalDouble.class, BigInteger.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                return BigInteger.valueOf((long) value.orElse(0));
            }
        });
        registerConfigurableConverter(Number.class, BigDecimal.class, (value, config) -> {
            if (value == null) {
                return null;
            } else {
                return BigDecimal.valueOf(value.doubleValue());
            }
        });
        registerConfigurableConverter(String.class, BigDecimal.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return null;
            } else {
                if (config != null && config.scale() > 0) {
                    return new BigDecimal(value).setScale(config.scale(), Optional.ofNullable(config.roundingMode()).orElse(RoundingMode.HALF_UP));
                } else {
                    return new BigDecimal(value);
                }
            }
        });
        registerConfigurableConverter(OptionalInt.class, BigDecimal.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                if (config != null && config.scale() > 0) {
                    return BigDecimal.valueOf(value.orElse(0)).setScale(config.scale(), Optional.ofNullable(config.roundingMode()).orElse(RoundingMode.HALF_UP));
                } else {
                    return BigDecimal.valueOf(value.orElse(0));
                }
            }
        });
        registerConfigurableConverter(OptionalLong.class, BigDecimal.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                if (config != null && config.scale() > 0) {
                    return BigDecimal.valueOf(value.orElse(0)).setScale(config.scale(), Optional.ofNullable(config.roundingMode()).orElse(RoundingMode.HALF_UP));
                } else {
                    return BigDecimal.valueOf(value.orElse(0));
                }

            }
        });
        registerConfigurableConverter(OptionalDouble.class, BigDecimal.class, (value, config) -> {
            if (!value.isPresent()) {
                return null;
            } else {
                if (config != null && config.scale() > 0) {
                    return BigDecimal.valueOf(value.orElse(0)).setScale(config.scale(), Optional.ofNullable(config.roundingMode()).orElse(RoundingMode.HALF_UP));
                } else {
                    return BigDecimal.valueOf(value.orElse(0));
                }
            }
        });
        registerConfigurableConverter(String.class, OptionalInt.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return OptionalInt.empty();
            } else {
                return OptionalInt.of(Integer.parseInt(value));
            }
        });
        registerConfigurableConverter(Number.class, OptionalInt.class, (value, config) -> {
            if (value == null) {
                return OptionalInt.empty();
            } else {
                return OptionalInt.of(value.intValue());
            }
        });
        registerConfigurableConverter(OptionalLong.class, OptionalInt.class, (value, config) -> {
            if (!value.isPresent()) {
                return OptionalInt.empty();
            } else {
                return OptionalInt.of((int) value.orElse(0));
            }
        });
        registerConfigurableConverter(OptionalDouble.class, OptionalInt.class, (value, config) -> {
            if (!value.isPresent()) {
                return OptionalInt.empty();
            } else {
                return OptionalInt.of((int) value.orElse(0));
            }
        });
        registerConfigurableConverter(OptionalInt.class, OptionalInt.class, (value, config) -> {
            if (!value.isPresent()) {
                return OptionalInt.empty();
            } else {
                return value;
            }
        });
        registerConfigurableConverter(String.class, OptionalLong.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return OptionalLong.empty();
            } else {
                return OptionalLong.of(Long.parseLong(value));
            }
        });
        registerConfigurableConverter(Number.class, OptionalLong.class, (value, config) -> {
            if (value == null) {
                return OptionalLong.empty();
            } else {
                return OptionalLong.of(value.longValue());
            }
        });
        registerConfigurableConverter(OptionalInt.class, OptionalLong.class, (value, config) -> {
            if (!value.isPresent()) {
                return OptionalLong.empty();
            } else {
                return OptionalLong.of(value.orElse(0));
            }
        });
        registerConfigurableConverter(OptionalDouble.class, OptionalLong.class, (value, config) -> {
            if (!value.isPresent()) {
                return OptionalLong.empty();
            } else {
                return OptionalLong.of((long) value.orElse(0));
            }
        });
        registerConfigurableConverter(OptionalLong.class, OptionalLong.class, (value, config) -> {
            if (!value.isPresent()) {
                return OptionalLong.empty();
            } else {
                return value;
            }
        });
        registerConfigurableConverter(String.class, OptionalDouble.class, (value, config) -> {
            if (StringUtils.isNullOrEmpty(value)) {
                return OptionalDouble.empty();
            } else {
                return OptionalDouble.of(Double.parseDouble(value));
            }
        });
        registerConfigurableConverter(Number.class, OptionalDouble.class, (value, config) -> {
            if (value == null) {
                return OptionalDouble.empty();
            } else {
                return OptionalDouble.of(value.doubleValue());
            }
        });
        registerConfigurableConverter(OptionalLong.class, OptionalDouble.class, (value, config) -> {
            if (!value.isPresent()) {
                return OptionalDouble.empty();
            } else {
                return OptionalDouble.of(value.orElse(0));
            }
        });
        registerConfigurableConverter(OptionalInt.class, OptionalDouble.class, (value, config) -> {
            if (!value.isPresent()) {
                return OptionalDouble.empty();
            } else {
                return OptionalDouble.of(value.orElse(0));
            }
        });
        registerConfigurableConverter(OptionalDouble.class, OptionalDouble.class, (value, config) -> {
            if (!value.isPresent()) {
                return OptionalDouble.empty();
            } else {
                return value;
            }
        });
    }

    @Override
    protected <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config) {
        if (source == null) {
            return DefaultResult.successResult();
        }
        try {
            Class<?> targetCls = targetType.resolve();
            if (source instanceof Number) {
                ConfigurableConverter<Number, Object> converter = CastUtils.castSafe(getConfigurableConverter(Number.class, targetCls));
                if (converter == null) {
                    throw new IllegalStateException("can not convert source to number");
                }
                Object target = converter.convert((Number) source, config);
                return DefaultResult.successResult(CastUtils.castSafe(target));
            } else if (source instanceof String) {
                ConfigurableConverter<String, Object> converter = CastUtils.castSafe(getConfigurableConverter(String.class, targetCls));
                if (converter == null) {
                    throw new IllegalStateException("can not convert source to number");
                }
                Object target = converter.convert((String) source, config);
                return DefaultResult.successResult(CastUtils.castSafe(target));
            } else {
                ConfigurableConverter<Object, Object> converter = CastUtils.castSafe(getConfigurableConverter(source.getClass(), targetCls));
                if (converter == null) {
                    throw new IllegalStateException("can not convert source to number");
                } else {
                    Object target = converter.convert(source, config);
                    return DefaultResult.successResult(CastUtils.castSafe(target));
                }
            }
        } catch (Exception e) {
            return DefaultResult.errorResult(e.getMessage());
        }
    }

}
