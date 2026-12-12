/**
 *
 */
package cn.autobind.core.converter.resolvable;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.config.EnumMatchMode;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.result.Result;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.type.Types;
import cn.autobind.core.utils.CastUtils;
import com.google.common.base.Strings;

import java.lang.reflect.Field;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;


/**
 * 枚举转换器，支持多种匹配模式（由 {@link ResolveConfig#enumMatchMode} 与
 * {@link ResolveConfig#enumValue} 配置，字段注解 {@code @AutoBindField} 优先）：
 * <ol>
 * <li>NAME：按枚举常量名称精确匹配（默认，向后兼容）</li>
 * <li>ORDINAL：源值为数字时按枚举序号匹配，越界返回转换错误</li>
 * <li>IGNORE_CASE：按枚举常量名称忽略大小写匹配</li>
 * <li>CUSTOM（enumValue 非空）：按目标枚举常量的指定字段值匹配（如数据库存储码），
 * 匹配失败时回退名称匹配</li>
 * </ol>
 * 非字符串源值（数字、枚举、其他对象）统一先转字符串再按上述模式匹配。
 *
 * @author houqq
 * @date: 2025年9月1日
 */
public class EnumConverter extends AbstractResolvableConverter {

    public static EnumConverter instance = new EnumConverter();

    /**
     * 枚举常量字段值缓存：enumClass + fieldName → 常量 → 字段值字符串
     */
    private static final ConcurrentHashMap<String, ConcurrentHashMap<String, Object>> ENUM_VALUE_CACHE = new ConcurrentHashMap<>();

    private EnumConverter() {

    }

    @Override
    protected <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config) {
        if (targetType == null || targetType.resolve() == null) {
            return DefaultResult.errorResult("target class can not be null");
        }
        if (source == null) {
            return DefaultResult.successResult();
        }
        Class<?> resolveClass = targetType.resolve();
        if (!resolveClass.isEnum()) {
            return DefaultResult.errorResult("target should be enum");
        }
        try {
            String sourceStr;
            if (source instanceof String) {
                sourceStr = (String) source;
            } else if (source instanceof Enum) {
                // 枚举源：按名称匹配（跨枚举类型时名称可能不同，保持原行为）
                sourceStr = ((Enum<?>) source).name();
            } else {
                Result<Object> childResult = convertToString(source, config);
                if (childResult.success()) {
                    sourceStr = String.valueOf(childResult.instance());
                } else {
                    throw new IllegalStateException("can not convert source to enum, no matched name");
                }
            }
            return findMatchedEnum(resolveClass, sourceStr, resolveEnumConfig(config));
        } catch (Exception e) {
            return DefaultResult.errorResult(e.getMessage());
        }
    }

    /**
     * 枚举匹配配置快照：匹配模式 + 自定义匹配字段名
     */
    private static final class EnumConfig {
        private final EnumMatchMode mode;
        private final String valueField;

        private EnumConfig(EnumMatchMode mode, String valueField) {
            this.mode = mode != null ? mode : EnumMatchMode.NAME;
            this.valueField = valueField;
        }
    }

    private EnumConfig resolveEnumConfig(ResolveConfig config) {
        if (config == null) {
            return new EnumConfig(EnumMatchMode.NAME, null);
        }
        EnumMatchMode mode = config.enumMatchMode();
        String valueField = config.enumValue();
        return new EnumConfig(mode, Strings.isNullOrEmpty(valueField) ? null : valueField);
    }

    private <T> Result<T> findMatchedEnum(Class<?> enumClass, String sourceStr, EnumConfig enumConfig) {
        // 自定义匹配字段优先：按枚举常量字段值匹配，失败回退名称匹配
        if (enumConfig.valueField != null) {
            Result<T> customResult = findMatchedByCustomValue(enumClass, sourceStr, enumConfig.valueField);
            if (customResult != null && customResult.success()) {
                return customResult;
            }
        }
        switch (enumConfig.mode) {
            case ORDINAL:
                return findMatchedByOrdinal(enumClass, sourceStr);
            case IGNORE_CASE:
                return findMatchedByIgnoreCase(enumClass, sourceStr);
            case NAME:
            default:
                return findMatchedByName(enumClass, sourceStr);
        }
    }

    private <T> Result<T> findMatchedByName(Class<?> enumClass, String name) {
        Enum<?>[] enums = (Enum<?>[]) enumClass.getEnumConstants();
        for (Enum<?> anEnum : enums) {
            if (Objects.equals(name, anEnum.name())) {
                return CastUtils.castSafe(DefaultResult.successResult(anEnum));
            }
        }
        throw new IllegalStateException("can not convert source to enum, no matched name");
    }

    private <T> Result<T> findMatchedByOrdinal(Class<?> enumClass, String sourceStr) {
        Enum<?>[] enums = (Enum<?>[]) enumClass.getEnumConstants();
        int ordinal;
        try {
            ordinal = Integer.parseInt(sourceStr.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("can not convert source to enum, ordinal source is not a number: " + sourceStr);
        }
        if (ordinal < 0 || ordinal >= enums.length) {
            throw new IllegalStateException("can not convert source to enum, ordinal out of bounds: " + ordinal);
        }
        return CastUtils.castSafe(DefaultResult.successResult(enums[ordinal]));
    }

    private <T> Result<T> findMatchedByIgnoreCase(Class<?> enumClass, String name) {
        Enum<?>[] enums = (Enum<?>[]) enumClass.getEnumConstants();
        for (Enum<?> anEnum : enums) {
            if (anEnum.name().equalsIgnoreCase(name)) {
                return CastUtils.castSafe(DefaultResult.successResult(anEnum));
            }
        }
        throw new IllegalStateException("can not convert source to enum, no matched name (ignore case)");
    }

    /**
     * 按枚举常量的自定义字段值匹配（如数据库存储码）。
     * 字段值统一转字符串比较；字段不存在或值不可转时返回 null，由调用方回退名称匹配。
     */
    private <T> Result<T> findMatchedByCustomValue(Class<?> enumClass, String sourceStr, String valueField) {
        try {
            ConcurrentHashMap<String, Object> valueMap = ENUM_VALUE_CACHE.computeIfAbsent(
                    enumClass.getName() + "#" + valueField, key -> new ConcurrentHashMap<>());
            Enum<?>[] enums = (Enum<?>[]) enumClass.getEnumConstants();
            for (Enum<?> anEnum : enums) {
                Object value = valueMap.computeIfAbsent(anEnum.name(), key -> readCustomValue(anEnum, valueField));
                if (value != null && Objects.equals(sourceStr, String.valueOf(value))) {
                    return CastUtils.castSafe(DefaultResult.successResult(anEnum));
                }
            }
        } catch (Exception e) {
            // 自定义字段读取失败：回退名称匹配
        }
        return null;
    }

    private Object readCustomValue(Enum<?> anEnum, String valueField) {
        try {
            Field field = anEnum.getClass().getDeclaredField(valueField);
            field.setAccessible(true);
            return field.get(anEnum);
        } catch (NoSuchFieldException e) {
            return null;
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private Result<Object> convertToString(Object source, ResolveConfig config) throws Exception {
        Result<Object> result = ResolvableConverters.getConverter(String.class).convert(source, Types.getType(String.class), config);
        if (!result.success()) {
            return DefaultResult.errorResult(result.resultMsg());
        } else {
            return DefaultResult.successResult(result.instance());
        }
    }

}