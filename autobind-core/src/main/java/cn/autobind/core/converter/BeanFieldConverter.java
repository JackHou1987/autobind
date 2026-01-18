package cn.autobind.core.converter;

import cn.autobind.core.*;
import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.exception.ConvertException;

import java.lang.reflect.Field;
import java.util.Optional;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/11
 */
public class BeanFieldConverter implements FieldConverter<Object, Object> {

    private final Field field;

    private final BeanMapper<?> mapper;

    private final ResolvableConverter converter;

    private final TypeWrapper targetType;

    private final ResolveConfig resolveConfig;

    public BeanFieldConverter(BeanMapper<?> mapper, Field field, AutoBindField autoBind, TypeWrapper targetType, ResolvableConverter converter) {
        if (mapper == null) {
            throw new ConvertException("create field convert error: mapper not found");
        }
        if (field == null) {
            throw new ConvertException("create field convert error: field not found");
        }
        if (targetType == null) {
            throw new ConvertException("create field convert error: target type not found");
        }
        if (converter == null) {
            throw new ConvertException("create field convert error: converter not found");
        }
        this.converter = converter;
        this.mapper = mapper;
        this.field = field;
        this.targetType = targetType;
        this.resolveConfig = ResolveConfig.merge(mapper.getConfig(), autoBind);
    }

    public BeanFieldConverter(BeanMapper<?> mapper, Field field, ResolveConfig resolveConfig, TypeWrapper targetType, ResolvableConverter converter) {
        if (mapper == null) {
            throw new ConvertException("create field convert error: mapper not found");
        }
        if (field == null) {
            throw new ConvertException("create field convert error: field not found");
        }
        if (targetType == null) {
            throw new ConvertException("create field convert error: target type not found");
        }
        if (converter == null) {
            throw new ConvertException("create field convert error: converter not found");
        }
        this.converter = converter;
        this.mapper = mapper;
        this.field = field;
        this.targetType = targetType;
        this.resolveConfig = Optional.ofNullable(resolveConfig).orElse(ResolveConfig.defaultConfig());
    }

    @Override
    public Object convert(Object source) {
        Result<Object> result = converter.convert(source, targetType, resolveConfig);
        if (!result.success()) {
            mapper.reportFieldConvertError(result.resultMsg(), field);
        }
        return result.instance();
    }

    @Override
    public Field getField() {
        return field;
    }

    @Override
    public Object getTarget() {
        return mapper.getTarget();
    }
}
