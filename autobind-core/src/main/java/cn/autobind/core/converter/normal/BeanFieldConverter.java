package cn.autobind.core.converter.normal;

import cn.autobind.core.*;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.converter.FieldConverter;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.exception.ConvertException;
import cn.autobind.core.mapper.BeanMapper;
import cn.autobind.core.result.Result;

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

    private final TypeInfo typeInfo;

    private final ResolveConfig resolveConfig;

    public BeanFieldConverter(BeanMapper<?> mapper, BeanField field, TypeInfo fieldType) {
        if (mapper == null) {
            throw new ConvertException("create field convert error: mapper not found");
        }
        if (field == null) {
            throw new ConvertException("create field convert error: field not found");
        }
        if (fieldType == null) {
            throw new ConvertException("create field convert error: target type not found");
        }
        ResolvableConverter resolvableConverter = ResolvableConverters.getConverter(fieldType);
        if (resolvableConverter == null) {
            throw new ConvertException("create field convert error: converter not found");
        }
        this.converter = resolvableConverter;
        this.mapper = mapper;
        this.field = field;
        this.typeInfo = fieldType;
        this.resolveConfig = ResolveConfigs.create(mapper.getConfig(), field);
    }


    @Override
    public Object convert(Object source) {
        Result<Object> result = converter.convert(source, typeInfo, resolveConfig);
        // reportFieldConvertError 已随每调用校验器改造移出 BeanMapper 接口，
        // 字段转换错误由 toBean4Map 流程内部收集上报，此处不再对外转发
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
