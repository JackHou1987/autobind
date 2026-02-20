package cn.autobind.core.converter;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.stream.Collectors;

import cn.autobind.core.*;
import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.mapper.DefaultResult;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;
import com.google.common.base.Strings;


/**
 * string对象转换器
 * @author houqq
 * @date: 2025年7月16日
 */
public class StringConverter extends AbstractResolvableConverter {

    public static StringConverter instance = new StringConverter();

    private StringConverter() {
        registerConfigurableConverter(Date.class, String.class, (value, config) -> {
            if (!Strings.isNullOrEmpty(config.format())) {
                return new SimpleDateFormat(config.format()).format(value);
            } else {
                return CastUtils.toString(value);
            }
        });
        registerConfigurableConverter(Calendar.class, String.class, (value, config) -> {
            if (!Strings.isNullOrEmpty(config.format())) {
                return new SimpleDateFormat(config.format()).format(value.getTime());
            } else {
                return String.valueOf(value);
            }
        });
        registerConfigurableConverter(TemporalAccessor.class, String.class, (value, config) -> {
            if (!Strings.isNullOrEmpty(config.format())) {
                return DateTimeFormatter.ofPattern(config.format()).format(value);
            } else {
                return String.valueOf(value);
            }
        });
        registerConfigurableConverter(File.class, String.class, (value, config)-> {
            if (config.converterType() == ConverterType.ABSOLUTE_PATH) {
                return value.getAbsolutePath();
            } else {
                return value.getPath();
            }
        });
        registerConfigurableConverter(Number.class, String.class, (value, config)-> {
            if (!Strings.isNullOrEmpty(config.decimalFormat())) {
                return CastUtils.decimalFormat(value, config.decimalFormat());
            } else if (config.converterType() == ConverterType.CURRENCY_FORMAT) {
                return NumberFormat.getCurrencyInstance().format(value);
            } else if (config.converterType() == ConverterType.BINARY) {
                return CastUtils.toBinary(value);
            } else if (config.converterType() == ConverterType.OCT) {
                return CastUtils.toOctal(value);
            } else if (config.converterType() == ConverterType.HEX) {
                return CastUtils.toHex(value);
            } else if (config.converterType() == ConverterType.PLAIN_STRING) {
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
            if (config.converterType() == ConverterType.URL_ENCODE || config.converterType() == ConverterType.URL_DECODE) {
                return new URLConverter(config).convert(value);
            } else if (config.converterType() == ConverterType.BASE64_ENCODE_URL
                    || config.converterType() == ConverterType.BASE64_ENCODE
                    || config.converterType() == ConverterType.BASE64_DECODE_URL
                    || config.converterType() == ConverterType.BASE64_DECODE
                    || config.converterType() == ConverterType.BASE64_ENCODE_MIME
                    || config.converterType() == ConverterType.BASE64_DECODE_MIME) {
                return new Base64Converter(config).convert(value);
            } else {
                return value;
            }
        });
        registerConfigurableConverter(Class.class, String.class, (value, config)-> TypeUtils.getCanonicalName(value));
    }
    @Override
    protected <T> Result<T> doConvert(Object source, TypeWrapper targetType, ResolveConfig config) {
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
        } else if (TypeUtils.isArrayClass(source.getClass())) {
            int dimension = TypeUtils.getArrayTypeDimension(source.getClass());
            if (dimension == 1) {
                return Arrays.toString((Object[]) source);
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

}
