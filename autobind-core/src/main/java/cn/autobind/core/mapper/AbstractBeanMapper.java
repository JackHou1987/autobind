package cn.autobind.core.mapper;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import cn.autobind.core.BeanField;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.converter.BeanFieldConverter;
import cn.autobind.core.BeanClass;
import cn.autobind.core.exception.AutoBindException;
import cn.autobind.core.type.Types;
import cn.autobind.core.*;
import cn.autobind.core.utils.*;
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

    protected Map<String, FieldEditor<Object, Object>> fieldEditors = new HashMap<>();

    protected BeanClass beanClassWrapper;

    protected T target;

    protected Map<String, TypeInfo> variableContext;

    protected ResolveConfig config;

    public AbstractBeanMapper(T target, Map<String, TypeInfo> variableContext, ResolveConfig config) {
        if (target == null) {
            throw new IllegalStateException("instance can not be null");
        }
        if (!TypeUtils.isJavaBeanClass(target.getClass()) && !TypeUtils.isMapClass(target.getClass())) {
            throw new IllegalStateException("instance must be java bean or map");
        }
        this.target = target;
        this.variableContext = Optional.ofNullable(variableContext).orElse(new HashMap<>());
        this.config = config;
        if (TypeUtils.isJavaBeanClass(target.getClass())) {
            this.beanClassWrapper = BeanClass.forClass(this.target.getClass());
            beanValidator = new BeanValidator<>(this);
        }
    }

    @Override
    public Result<T> beanToBean(Object source, Validator validator) {
        throw new UnsupportedOperationException("unsupport exception");
    }

    @Override
    public Map<String, Object> beanToMap(T source) {
        throw new UnsupportedOperationException("unsupport exception");
    }

    @Override
    public Result<T> mapToBean(Map<String, Object> map, Validator validator) {
        throw new UnsupportedOperationException("unsupport exception");
    }

    protected void toBean4Map(Map<String, Object> map, Validator validator) {
        if (target == null || !TypeUtils.isJavaBeanClass(target.getClass())) {
            throw new AutoBindException("instance must be java bean");
        }
        Map<String, BeanField> fieldNameMap = beanClassWrapper.getAllFields();
        if (MapUtils.isEmpty(fieldNameMap)) {
            return;
        }
        fieldNameMap.forEach((fieldName, beanField) -> {
            // 新增condition校验器
            beanValidator.addConditionValidator(beanField);
            FieldTypeInfo typeInfo = Types.getFieldType(beanField, target.getClass(), this.variableContext);
            ResolveConfig resolveConfig = ResolveConfigs.create(config, beanField);
            fieldEditors.put(beanField.getFieldName(), new FieldEditor<>(getValue(beanField.getDisplayName(), map, CastUtils.deepSeek(resolveConfig)), new BeanFieldConverter(this, beanField, typeInfo)));
        });
        // 新增全局校验器
        beanValidator.addGlobalValidator(validator);
        bind();
    }



    /**
     * @Title: validate
     * @Description: 执行实际的字段校验，该逻辑会将每个字段的condition校验器和global校验器一一做校验处理
     */
    protected Result<T> validate() {
        return beanValidator.validate();
    }

    protected void bind() {
        fieldEditors.forEach((fieldName, fieldEditor) -> fieldEditor.edit());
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
     * @param: source map
     * @param: key name
     * @return: key value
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

}
