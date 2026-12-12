/**
 *
 */
package cn.autobind.core.converter.resolvable;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.result.Result;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.type.Types;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.StringUtils;

import java.util.Objects;


/**
 * 枚举转换器，匹配优先级从高到低：
 * <ol>
 * <li>Number 源按 ordinal 序号定位（越界报错）
 * <li>名称精确匹配（原有行为）
 * <li>名称忽略大小写匹配（兼容 "active" 与枚举常量 ACTIVE）
 * <li>defaultValue 兜底：先按名称、再按序号定位
 * </ol>
 * @author houqq
 * @date: 2025年9月1日
 */
public class EnumConverter extends AbstractResolvableConverter {

    public static EnumConverter instance = new EnumConverter();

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
            // 序号转换：Number 源按 ordinal 定位；枚举名不可能是纯数字（Java 标识符限制），
            // 序号路径与名称路径互不冲突
            if (source instanceof Number) {
                return findEnumByOrdinal(resolveClass, ((Number) source).intValue());
            }
            if (source instanceof String) {
                return findMatchedEnum(resolveClass, (String) source, config);
            }
            Result<Object> childResult = convertToString(source, config);
            if (childResult.success()) {
                return findMatchedEnum(resolveClass, (String) childResult.instance(), config);
            } else {
                throw new IllegalStateException("can not convert source to enum, no matched name");
            }
        } catch (Exception e) {
            return DefaultResult.errorResult(e.getMessage());
        }
    }

    private <T> Result<T> findEnumByOrdinal(Class<?> enumClass, int ordinal) {
        Enum<?>[] enums = (Enum<?>[]) enumClass.getEnumConstants();
        if (ordinal < 0 || ordinal >= enums.length) {
            throw new IllegalStateException("can not convert source to enum, ordinal out of range: " + ordinal);
        }
        return castEnum(enums[ordinal]);
    }

    private <T> Result<T> findMatchedEnum(Class<?> enumClass, String name, ResolveConfig config) {
        Enum<?>[] enums = (Enum<?>[]) enumClass.getEnumConstants();
        // 1. 名称精确匹配（与原实现一致）
        for (Enum<?> anEnum : enums) {
            if (Objects.equals(name, anEnum.name())) {
                return castEnum(anEnum);
            }
        }
        // 2. 忽略大小写匹配
        for (Enum<?> anEnum : enums) {
            if (anEnum.name().equalsIgnoreCase(name)) {
                return castEnum(anEnum);
            }
        }
        // 3. defaultValue 兜底：与 source 字符串相同时不再重复查找；先按名称、再按序号
        String defaultValue = config == null ? null : config.defaultValue();
        if (!StringUtils.isNullOrEmpty(defaultValue) && !Objects.equals(defaultValue, name)) {
            for (Enum<?> anEnum : enums) {
                if (Objects.equals(defaultValue, anEnum.name())) {
                    return castEnum(anEnum);
                }
            }
            Integer ordinal = parseOrdinal(defaultValue);
            if (ordinal != null && ordinal >= 0 && ordinal < enums.length) {
                return castEnum(enums[ordinal]);
            }
        }
        throw new IllegalStateException("can not convert source to enum, no matched name");
    }

    private Integer parseOrdinal(String value) {
        if (StringUtils.isNullOrEmpty(value)) {
            return null;
        }
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) < '0' || value.charAt(i) > '9') {
                return null;
            }
        }
        return Integer.valueOf(value);
    }

    private <T> Result<T> castEnum(Enum<?> value) {
        return CastUtils.castSafe(DefaultResult.successResult(value));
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
