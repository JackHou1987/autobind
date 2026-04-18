package cn.autobind.api;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.result.ExecutableResult;
import cn.autobind.core.result.Result;
import cn.autobind.core.converter.spi.ConverterProvider;
import cn.autobind.core.type.Types;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.*;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.excel.ExcelReader;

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

    public static <T> T convert(Object source, Class<T> targetClass) {
        return convert(source, targetClass, null);
    }

    public static <T> T convert(Object source, Class<T> targetClass, ResolveConfig config) {
        if (targetClass == null) {
            throw new IllegalArgumentException("source or target type can not be null");
        }
        return CastUtils.castSafe(doConvert(ResolvableConverters.getConverter(targetClass), source, Types.getType(targetClass), config).instance());
    }

    public static <T> T convert(Object source, TypeReference<T> reference, ResolveConfig config) {
        if (reference == null) {
            throw new IllegalArgumentException("source or reference type can not be null");
        }
        TypeInfo targetType = Types.getType(TypeReference.class, reference.getClass());
        if (targetType.getGeneric(0) == null) {
            throw new IllegalStateException("reference generic type can not be null");
        }
        Class<?> targetCls = targetType.getGeneric(0).resolve();
        if (targetCls == null) {
            throw new IllegalStateException("target type can not be null");
        }
        return CastUtils.castSafe(doConvert(ResolvableConverters.getConverter(targetCls), source, targetType.getGeneric(0), config).instance());
    }

    public static <T> T convert(Object source, TypeReference<T> reference) {
        return convert(source, reference, null);
    }

    public static <T> Result<T> safeConvert(Object source, Class<T> targetClass) {
        return safeConvert(source, targetClass, null);
    }

    public static <T> Result<T> safeConvert(Object source, Class<T> targetClass, ResolveConfig resolveConfig) {
        return doConvert(ResolvableConverters.getConverter(targetClass), source, Types.getType(targetClass), Optional.ofNullable(resolveConfig).orElse(ResolveConfigs.defaultConfig().enableFailFast()));
    }

    public static <T> Result<T> safeConvert(Object source, TypeReference<T> reference, ResolveConfig config) {
        if (reference == null) {
            throw new IllegalArgumentException("source or reference type can not be null");
        }
        TypeInfo targetType = Types.getType(TypeReference.class, reference.getClass());
        if (targetType.getGeneric(0) == null) {
            throw new IllegalStateException("reference generic type can not be null");
        }
        Class<?> targetCls = targetType.getGeneric(0).resolve();
        if (targetCls == null) {
            throw new IllegalStateException("target type can not be null");
        }
        return doConvert(ResolvableConverters.getConverter(targetCls), source, targetType.getGeneric(0), Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig()).enableFailFast());
    }

    public static <T> Result<T> safeConvert(Object source, TypeReference<T> reference) {
        return safeConvert(source, reference, ResolveConfigs.defaultConfig());
    }

    public static <T> Result<T> deepConvert(Object source, TypeReference<T> reference) {
        return safeConvert(source, reference, ResolveConfigs.defaultConfig().enableDeepSeek());
    }

    public static <T> Result<T> deepConvert(Object source, Class<T> targetClass) {
        return safeConvert(source, targetClass, ResolveConfigs.defaultConfig().enableDeepSeek());
    }

    public static <T> Result<T> deepFastConvert(Object source, Class<T> targetClass) {
        return safeConvert(source, targetClass, ResolveConfigs.defaultConfig().enableDeepSeek().enableFastMode());
    }

    public static <S> Map<String, Object> beanToMap(S source) {
        return convert(source, new TypeReference<Map<String, Object>>() {}, ResolveConfigs.defaultConfig());
    }

    public static <T> T mapToBean(Map<String, Object> map, Class<T> targetClass) {
        return convert(map, targetClass, ResolveConfigs.defaultConfig());
    }

    public static <T> T mapToBean(Map<String, Object> map, Class<T> targetClass, ResolveConfig config) {
        return convert(map, targetClass, config);
    }

    public static <S> Map<String, Object> beanToMap(S source, ResolveConfig config) {
        return convert(source, new TypeReference<Map<String, Object>>() {}, config);
    }

    public static List<Object> convertToList(Object source) {
        return convertToList(source, null);
    }

    public static <T> List<T> convertToList(Object source, TypeReference<List<T>> typeReference) {
        if (typeReference != null) {
            return convert(source, typeReference, ResolveConfigs.defaultConfig().enableFailFast());
        } else {
            return CastUtils.castSafe(doConvert(ResolvableConverters.getConverter(List.class), source, Types.getType(List.class), ResolveConfigs.defaultConfig().enableFailFast()).instance());
        }
    }

    public static <T> List<T> convertToList(Object source, TypeReference<List<T>> typeReference, ResolveConfig config) {
        if (typeReference != null) {
            return convert(source, typeReference, Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig()).enableFailFast());
        } else {
            return CastUtils.castSafe(doConvert(ResolvableConverters.getConverter(List.class), source, Types.getType(List.class), Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig()).enableFailFast()).instance());
        }
    }

    public static Long convertToLong(Object source) {
        return convert(source, Long.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static Integer convertToInteger(Object source) {
        return convert(source, Integer.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static Float convertToFloat(Object source) {
        return convert(source, Float.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static BigDecimal convertToBigDecimal(Object source) {
        return convert(source, BigDecimal.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static Double convertToDouble(Object source) {
        return convert(source, Double.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static Short convertToShort(Object source) {
        return convert(source, Short.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static Byte convertToByte(Object source) {
        return convert(source, Byte.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static Character convertToCharacter(Object source) {
        return convert(source, Character.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static Date convertToDate(Object source) {
        return convert(source, Date.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static LocalDate convertToLocalDate(Object source) {
        return convert(source, LocalDate.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static LocalDateTime convertToLocalDateTime(Object source) {
        return convert(source, LocalDateTime.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static LocalTime convertToLocalTime(Object source) {
        return convert(source, LocalTime.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static Object[] convertToArray(Object source) {
        return convertToArray(source, null);
    }

    public static <T> T[] convertToArray(Object source, TypeReference<T[]> typeReference) {
        if (typeReference != null) {
            return convert(source, typeReference, ResolveConfigs.defaultConfig().enableFailFast());
        } else {
            return CastUtils.castSafe(doConvert(ResolvableConverters.getConverter(Object[].class), source, Types.getType(Object[].class), ResolveConfigs.defaultConfig().enableFailFast()).instance());
        }
    }

    public static String convertToString(Object object) {
        return convert(object, String.class, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static <T> T convertToEnum(Object source, Class<T> enumClass) {
        if (enumClass == null || !enumClass.isEnum()) {
            return null;
        }
        return convert(source, enumClass, ResolveConfigs.defaultConfig().enableFailFast());
    }

    public static <T> List<T> excelConvert(String excelPath, TypeReference<List<T>> typeReference) {
        ResolveConfig config = ResolveConfigs.defaultConfig();
        config.setCustomConverter(ExcelReader.class);
        List<Map<String, Object>> excelContents = AutoBind.convertToList(excelPath, new TypeReference<List<Map<String, Object>>>() {}, config);
        return AutoBind.convertToList(excelContents, typeReference);
    }

    private static <T> Result<T> doConvert(ResolvableConverter converter, Object source, TypeInfo targetType, ResolveConfig config) {
        if (targetType == null) {
            throw new IllegalArgumentException("can not convert source to target: target type not found");
        }
        if (converter == null) {
            if (config != null && config.failFast()) {
                throw new IllegalArgumentException("can not convert source to target: converter not found");
            } else {
                return DefaultResult.errorResult("can not convert source to target: converter not found");
            }
        }
        Result<T> result = converter.convert(source, targetType, Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig()));
        if (!result.success()) {
            return DefaultResult.errorResult(result.instance(), result.resultMsg());
        } else {
            return DefaultResult.successResult(result.instance());
        }
    }

    public static <T> Result<CompletableFuture<T>> convertAsync(Object source, Class<T> targetClass) {
        return new ExecutableResult<>(() -> DefaultResult.successResult(CompletableFuture.supplyAsync(() -> AutoBind.convert(source, targetClass))));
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
