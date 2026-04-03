package cn.autobind.core.converter;

import cn.autobind.core.*;
import cn.autobind.core.BeanField;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.exception.ConvertException;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/11
 */
public class BeanFieldConverter implements FieldConverter<Object, Object> {

    private final BeanField field;

    private final BeanMapper<?> mapper;

    private final ResolvableConverter converter;

    private final TypeInfo targetType;

    private final ResolveConfig resolveConfig;

    public BeanFieldConverter(BeanMapper<?> mapper, BeanField field, FieldTypeInfo targetType) {
        if (mapper == null) {
            throw new ConvertException("create field convert error: mapper not found");
        }
        if (field == null) {
            throw new ConvertException("create field convert error: field not found");
        }
        if (targetType == null) {
            throw new ConvertException("create field convert error: target type not found");
        }
        ResolvableConverter resolvableConverter = ResolvableConverters.getConverter(targetType);
        if (resolvableConverter == null) {
            throw new ConvertException("create field convert error: converter not found");
        }
        this.converter = resolvableConverter;
        this.mapper = mapper;
        this.field = field;
        this.targetType = targetType;
        this.resolveConfig = ResolveConfigs.create(mapper.getConfig(), field);
    }


    @Override
    public Object convert(Object source) {
        Result<Object> result = converter.convert(source, targetType, resolveConfig);
        if (!result.success()) {
            mapper.reportFieldConvertError(result.resultMsg(), field.getFieldName());
        }
        return result.instance();
    }

    @Override
    public BeanField getField() {
        return field;
    }

    @Override
    public Object getTarget() {
        return mapper.getTarget();
    }
}
