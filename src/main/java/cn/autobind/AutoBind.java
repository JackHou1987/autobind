package cn.autobind;

import cn.autobind.core.binder.DefaultResult;
import cn.autobind.core.spi.ConverterProvider;
import cn.autobind.core.type.TypeWrappers;
import cn.autobind.core.converter.EnumConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.*;
import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.utils.Constants;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;


/**
 * @ClassName: AutoBind
 * @Description: TODO
 * @author houqq
 * @date: 2025年7月10日
 */
public final class AutoBind {

    public static <T> Result<T> convert(Object source, Class<T> targetClass) {
        return convert(source, targetClass, null);
    }

    public static <T> Result<T> convert(Object source, Class<T> targetClass, ResolveConfig config) {
        if (targetClass == null) {
            throw new IllegalArgumentException("source or target type can not be null");
        }
        ResolvableConverter resolver = ResolvableConverters.getConverter(targetClass);
        return convert(resolver, source, TypeWrappers.getType(targetClass), config);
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

    public static <T> Result<T> convert(Object source, TypeReference<T> reference) {
        return convert(source, reference, null);
    }

    public static <T> Result<T> deepConvert(Object source, TypeReference<T> reference) {
        return convert(source, reference, ResolveConfig.create().deepSeek(true));
    }

    public static <T> Result<T> deepConvert(Object source, Class<T> targetClass) {
        return convert(source, targetClass, ResolveConfig.create().deepSeek(true));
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

    public static <T> Result<List<T>> convertToList(Object source, ResolveConfig config) {
        return convertToList(source, config);
    }

    public static <T> Result<List<T>> convertToList(Object source) {
        return convertToList(source, ResolveConfig.defaultConfig());
    }

    public static <T> Result<List<T>> convertToList(Object source, TypeReference<List<T>> typeReference) {
        return convertToList(source, typeReference, ResolveConfig.defaultConfig());
    }

    public static <T> Result<List<T>> convertToList(Object source, TypeReference<List<T>> typeReference, ResolveConfig config) {
        if (typeReference != null) {
            TypeWrapper typeWrapper = TypeWrappers.getType(TypeReference.class, typeReference.getClass());
            return convert(ResolvableConverters.getConverter(typeWrapper.getGeneric(0).resolve()), source, typeWrapper.getGeneric(0), config);
        } else {
            return convert(ResolvableConverters.getConverter(List.class), source, TypeWrappers.getType(List.class), config);
        }
    }

    public static Result<Number> convertToNumber(Object source) {
        return convert(source, Number.class);
    }

    public static Result<Character> convertToCharacter(Object source) {
        return convert(ResolvableConverters.getConverter(Character.class), source, TypeWrappers.getType(Character.class), ResolveConfig.defaultConfig());
    }

    public static Result<Date> convertToDate(Object source) {
        return convert(ResolvableConverters.getConverter(Date.class), source, TypeWrappers.getType(Date.class), ResolveConfig.defaultConfig());
    }

    public static Result<LocalDate> convertToLocalDate(Object source) {
        return convert(ResolvableConverters.getConverter(LocalDate.class), source, TypeWrappers.getType(LocalDate.class), ResolveConfig.defaultConfig());
    }

    public static Result<LocalDateTime> convertToLocalDateTime(Object source) {
        return convert(ResolvableConverters.getConverter(LocalDateTime.class), source, TypeWrappers.getType(LocalDateTime.class), ResolveConfig.defaultConfig());
    }

    public static Result<LocalTime> convertToLocalTime(Object source) {
        return convert(ResolvableConverters.getConverter(LocalTime.class), source, TypeWrappers.getType(LocalTime.class), ResolveConfig.defaultConfig());
    }

    public static Result<Object[]> convertToArray(Object source) {
        return convertToArray(source, null);
    }

    public static <T> Result<T[]> convertToArray(Object source, TypeReference<T[]> typeReference) {
        if (typeReference != null) {
            TypeWrapper typeWrapper = TypeWrappers.getType(TypeReference.class, typeReference.getClass());
            return convert(ResolvableConverters.getConverter(typeWrapper.getGeneric(0).resolve()), source, typeWrapper.getGeneric(0), ResolveConfig.defaultConfig());
        } else {
            return convert(ResolvableConverters.getConverter(Object[].class), source, TypeWrappers.getType(Object[].class), ResolveConfig.defaultConfig());
        }
    }

    public static Result<String> convertToString(Object object) {
        ResolvableConverter resolver = ResolvableConverters.getConverter(String.class);
        return convert(resolver, object, TypeWrappers.getType(String.class), ResolveConfig.defaultConfig());
    }

    public static Result<String> convertToString(Object object, ResolveConfig config) {
        ResolvableConverter resolver = ResolvableConverters.getConverter(String.class);
        return convert(resolver, object, TypeWrappers.getType(String.class), Optional.ofNullable(config).orElse(ResolveConfig.defaultConfig()));
    }

    public static <T> Result<T> convertToEnum(Class<T> enumClass, Object object) {
        if (enumClass == null || !enumClass.isEnum()) {
            return DefaultResult.successResult();
        }
        return convert(EnumConverter.instance, object, TypeWrappers.getType(enumClass), ResolveConfig.defaultConfig());
    }

    private static <T> Result<T> convert(ResolvableConverter resolver, Object source, TypeWrapper targetType, ResolveConfig config) {
        if (targetType == null) {
            throw new IllegalArgumentException("can not convert source to target: target type not found");
        }
        if (resolver == null) {
            throw new IllegalArgumentException("can not convert source to target: converter not found");
        }
        Result<T> result = resolver.convert(source, targetType, Optional.ofNullable(config).orElse(ResolveConfig.defaultConfig()));
        if (!result.success()) {
            return DefaultResult.errorResult(result.instance(), Constants.FAIL_CODE, result.resultMsg());
        } else {
            return DefaultResult.successResult(result.instance());
        }
    }

    public static <S, T> void registerConverter(Class<S> sourceType, Class<T> targetType, Converter<S, T> converter) {
        ConverterProvider.getInstance().registerSPIConverter(sourceType, targetType, converter);
    }

    public static AutoBindBuilder create() {
        return new AutoBindBuilder();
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


    public static BatchBuilder batch() {
        return new BatchBuilder();
    }

    public static class ConditionBuilder<S> {

        private final boolean condition;

        private S source;

        private ConditionBuilder(boolean condition) {
            this.condition = condition;
        }

        public ConditionResultBuilder<S> from(S source) {
            this.source = source;
            return new ConditionResultBuilder<>(this);
        }
    }

    public static class ConditionResultBuilder<S> {

        private final ConditionBuilder<S> conditionBuilder;

        private ConditionResultBuilder(ConditionBuilder<S> conditionBuilder) {
            this.conditionBuilder = conditionBuilder;
        }

        public <T> ConditionOtherwiseBuilder<T> to(Class<T> targetClass) {
            if (conditionBuilder.condition && conditionBuilder.source != null) {
                Result<T> result = AutoBind.convert(conditionBuilder.source, targetClass);
                if (result.success()) {
                    return new ConditionOtherwiseBuilder<>(result, false);
                } else {
                    return new ConditionOtherwiseBuilder<>(null, true);
                }
            } else {
                return new ConditionOtherwiseBuilder<>(null, true);
            }
        }
    }

    public static class ConditionOtherwiseBuilder<T> {

        private final Result<T> conditionResult;

        private final boolean needOtherwise;

        private ConditionOtherwiseBuilder(Result<T> conditionResult, boolean needOtherwise) {
            this.conditionResult = conditionResult;
            this.needOtherwise = needOtherwise;
        }

        public <S> Result<T> otherwise(S source, Class<T> targetClass) {
            if (needOtherwise) {
                return AutoBind.convert(source, targetClass);
            } else {
                return conditionResult;
            }
        }

    }

    public static class BatchBuilder {

        private Object source;

        private final Map<String, Class<?>> conversions = new HashMap<>();

        public BatchBuilder from(Object source) {
            this.source = source;
            return this;
        }

        public <T> BatchBuilder to(Class<T> targetClass, String resultKey) {
            conversions.put(resultKey, targetClass);
            return this;
        }

        public Map<String, Result<?>> execute() {
            Map<String, Result<?>> results = new HashMap<>();
            if (source != null) {
                for (Map.Entry<String, Class<?>> entry : conversions.entrySet()) {
                    Result<?> result = AutoBind.convert(source, entry.getValue());
                    results.put(entry.getKey(), result);
                }
            }
            return results;
        }
    }


    /**
     * AutoBindBuilder 流式构建器
     */
    public static class AutoBindBuilder {

        private final ResolveConfig config;

        private AutoBindBuilder() {
            this.config = ResolveConfig.defaultConfig();
        }

        public AutoBindBuilder dateFormat(String dateFormat) {
            config.format(dateFormat);
            return this;
        }

        public AutoBindBuilder scale(int scale) {
            config.scale(scale);
            return this;
        }

        public AutoBindBuilder roundingMode(RoundingMode roundingMode) {
            config.roundingMode(roundingMode);
            return this;
        }

        public AutoBindBuilder deepSeek(boolean deepSeek) {
            config.deepSeek(deepSeek);
            return this;
        }

        public AutoBindBuilder customConverter(Class<? extends Converter<?, ?>> converterClass) {
            config.customConverter(converterClass);
            return this;
        }

        public <S, T> Result<T> convert(S source, Class<T> targetClass) {
            return AutoBind.convert(source, targetClass, config);
        }

        public <S, T> Result<List<T>> convertToList(S source) {
            return AutoBind.convertToList(source, config);
        }

        public void failFast(boolean failFast) {
            config.failFast(failFast);
        }

        public ResolveConfig build() {
            return config;
        }
    }

}
