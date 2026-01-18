package cn.autobind.api;

import cn.autobind.core.mapper.DefaultResult;
import cn.autobind.core.mapper.ExecutableResult;
import cn.autobind.core.spi.ConverterProvider;
import cn.autobind.core.type.TypeWrappers;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.*;
import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.Constants;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;


/**
 * @author houqq
 * @version 1.0.0
 * @description 自定义转换工具
 * @date 2026/01/11
 */
public final class AutoBind {

    public static <T> Result<T> convert(Object source, Class<T> targetClass) {
        return convert(source, targetClass, null);
    }

    public static <T> T safeConvert(Object source, Class<T> targetClass) {
        try {
            return convert(source, targetClass).instance();
        } catch (Exception e) {
            return null;
        }
    }

    public static <T> Result<T> convert(Object source, Class<T> targetClass, ResolveConfig config) {
        if (targetClass == null) {
            throw new IllegalArgumentException("source or target type can not be null");
        }
        ResolvableConverter converter = ResolvableConverters.getConverter(targetClass);
        return convert(converter, source, TypeWrappers.getType(targetClass), config);
    }

    public static <T> Result<T> safeConvert(Object source, Class<T> targetClass, ResolveConfig config) {
        try {
            return convert(source, targetClass, config);
        } catch (Exception e) {
            return null;
        }
    }

    public static <T> Result<T> convert(Object source, TypeReference<T> reference, ResolveConfig config) {
        if (reference == null) {
            throw new IllegalArgumentException("source or reference type can not be null");
        }
        TypeWrapper targetType = TypeWrappers.getType(TypeReference.class, reference.getClass());
        if (targetType.getGeneric(0) == null) {
            throw new IllegalStateException("reference generic type can not be null");
        }
        Class<?> targetCls = targetType.getGeneric(0).resolve();
        if (targetCls == null) {
            throw new IllegalStateException("target type can not be null");
        }
        ResolvableConverter resolver = ResolvableConverters.getConverter(targetCls);
        return convert(resolver, source, targetType.getGeneric(0), config);
    }

    public static <T> T safeConvert(Object source, TypeReference<T> reference, ResolveConfig config) {
        try {
            return convert(source, reference, config).instance();
        } catch (Exception e) {
            return null;
        }
    }

    public static <T> Result<T> convert(Object source, TypeReference<T> reference) {
        return convert(source, reference, null);
    }

    public static <T> T safeConvert(Object source, TypeReference<T> reference) {
        try {
            return convert(source, reference).instance();
        } catch (Exception e) {
            return null;
        }
    }

    public static <T> Result<T> deepConvert(Object source, TypeReference<T> reference) {
        return convert(source, reference, ResolveConfig.create().deepSeek(true));
    }

    public static <T> Result<T> deepConvert(Object source, Class<T> targetClass) {
        return convert(source, targetClass, ResolveConfig.create().deepSeek(true));
    }

    public static <T> Result<T> deepFastConvert(Object source, Class<T> targetClass) {
        return convert(source, targetClass, ResolveConfig.create().deepSeek(true).fastMode(true));
    }

    public static <S> Result<Map<String, Object>> beanToMap(S source) {
        return convert(source, new TypeReference<Map<String, Object>>() {}, ResolveConfig.defaultConfig());
    }

    public static <T> Result<T> mapToBean(Map<String, Object> map, Class<T> targetClass) {
        return mapToBean(map, targetClass, ResolveConfig.defaultConfig());
    }

    public static <T> Result<T> mapToBean(Map<String, Object> map, Class<T> targetClass, ResolveConfig config) {
        return convert(map, targetClass, config);
    }

    public static <S> Result<Map<String, Object>> beanToMap(S source, ResolveConfig config) {
        return convert(source, new TypeReference<Map<String, Object>>() {}, config);
    }

    public static List<Object> convertToList(Object source) {
        return convertToList(source, null);
    }

    public static <T> List<T> convertToList(Object source, TypeReference<List<T>> typeReference) {
        if (typeReference != null) {
            return convert(source, typeReference, ResolveConfig.create().failFast(true)).instance();
        } else {
            return CastUtils.castSafe(convert(ResolvableConverters.getConverter(List.class), source, TypeWrappers.getType(List.class), ResolveConfig.create().failFast(true)).instance());
        }
    }

    public static Long convertToLong(Object source) {
        return convert(source, Long.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static Integer convertToInteger(Object source) {
        return convert(source, Integer.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static Float convertToFloat(Object source) {
        return convert(source, Float.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static BigDecimal convertToBigDecimal(Object source) {
        return convert(source, BigDecimal.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static Double convertToDouble(Object source) {
        return convert(source, Double.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static Short convertToShort(Object source) {
        return convert(source, Short.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static Byte convertToByte(Object source) {
        return convert(source, Byte.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static Character convertToCharacter(Object source) {
        return convert(source, Character.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static Date convertToDate(Object source) {
        return convert(source, Date.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static LocalDate convertToLocalDate(Object source) {
        return convert(source, LocalDate.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static LocalDateTime convertToLocalDateTime(Object source) {
        return convert(source, LocalDateTime.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static LocalTime convertToLocalTime(Object source) {
        return convert(source, LocalTime.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static Object[] convertToArray(Object source) {
        return convertToArray(source, null);
    }

    public static <T> T[] convertToArray(Object source, TypeReference<T[]> typeReference) {
        if (typeReference != null) {
            return convert(source, typeReference, ResolveConfig.create().failFast(true)).instance();
        } else {
            return CastUtils.castSafe(convert(ResolvableConverters.getConverter(Object[].class), source, TypeWrappers.getType(Object[].class), ResolveConfig.create().failFast(true)).instance());
        }
    }

    public static String convertToString(Object object) {
        return convert(object, String.class, ResolveConfig.create().failFast(true)).instance();
    }

    public static <T> T convertToEnum(Object source, Class<T> enumClass) {
        if (enumClass == null || !enumClass.isEnum()) {
            return null;
        }
        return convert(source, enumClass, ResolveConfig.create().failFast(true)).instance();
    }

    private static <T> Result<T> convert(ResolvableConverter converter, Object source, TypeWrapper targetType, ResolveConfig config) {
        if (targetType == null) {
            throw new IllegalArgumentException("can not convert source to target: target type not found");
        }
        if (converter == null) {
            throw new IllegalArgumentException("can not convert source to target: converter not found");
        }
        Result<T> result = converter.convert(source, targetType, Optional.ofNullable(config).orElse(ResolveConfig.defaultConfig()));
        if (!result.success()) {
            return DefaultResult.errorResult(result.instance(), Constants.FAIL_CODE, result.resultMsg());
        } else {
            return DefaultResult.successResult(result.instance());
        }
    }

    public static <T> Result<CompletableFuture<T>> convertAsync(Object source, Class<T> targetClass) {
        return new ExecutableResult<>(() -> DefaultResult.successResult(CompletableFuture.supplyAsync(() -> AutoBind.convert(source, targetClass).instance())));
    }

    public static <S, T> void registerConverter(Class<S> sourceType, Class<T> targetType, Converter<S, T> converter) {
        ConverterProvider.getInstance().registerSPIConverter(sourceType, targetType, converter);
    }

    public static AutoBindBuilder create() {
        return new AutoBindBuilder();
    }

    public static BatchBuilder batch() {
        return new BatchBuilder();
    }

    /**
     * 条件转换器
     *
     * <pre>{@code
     * UserVO vo = AutoBind.when(user.getAge() >= 18)
     *     .convert(user, AdultVO.class)
     *     .otherwise(user, MinorVO.class);
     * }</pre>
     */
    public static <S> ConditionBuilder<S> when(boolean condition) {
        return new ConditionBuilder<>(condition);
    }

}
