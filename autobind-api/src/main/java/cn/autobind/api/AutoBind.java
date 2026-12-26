package cn.autobind.api;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.config.AutoBindResolveConfig;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.mapper.AbstractBeanMapper;
import cn.autobind.core.mapper.BeanMapper;
import cn.autobind.core.mapper.BeanMappers;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.result.ExecutableResult;
import cn.autobind.core.result.Result;
import cn.autobind.core.converter.spi.ConverterProvider;
import cn.autobind.core.type.Types;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.*;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;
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
        // failFast 默认关闭：safeConvert 语义为失败返回错误 Result 而非抛异常
        // （README 承诺"转换失败不抛异常"；用户可显式传入 withFailFast() 的配置切换为抛异常模式）
        return doConvert(ResolvableConverters.getConverter(targetClass), source, Types.getType(targetClass), Optional.ofNullable(resolveConfig).orElse(ResolveConfigs.defaultConfig()));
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
        // failFast 默认关闭：与 safeConvert(Class) 语义一致，失败返回错误 Result 而非抛异常
        return doConvert(ResolvableConverters.getConverter(targetCls), source, targetType.getGeneric(0), Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig()));
    }

    public static <T> Result<T> safeConvert(Object source, TypeReference<T> reference) {
        return safeConvert(source, reference, ResolveConfigs.defaultConfig());
    }

    public static <T> Result<T> deepConvert(Object source, TypeReference<T> reference) {
        return safeConvert(source, reference, ResolveConfigs.defaultConfig().withDeepSeek());
    }

    public static <T> Result<T> deepConvert(Object source, Class<T> targetClass) {
        return safeConvert(source, targetClass, ResolveConfigs.defaultConfig().withDeepSeek());
    }

    public static <S> Map<String, Object> beanToMap(S source) {
        return doBeanToMap(source, null);
    }

    public static <T> T mapToBean(Map<String, Object> map, Class<T> targetClass) {
        return convert(map, targetClass, ResolveConfigs.defaultConfig());
    }

    public static <T> T mapToBean(Map<String, Object> map, Class<T> targetClass, ResolveConfig config) {
        return convert(map, targetClass, config);
    }

    public static <S> Map<String, Object> beanToMap(S source, ResolveConfig config) {
        return doBeanToMap(source, config);
    }

    /**
     * bean→map 直转：
     * Map&lt;String, Object&gt; 语义下 MapConverter 的逐对转换（String→String、Object→Object）
     * 均为直传，"直线生成中间 map → 逐对 Result 包装复制进结果 map"的双程等价冗余，
     * 直接使用 bean→map 直线 mapper 输出并按原语义渲染 source 侧格式化属性。
     * 默认配置热路径走 mapper 二级缓存（零 cacheKey/指纹计算）；
     * 非 JavaBean 源（如 Map/集合，无 getter 字段语义）回退原 TypeReference→MapConverter 路径
     */
    private static <S> Map<String, Object> doBeanToMap(S source, ResolveConfig config) {
        if (source == null) {
            return Collections.emptyMap();
        }
        if (!TypeUtils.isJavaBeanClass(source.getClass())) {
            return convert(source, new TypeReference<Map<String, Object>>() {},
                    Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig()));
        }
        Map<String, Object> result;
        if (config == null) {
            // 默认配置热路径：mapper 按 sourceClass 二级缓存复用
            BeanMapper<Object> mapper = CastUtils.castSafe(BeanMappers.getBeanToMapMapper(source.getClass()));
            result = mapper.beanToMap(source);
        } else {
            // 自定义配置：走 getMapper 原路径保证配置取值入缓存键
            BeanMapper<Object> mapper = CastUtils.castSafe(
                    BeanMappers.getMapper(source.getClass(), Types.getType(Map.class), config));
            result = mapper.beanToMap(source);
        }
        // source 侧格式化渲染与原 MapConverter 路径一致（config 为 null 时仅按注解渲染）
        AbstractBeanMapper.renderSourceFieldAnnotations(source, result, config);
        return result;
    }

    public static List<Object> convertToList(Object source) {
        return convertToList(source, null);
    }

    public static <T> List<T> convertToList(Object source, TypeReference<List<T>> typeReference) {
        if (typeReference != null) {
            return convert(source, typeReference, ResolveConfigs.defaultConfig().withFailFast());
        } else {
            return CastUtils.castSafe(doConvert(ResolvableConverters.getConverter(List.class), source, Types.getType(List.class), ResolveConfigs.defaultConfig().withFailFast()).instance());
        }
    }

    public static <T> List<T> convertToList(Object source, TypeReference<List<T>> typeReference, ResolveConfig config) {
        if (typeReference != null) {
            return convert(source, typeReference, Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig()).withFailFast());
        } else {
            return CastUtils.castSafe(doConvert(ResolvableConverters.getConverter(List.class), source, Types.getType(List.class), Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig()).withFailFast()).instance());
        }
    }

    public static Long convertToLong(Object source) {
        return convert(source, Long.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static Integer convertToInteger(Object source) {
        return convert(source, Integer.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static Float convertToFloat(Object source) {
        return convert(source, Float.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static BigDecimal convertToBigDecimal(Object source) {
        return convert(source, BigDecimal.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static Double convertToDouble(Object source) {
        return convert(source, Double.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static Short convertToShort(Object source) {
        return convert(source, Short.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static Byte convertToByte(Object source) {
        return convert(source, Byte.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static Character convertToCharacter(Object source) {
        return convert(source, Character.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static Date convertToDate(Object source) {
        return convert(source, Date.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static LocalDate convertToLocalDate(Object source) {
        return convert(source, LocalDate.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static LocalDateTime convertToLocalDateTime(Object source) {
        return convert(source, LocalDateTime.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static LocalTime convertToLocalTime(Object source) {
        return convert(source, LocalTime.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static Object[] convertToArray(Object source) {
        return convertToArray(source, null);
    }

    public static <T> T[] convertToArray(Object source, TypeReference<T[]> typeReference) {
        if (typeReference != null) {
            return convert(source, typeReference, ResolveConfigs.defaultConfig().withFailFast());
        } else {
            return CastUtils.castSafe(doConvert(ResolvableConverters.getConverter(Object[].class), source, Types.getType(Object[].class), ResolveConfigs.defaultConfig().withFailFast()).instance());
        }
    }

    public static String convertToString(Object object) {
        return convert(object, String.class, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static <T> T convertToEnum(Object source, Class<T> enumClass) {
        if (enumClass == null || !enumClass.isEnum()) {
            return null;
        }
        return convert(source, enumClass, ResolveConfigs.defaultConfig().withFailFast());
    }

    public static <T> List<T> excelConvert(String excelPath, TypeReference<List<T>> typeReference) {
        ResolveConfig config = ResolveConfigs.defaultConfig();
        config.withCustomConverter(ExcelReader.class);
        List<Map<String, Object>> excelContents = AutoBind.convertToList(excelPath, new TypeReference<List<Map<String, Object>>>() {}, config);
        return AutoBind.convertToList(excelContents, typeReference);
    }

    private static <T> Result<T> doConvert(ResolvableConverter converter, Object source, TypeInfo targetType, ResolveConfig config) {
        if (targetType == null) {
            throw new IllegalArgumentException("can not convert source to target: target type not found");
        }
        ResolveConfig effectiveConfig = Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig());
        // 目标无内置转换器（如不可变类：无 setter/无无参构造器，isJavaBeanClass=false）时回退
        // 自定义转换器与 SPI——此前直接短路致 registerConverter 注册的转换器不可达，
        // 编程式转换不可变类成为不可能。优先级与 AbstractResolvableConverter.convert 一致：
        // config.customConverter > SPI（registerConverter）> 内置转换器
        if (converter == null) {
            if (source != null) {
                if (effectiveConfig.customConverter() != null) {
                    Converter<Object, T> customConverter = CastUtils.castSafe(effectiveConfig.customConverter());
                    return DefaultResult.successResult(customConverter.convert(source));
                }
                Converter<Object, T> spiConverter = CastUtils.castSafe(
                        ConverterProvider.getInstance().getSPIConverter(source.getClass(), targetType.resolve()));
                if (spiConverter != null) {
                    return DefaultResult.successResult(spiConverter.convert(source));
                }
            }
            if (effectiveConfig.failFast()) {
                throw new IllegalArgumentException("can not convert source to target: converter not found");
            } else {
                return DefaultResult.errorResult("can not convert source to target: converter not found");
            }
        }
        Result<T> result = converter.convert(source, targetType, effectiveConfig);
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

    /**
     * 配置入口：返回默认配置实例，配合 with* 链式方法构建转换配置。
     *
     * <p>门面收口：用户配置无需 import {@code cn.autobind.core.config.ResolveConfigs}，
     * 仅需 {@code AutoBind.config().withScale(2)} 即可：</p>
     * <pre>{@code
     * Target target = AutoBind.convert(source, Target.class, AutoBind.config().withScale(2));
     * }</pre>
     *
     * @return 默认配置实例（可链式 with* 配置）
     */
    public static AutoBindResolveConfig config() {
        return ResolveConfigs.defaultConfig();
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
