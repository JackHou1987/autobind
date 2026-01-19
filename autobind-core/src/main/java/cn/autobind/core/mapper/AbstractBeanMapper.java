package cn.autobind.core.mapper;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import cn.autobind.core.converter.BeanFieldConverter;
import cn.autobind.core.type.BeanClassWrapper;
import cn.autobind.core.type.BeanFieldWrapper;
import cn.autobind.core.type.TypeWrappers;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.*;
import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.utils.*;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import com.google.common.base.Strings;


/**
 * @Description: TODO
 * @author houqq
 * @date: 2025年11月5日
 *
 */
public abstract class AbstractBeanMapper<T> implements BeanMapper<T> {

    private List<Validator> internalValidators = new ArrayList<>();

    protected Map<String, FieldEditor<Object, Object>> fieldEditors = new HashMap<>();

    protected BeanClassWrapper beanClassWrapper;

    protected T target;

    protected Map<String, TypeWrapper> variableContext;

    protected ResolveConfig config;

    public AbstractBeanMapper(T target, Map<String, TypeWrapper> variableContext, ResolveConfig config) {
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
            this.beanClassWrapper = BeanClassWrapper.forClass(this.target.getClass());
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
            return;
        }
        Map<String, BeanFieldWrapper> fieldNameMap = beanClassWrapper.getAllFields();
        if (MapUtils.isEmpty(fieldNameMap)) {
            return;
        }
        EvaluationContext context = new StandardEvaluationContext(target);
        fieldNameMap.forEach((fieldName, beanField) -> {
            Field field = beanField.getField();
            AutoBindField autoBind = beanField.getAutoBind();
            // 新增condition校验器
            addConditionValidator(context, autoBind, field);
            FieldTypeWrapper typeWrapper = TypeWrappers.getFieldType(field, target.getClass(), this.variableContext);
            ResolveConfig resolveConfig = ResolveConfig.merge(config, autoBind);
            fieldEditors.put(field.getName(), new FieldEditor<>(getValue(CastUtils.getRecvFieldName(autoBind, field), map, resolveConfig.deepSeek()), new BeanFieldConverter(this, field, resolveConfig, typeWrapper, ResolvableConverters.getConverter(typeWrapper))));
        });
        // 新增全局校验器
        addGlobalValidator(validator);
        bind();
    }

    /**
     * @Description: 添加全局校验器(用户针对整个java bean做的校验逻辑)
     */
    protected void addGlobalValidator(Validator validator) {
        if (validator != null) {
            addValidator(validator);
        }
    }

    /**
     * @Title: addConditionValidator
     * @Description: 添加基于字段的EL表达式校验器
     * @param: EvaluationContext
     * @param: ExpressionParser
     * @param: AutoBindField
     * @param: Field
     */
    private void addConditionValidator(EvaluationContext context, AutoBindField autoBind, Field field) {
        if (config.validationDisable() || autoBind == null || Strings.isNullOrEmpty(autoBind.condition())) {
            return;
        }
        addValidator(new FieldConditionValidator(context, new SpelExpressionParser(), field.getName(), autoBind.condition(), autoBind.errorMsg()));
    }


    /**
     * @Title: validate
     * @Description: 执行实际的字段校验，该逻辑会将每个字段的condition校验器和global校验器一一做校验处理
     */
    protected Result<T> validate() {
        List<String> errorMsgs = doValidate();
        T instance = getTarget();
        if (CollectionUtils.isEmpty(errorMsgs)) {
            return DefaultResult.successResult(instance);
        } else {
            String errorMsg = errorMsgs.get(0);
            if (Strings.isNullOrEmpty(errorMsg)) {
                return DefaultResult.successResult(instance);
            } else {
                return DefaultResult.errorResult(instance, Constants.FAIL_CODE, errorMsg);
            }
        }
    }

    private List<String> doValidate() {
        List<String> errorMsg = new ArrayList<>();
        if (hasValidator()) {
            final ValidationErrors validationErrors = (fieldName, msg) -> errorMsg.add(msg);
            List<Validator> validators = getValidators();
            if (!CollectionUtils.isEmpty(validators)) {
                validators.stream().filter(Objects::nonNull).forEach(validator -> {
                    validator.validate(getTarget(), validationErrors);
                });
            }
        }
        return errorMsg;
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
     * @Title: addInternalValidator
     * @Description: 新增内部校验器
     * @param: validator
     */
    protected void addValidator(Validator validator) {
        if (validator != null) {
            internalValidators.add(validator);
        }
    }

    /**
     * @Title: reportFieldConvertError
     * @Description: 记录字段转换错误
     * @param: 错误信息
     * @param: 对应字段
     */
    @Override
    public void reportFieldConvertError(String resultMsg, Field field) {
        if (field == null) {
            return;
        }
        addValidator((t, errors) -> {
            if (Strings.isNullOrEmpty(resultMsg)) {
                errors.collectError(field.getName(), field.getName() + ".bind error");
            } else {
                errors.collectError(field.getName(), field.getName() + "." + resultMsg);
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

    private boolean hasValidator() {
        return !CollectionUtils.isEmpty(internalValidators);
    }

    private List<Validator> getValidators() {
        return internalValidators;
    }

}
