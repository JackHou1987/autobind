package cn.autobind.core.converter.resolvable;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.temporal.TemporalAccessor;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.stream.Collectors;

import cn.autobind.core.*;
import cn.autobind.core.config.AutoBindResolveConfig;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ConfigurableConverter;
import cn.autobind.core.converter.normal.URLConverter;
import cn.autobind.core.converter.normal.Base64Converter;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.result.Result;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;
import cn.autobind.core.utils.StringUtils;
import cn.autobind.core.AutoBindField.Formatter;


/**
 * string对象转换器
 * @author houqq
 * @date: 2025年7月16日
 */
public class StringConverter extends AbstractResolvableConverter {

    public static StringConverter instance = new StringConverter();

    private StringConverter() {
        registerConfigurableConverter(Date.class, String.class, (value, config) -> {
            if (!StringUtils.isNullOrEmpty(config.dateFormat())) {
                return CastUtils.castSafe(CastUtils.formatDate(value, config.dateFormat()));
            } else {
                return CastUtils.toString(value);
            }
        });
        registerConfigurableConverter(Calendar.class, String.class, (value, config) -> {
            if (!StringUtils.isNullOrEmpty(config.dateFormat())) {
                return CastUtils.castSafe(CastUtils.formatDate(value.getTime(), config.dateFormat()));
            } else {
                return String.valueOf(value);
            }
        });
        registerConfigurableConverter(TemporalAccessor.class, String.class, (value, config) -> {
            if (!StringUtils.isNullOrEmpty(config.dateFormat())) {
                return CastUtils.formatter(config.dateFormat()).format(value);
            } else {
                return String.valueOf(value);
            }
        });
        registerConfigurableConverter(File.class, String.class, (value, config)-> {
            if (!(config instanceof AutoBindResolveConfig)) {
                return value.getPath();
            }
            AutoBindResolveConfig autoBindResolveConfig = (AutoBindResolveConfig) config;
            if (autoBindResolveConfig.formatter() == Formatter.ABSOLUTE_PATH) {
                return value.getAbsolutePath();
            } else {
                return value.getPath();
            }
        });
        registerConfigurableConverter(Number.class, String.class, (value, config)-> {
            if (!StringUtils.isNullOrEmpty(config.decimalFormat())) {
                return CastUtils.decimalFormat(value, config.decimalFormat());
            }
            if (!(config instanceof AutoBindResolveConfig)) {
                return String.valueOf(value);
            }
            AutoBindResolveConfig autoBindResolveConfig = (AutoBindResolveConfig) config;
            if (autoBindResolveConfig.formatter() == Formatter.CURRENCY_FORMAT) {
                return NumberFormat.getCurrencyInstance().format(value);
            } else if (autoBindResolveConfig.formatter() == Formatter.BINARY) {
                return CastUtils.toBinary(value);
            } else if (autoBindResolveConfig.formatter() == Formatter.OCT) {
                return CastUtils.toOctal(value);
            } else if (autoBindResolveConfig.formatter() == Formatter.HEX) {
                return CastUtils.toHex(value);
            } else if (autoBindResolveConfig.formatter() == Formatter.PLAIN_STRING) {
                return CastUtils.toPlain(value);
            } else {
                return String.valueOf(value);
            }
        });
        registerConfigurableConverter(Enum.class, String.class, (value, config)-> value.name());
        registerConfigurableConverter(Throwable.class, String.class, (value, config)-> {
            value.printStackTrace(new PrintWriter(new StringWriter()));
            return value.toString();
        });
        registerConfigurableConverter(String.class, String.class, (value, config) -> {
            if (!(config instanceof AutoBindResolveConfig)) {
                return value;
            }
            AutoBindResolveConfig autoBindResolveConfig = (AutoBindResolveConfig) config;
            if (autoBindResolveConfig.formatter() == Formatter.URL_ENCODE || autoBindResolveConfig.formatter() == Formatter.URL_DECODE) {
                return new URLConverter(config).convert(value);
            } else if (autoBindResolveConfig.formatter() == Formatter.BASE64_ENCODE_URL
                    || autoBindResolveConfig.formatter() == Formatter.BASE64_ENCODE
                    || autoBindResolveConfig.formatter() == Formatter.BASE64_DECODE_URL
                    || autoBindResolveConfig.formatter() == Formatter.BASE64_DECODE
                    || autoBindResolveConfig.formatter() == Formatter.BASE64_ENCODE_MIME
                    || autoBindResolveConfig.formatter() == Formatter.BASE64_DECODE_MIME) {
                return new Base64Converter(config).convert(value);
            } else {
                return value;
            }
        });
        registerConfigurableConverter(Class.class, String.class, (value, config)-> TypeUtils.getCanonicalName(value));
    }
    @Override
    protected <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config) {
        if (source == null) {
            return DefaultResult.successResult();
        }
        try {
            Class<?> targetClass = targetType.resolve();
            if (targetClass == char[].class) {
                return DefaultResult.successResult(CastUtils.castSafe(convertToString(source, config).toCharArray()));
            } else if (targetClass == StringBuilder.class) {
                return DefaultResult.successResult(CastUtils.castSafe(new StringBuilder(source.toString())));
            } else if (targetClass == StringBuffer.class) {
                return DefaultResult.successResult(CastUtils.castSafe(new StringBuffer(source.toString())));
            } else if (targetClass == CharSequence.class) {
                // CharSequence 接口目标：返回 String（String 实现 CharSequence）
                return DefaultResult.successResult(CastUtils.castSafe(convertToString(source, config)));
            } else if (targetClass == char.class) {
                if (source instanceof Character) {
                    return DefaultResult.successResult(CastUtils.castSafe(source));
                } else if (source instanceof String) {
                    return DefaultResult.successResult(CastUtils.castSafe(((String) source).charAt(0)));
                } else if (source instanceof Number) {
                    return DefaultResult.successResult(CastUtils.castSafe((char) ((Number) source).byteValue()));
                } else {
                    return DefaultResult.errorResult("unkown source");
                }
            } else if (targetClass == Character.class) {
                if (source instanceof Character) {
                    return DefaultResult.successResult(CastUtils.castSafe(source));
                } else if (source instanceof String) {
                    return DefaultResult.successResult(CastUtils.castSafe(((String) source).charAt(0)));
                } else if (source instanceof Number) {
                    return DefaultResult.successResult(CastUtils.castSafe((char) ((Number) source).byteValue()));
                } else {
                    return DefaultResult.errorResult("unkown source");
                }
            } else {
                return DefaultResult.successResult(CastUtils.castSafe(convertToString(source, config)));
            }
        } catch (Exception e) {
            return DefaultResult.errorResult(e.getMessage());
        }
    }

    private String convertToString(Object source, ResolveConfig config) throws Exception {
        if (source instanceof Collection) {
            Collection<?> object = (Collection<?>) source;
            return object.stream().map(String::valueOf).collect(Collectors.joining(","));
        } else if (source instanceof byte[]) {
            // byte[] 按 config.charset() 解码为内容字符串，默认 toString 会输出 "[B@hash" 不可读
            return new String((byte[]) source, charsetOf(config));
        } else if (source instanceof char[]) {
            return new String((char[]) source);
        } else if (TypeUtils.isArrayClass(source.getClass())) {
            int dimension = TypeUtils.getArrayTypeDimension(source.getClass());
            if (dimension == 1) {
                return arrayToString(source);
            } else {
                return Arrays.deepToString((Object[]) source);
            }
        } else if (source instanceof TemporalAccessor) {
            ConfigurableConverter<TemporalAccessor, String> converter = CastUtils.castSafe(getConfigurableConverter(TemporalAccessor.class, String.class));
            if (converter == null) {
                throw new IllegalStateException("can not convert temporalaccessor to string");
            }
            return converter.convert((TemporalAccessor) source, config);
        } else if (source instanceof Number) {
            ConfigurableConverter<Number, String> converter = CastUtils.castSafe(getConfigurableConverter(Number.class, String.class));
            if (converter == null) {
                throw new IllegalStateException("can not convert number to string");
            }
            return converter.convert((Number) source, config);
        } else if (source instanceof Throwable) {
            ConfigurableConverter<Throwable, String> converter = CastUtils.castSafe(getConfigurableConverter(Throwable.class, String.class));
            if (converter == null) {
                throw new IllegalStateException("can not convert throwable to string");
            }
            return converter.convert((Throwable) source, config);
        } else if (source.getClass().isEnum()) {
            ConfigurableConverter<Enum<?>, String> converter = CastUtils.castSafe(getConfigurableConverter(Enum.class, String.class));
            if (converter == null) {
                throw new IllegalStateException("can not convert enum to string");
            }
            return converter.convert((Enum<?>) source, config);
        } else {
            ConfigurableConverter<Object, String> converter = CastUtils.castSafe(getConfigurableConverter(source.getClass(), String.class));
            if (converter != null) {
                return converter.convert(source, config);
            } else {
                return String.valueOf(source);
            }
        }
    }

    /**
     * 一维数组转字符串：primitive 数组无法强转 Object[]（原实现 int[] 强转直接
     * ClassCastException），按组件类型分发到 Arrays.toString 对应重载；
     * 包装类型数组仍走 Object[] 通用路径
     */
    private String arrayToString(Object source) {
        Class<?> componentType = source.getClass().getComponentType();
        if (componentType.isPrimitive()) {
            if (componentType == int.class) {
                return Arrays.toString((int[]) source);
            } else if (componentType == long.class) {
                return Arrays.toString((long[]) source);
            } else if (componentType == short.class) {
                return Arrays.toString((short[]) source);
            } else if (componentType == byte.class) {
                return Arrays.toString((byte[]) source);
            } else if (componentType == boolean.class) {
                return Arrays.toString((boolean[]) source);
            } else if (componentType == double.class) {
                return Arrays.toString((double[]) source);
            } else if (componentType == float.class) {
                return Arrays.toString((float[]) source);
            } else {
                // char[] 已在 convertToString 前置分支拦截，此处仅兜底
                return new String((char[]) source);
            }
        }
        return Arrays.toString((Object[]) source);
    }

    private static Charset charsetOf(ResolveConfig config) {
        String charset = config == null ? null : config.charset();
        if (StringUtils.isNullOrEmpty(charset)) {
            return StandardCharsets.UTF_8;
        }
        return Charset.forName(charset);
    }

}
