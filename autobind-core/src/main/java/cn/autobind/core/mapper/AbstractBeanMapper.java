package cn.autobind.core.mapper;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.converter.DirectConvertible;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.exception.AutoBindException;
import cn.autobind.core.result.Result;
import cn.autobind.core.type.Types;
import cn.autobind.core.*;
import cn.autobind.core.utils.*;
import cn.autobind.core.validator.BeanValidator;
import cn.autobind.core.validator.Validator;
import org.apache.commons.collections4.MapUtils;

import com.google.common.base.Strings;


/**
 * @Description: TODO
 * @author houqq
 * @date: 2025年11月5日
 *
 */
public abstract class AbstractBeanMapper<T> implements BeanMapper<T> {

    protected BeanValidator<T> beanValidator;

    protected BeanClass beanClass;

    protected T target;

    protected TypeInfo beanType;

    protected ResolveConfig config = ResolveConfigs.defaultConfig();

    private static final Map<Class<?>, Object> CACHE_OBJECTS = new ConcurrentHashMap<>();

    public AbstractBeanMapper(TypeInfo beanType) {
        init(beanType);
    }

    private void init(TypeInfo beanType) {
        if (beanType == null) {
            throw new IllegalArgumentException("targetType cannot be null");
        }
        Class<?> targetClazz = beanType.resolveOrObject();
        if (!TypeUtils.isMapClass(targetClazz) && !TypeUtils.isJavaBeanClass(targetClazz)) {
            throw new IllegalStateException("targetType must be a map or a bean class");
        }
        this.beanType = beanType;
        try {
            if (TypeUtils.isJavaBeanClass(targetClazz)) {
                try {
                    this.target = CastUtils.castSafe(targetClazz.newInstance());
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                this.beanClass = BeanClass.forClass(targetClazz);
                this.beanValidator = new BeanValidator<>(this);
            } else {
                this.target = CastUtils.castSafe(TypeUtils.createMap(targetClazz));
            }
        } catch (Exception e) {
            throw new AutoBindException(e);
        }
    }

    public AbstractBeanMapper() {
    }

    @Override
    public Result<T> beanToBean(Object source, Validator validator) {
        toBean4Map(BeanMappers.getMapper(source.getClass(), Types.getType(Map.class), config).beanToMap(source), validator);
        return beanValidator.validate();
    }

    @Override
    public Map<String, Object> beanToMap(T source) {
        if (source == null) {
            return Collections.emptyMap();
        } else {
            return BeanMappers.getMapper(source.getClass(), Types.getType(Map.class), config).beanToMap(source);
        }
    }

    @Override
    public Result<T> mapToBean(Map<String, Object> map, Validator validator) {
        toBean4Map(map, validator);
        return beanValidator.validate();
    }

    protected void toBean4Map(Map<String, Object> beanMap, Validator validator) {
        Map<String, BeanField> fieldNameMap = beanClass.getAllFields();
        if (MapUtils.isEmpty(fieldNameMap)) {
            return;
        }
        LinkedHashMap<String, Object> valueMap = new LinkedHashMap<>();
        for (Map.Entry<String, BeanField> entry : fieldNameMap.entrySet()) {
            BeanField beanField = entry.getValue();
            beanValidator.addConditionValidator(beanField);
            TypeInfo fieldType = Types.getFieldType(beanField, beanType);
            ResolveConfig resolveConfig = ResolveConfigs.create(config, beanField);
            // 去beanMap中找到字段名称为key的值
            Object fieldValue = getValue(beanField.getFieldName(), beanMap, CastUtils.deepSeek(resolveConfig));
            ResolvableConverter resolvableConverter = ResolvableConverters.getConverter(fieldType);
            if (resolvableConverter == null) {
                continue;
            }
            // 依据字段类型找到对应的converter并将值进行转换
            Result<Object> result = resolvableConverter.convert(fieldValue, fieldType, resolveConfig);
            if (!result.success()) {
                this.reportFieldConvertError(result.resultMsg(), beanField.getFieldName());
            }
            valueMap.put(entry.getKey(), result.instance());
        }
        // 新增全局校验器
        beanValidator.addGlobalValidator(validator);
        bind(getTarget(), valueMap);
    }


    /**
     * @Title: validate
     * @Description: 执行实际的字段校验，该逻辑会将每个字段的condition校验器和global校验器一一做校验处理
     */
    protected Result<T> validate() {
        return beanValidator.validate();
    }

    protected void bind(Object bean, LinkedHashMap<String, Object> valueMap) {
    }


    protected Object getValue(String keyName, Map<String, Object> source, boolean deepSeek) {
        if (Strings.isNullOrEmpty(keyName) || MapUtils.isEmpty(source)) {
            return null;
        }
        if (keyName.contains(".")) {
            String[] keyNames = keyName.split("\\.");
            Map<String, Object> searchSource = source;
            Object value = null;
            for (int i = 0; i < keyNames.length; i++) {
                if (i == keyNames.length - 1) {
                    value = searchSource.get(keyNames[i]);
                } else {
                    Object object = searchSource.get(keyNames[i]);
                    if (!(object instanceof Map)) {
                        return null;
                    }
                    searchSource = CastUtils.castSafe(object);
                }
            }
            return value;
        } else {
            return doGetValue(keyName, source, deepSeek);
        }
    }

    /**
     * 从source map中找到keyName对应的value
     * @param keyName keyName
     * @param source source
     * @param deepSeek deepSeek
     * @return value
     */
    private Object doGetValue(String keyName, Map<String, Object> source, boolean deepSeek) {
        if (source.get(keyName) != null) {
            return source.get(keyName);
        }
        if (!deepSeek) {
            return null;
        }
        Set<Map.Entry<String, Object>> entries = source.entrySet();
        // map中找不到字段名则递归查找嵌套map中字段名称
        for (Map.Entry<String, Object> entry : entries) {
            Object value = entry.getValue();
            if (value instanceof Map) {
                Object fieldValue = doGetValue(keyName, CastUtils.castSafe(value), deepSeek);
                if (fieldValue != null) {
                    return fieldValue;
                }
            }
        }
        return null;
    }

    /**
     * @Title: reportFieldConvertError
     * @Description: 记录字段转换错误
     * @param: 错误信息
     * @param: 对应字段
     */
    @Override
    public void reportFieldConvertError(String resultMsg, String fieldName) {
        if (Strings.isNullOrEmpty(fieldName)) {
            return;
        }
        beanValidator.addGlobalValidator((t, errors) -> {
            if (Strings.isNullOrEmpty(resultMsg)) {
                errors.collectError(fieldName, fieldName + ".bind error");
            } else {
                errors.collectError(fieldName, fieldName + "." + resultMsg);
            }
        });
    }

    @Override
    public ResolveConfig getConfig() {
        return config;
    }

    @Override
    public T getTarget() {
        return target;
    }

    @Override
    public void setConfig(ResolveConfig config) {
        if (config == null) {
            return;
        }
        this.config = config;
    }

    @Override
    public Result<T> map(Object source) {
        throw new UnsupportedOperationException("unsupport exception");
    }

}
