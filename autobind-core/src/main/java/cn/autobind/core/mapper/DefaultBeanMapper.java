/**
 *
 */
package cn.autobind.core.mapper;

import java.lang.reflect.Field;
import java.util.*;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.result.Result;

import cn.autobind.core.type.Types;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.validator.Validator;
import org.apache.commons.collections4.MapUtils;



/**
 * 缺省Mapper接口实现，默认通过反射实现类型转换
 * @author houqq
 * @date: 2025年11月10日
 */
public class DefaultBeanMapper<T> extends AbstractBeanMapper<T> {

    public DefaultBeanMapper(TypeInfo targetType) {
        super(targetType);
    }

    public DefaultBeanMapper() {
    }

    @Override
    public Result<T> beanToBean(Object source, Validator validator) {
        toBean4Map(BeanMappers.getMapper(source.getClass(), Types.getType(Map.class), getConfig()).beanToMap(source), validator);
        return super.beanValidator.validate();
    }

    @Override
    public Result<T> mapToBean(Map<String, Object> map, Validator validator) {
        toBean4Map(map, validator);
        return super.beanValidator.validate();
    }

    @Override
    public Map<String, Object> beanToMap(T source) {
        if (source == null) {
            return Collections.emptyMap();
        } else {
            return beanToMap(source, new IdentityHashMap<>());
        }
    }

    @Override
    public Result<T> map(Object source) {
        Class<?> clazz = beanType.resolveOrObject();
        if (Map.class.isAssignableFrom(clazz)) {
            if (source == null) {
                return DefaultResult.successResult(target);
            } else {
                return CastUtils.castSafe(DefaultResult.successResult(beanToMap(source, new IdentityHashMap<>())));
            }
        } else {
            if (source == null) {
                return DefaultResult.successResult(target);
            } else if (source instanceof Map) {
                return mapToBean(CastUtils.castSafe(target), null);
            } else {
                return beanToBean(source, null);
            }
        }
    }

    private Map<String, Object> beanToMap(Object target, Map<Field, Object> beanFieldCache) {
        Map<String, Object> result = new HashMap<>();
        Stack<StackFrame> stack = new Stack<>();
        stack.push(new StackFrame(target, result));
        while (!stack.isEmpty()) {
            StackFrame frame = stack.pop();
            Object bean = frame.bean;
            Map<String, Object> currentMap = frame.targetMap;
            if (bean == null) {
                continue;
            }
            Map<String, BeanField> beanFields = BeanClass.forClass(bean.getClass()).getAllFields();
            if (MapUtils.isEmpty(beanFields)) {
                continue;
            }
            for (Map.Entry<String, BeanField> entry : beanFields.entrySet()) {
                String fieldName = entry.getKey();
                BeanField beanField = entry.getValue();
                Field field = beanField.getField();
                if (beanFieldCache.get(field) != null) {
                    continue;
                }
                beanFieldCache.put(field, bean);
                Object value = beanField.getValue(bean);
                if (beanField.beanType()) {
                    if (value == null) {
                        try {
                            Object instance = field.getType().newInstance();
                            Map<String, Object> nestedMap = new HashMap<>();
                            currentMap.put(fieldName, nestedMap);
                            stack.push(new StackFrame(instance, nestedMap));
                            currentMap.put(beanField.getFieldName(), nestedMap);
                        } catch (Exception e) {
                            throw new IllegalStateException("Can not create instance of " + field.getType().getName());
                        }
                    } else {
                        Map<String, Object> nestedMap = new HashMap<>();
                        currentMap.put(fieldName, nestedMap);
                        stack.push(new StackFrame(value, nestedMap));
                        currentMap.put(beanField.getFieldName(), nestedMap);
                    }
                    continue;
                }
                currentMap.put(beanField.getFieldName(), value);
            }
        }
        return result;
    }

    private static class StackFrame {
        final Object bean;

        final Map<String, Object> targetMap;

        StackFrame(Object bean, Map<String, Object> targetMap) {
            this.bean = bean;
            this.targetMap = targetMap;
        }
    }
    
}
