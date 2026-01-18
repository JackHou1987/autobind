/**
 *
 */
package cn.autobind.core.type;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.utils.TypeUtils;
import org.springframework.util.ReflectionUtils;

import com.google.common.base.Strings;


/**
 * @ClassName: ClassCache
 * @Description: TODO
 * @author houqq
 * @date: 2025年6月19日
 *
 */
public class BeanClassWrapper {

    /**
     * key->field name value->field wrapper
     */
    private Map<String, BeanFieldWrapper> fields = new LinkedHashMap<>();

    private Map<String, BeanClassWrapper> beanFieldMap = new LinkedHashMap<>();

    private Map<String, BeanFieldWrapper> mapFields = new LinkedHashMap<>();

    private Map<String, BeanFieldWrapper> objectFields = new LinkedHashMap<>();

    private static Map<Class<?>, BeanClassWrapper> classCache = new ConcurrentHashMap<>();

    private Class<?> objectClass;

    private static Map<Class<?>, BeanClassWrapper> earlyClasses = new ConcurrentHashMap<>();

    public static BeanClassWrapper forClass(Class<?> objectClass) {
        if (objectClass == null) {
            throw new IllegalStateException("service class can not be null");
        }
        BeanClassWrapper beanClassWrapper = new BeanClassWrapper();
        BeanClassWrapper earlyBeanClassWrapper = earlyClasses.computeIfAbsent(objectClass, (key) -> beanClassWrapper);
        if (earlyBeanClassWrapper != beanClassWrapper) {
            return earlyBeanClassWrapper;
        }
        return classCache.computeIfAbsent(objectClass, (key) -> {
            beanClassWrapper.initialize(objectClass);
            return beanClassWrapper;
        } );
    }

    private void initialize(Class<?> objectClass) {
        try {
            this.objectClass = objectClass;
            initFields();
        } catch (Exception e) {
            throw new IllegalStateException(e.getMessage());
        }
    }

    private BeanClassWrapper() {
    }

    public Map<String, BeanFieldWrapper> getAllFields() {
        return fields;
    }

    public Map<String, BeanFieldWrapper> getMapFields() {
        return mapFields;
    }

    public Map<String, BeanFieldWrapper> getObjectFields() {
        return objectFields;
    }

    private void initFields() {
        BeanClassWrapper clsDesc = this;
        ReflectionUtils.doWithFields(objectClass, field -> {
            if (Modifier.isStatic(field.getModifiers())) {
                return;
            }
            String getterMethodName = "get" + Character.toUpperCase(field.getName().charAt(0)) + field.getName().substring(1);
            String setterMethodName = "set" + Character.toUpperCase(field.getName().charAt(0)) + field.getName().substring(1);
            Method setterMethod;
            Method getterMethod;
            try {
                setterMethod = ReflectionUtils.findMethod(objectClass, setterMethodName, field.getType());
                getterMethod = ReflectionUtils.findMethod(objectClass, getterMethodName);
            } catch (Exception e) {
                return;
            }
            if (setterMethod == null || getterMethod == null) {
                return;
            }
            AutoBindField autoBind = field.getAnnotation(AutoBindField.class);
            if (autoBind != null && autoBind.exclude()) {
                return;
            }
            BeanFieldWrapper beanFieldWrapper = new BeanFieldWrapper(clsDesc, field, getterMethod, setterMethod);
            // pending edit
            if (TypeUtils.isJavaBeanClass(field.getType())) {
                if (earlyClasses.containsKey(field.getType())) {
                    beanFieldMap.put(field.getName(), earlyClasses.get(field.getType()));
                } else {
                    beanFieldMap.put(field.getName(), BeanClassWrapper.forClass(field.getType()));
                }
            } else if (TypeUtils.isMapClass(field.getType())) {
                mapFields.put(field.getName(), beanFieldWrapper);
            } else if (field.getType() == Object.class) {
                objectFields.put(field.getName(), beanFieldWrapper);
            }
            fields.put(field.getName(), beanFieldWrapper);
        });
    }

    public BeanFieldNode findFieldNodeByFieldName(String fieldName, ResolveConfig config) {
        return findFieldNodeByFieldName(fieldName, new HashMap<>(), Optional.ofNullable(config).orElse(ResolveConfig.defaultConfig()));
    }

    private BeanFieldNode findFieldNodeByFieldName(String fieldName, Map<Class<?>, Class<?>> circularDetectClassMap, ResolveConfig config) {
        if (Strings.isNullOrEmpty(fieldName)) {
            return new BeanFieldNode();
        }
        BeanFieldNode beanFieldNode = new BeanFieldNode();
        BeanFieldWrapper beanFieldWrapper = fields.get(fieldName);
        if (beanFieldWrapper == null) {
            if (!config.deepSeek()) {
                return beanFieldNode;
            } else {
                if (beanFieldMap == null || beanFieldMap.isEmpty()) {
                    return beanFieldNode;
                } else {
                    Set<Map.Entry<String, BeanClassWrapper>> entries = beanFieldMap.entrySet();
                    for (Map.Entry<String, BeanClassWrapper> entry : entries) {
                        if (entry.getValue() == null || entry.getKey() == null) {
                            continue;
                        }
                        if (circularDetectClassMap.get(entry.getValue().getBeanCls()) == null) {
                            circularDetectClassMap.put(entry.getValue().getBeanCls(), getBeanCls());
                            BeanFieldNode next = entry.getValue().findFieldNodeByFieldName(fieldName, circularDetectClassMap, config);
                            BeanFieldWrapper current = fields.get(entry.getKey());
                            if (current == null) {
                                throw new IllegalStateException("can not find matched field");
                            }
                            beanFieldNode.setCurrent(current);
                            beanFieldNode.setNext(next);
                            return beanFieldNode;
                        }
                    }
                    return beanFieldNode;
                }
            }
        } else {
            beanFieldNode.setCurrent(beanFieldWrapper);
            return beanFieldNode;
        }
    }

    public BeanFieldWrapper getField(String fieldName) {
        if (Strings.isNullOrEmpty(fieldName)) {
            return null;
        } else {
            return fields.get(fieldName);
        }
    }

    public Class<?> getBeanCls() {
        return this.objectClass;
    }

}
