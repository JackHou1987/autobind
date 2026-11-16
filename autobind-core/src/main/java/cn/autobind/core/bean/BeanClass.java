/**
 *
 */
package cn.autobind.core.bean;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.bean.field.BeanFieldNode;
import cn.autobind.core.bean.field.BeanFields;
import cn.autobind.core.config.AutoBindFieldResolveConfig;
import cn.autobind.core.config.ResolveConfigs;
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
public class BeanClass {

    private static final ThreadLocal<Map<Class<?>, BeanClass>> VISITED = ThreadLocal.withInitial(IdentityHashMap::new);

    /**
     * key->field name value->field wrapper
     */
    private final Map<String, BeanField> fields = new HashMap<>();

    private final Map<String, BeanClass> beanFieldMap = new ConcurrentHashMap<>();

    private final Map<String, BeanField> beanFields = new HashMap<>();

    private final Map<String, BeanField> mapFields = new HashMap<>();

    private final Map<String, BeanField> objectFields = new HashMap<>();

    public static final Map<Class<?>, BeanClass> BEAN_CLASS_CACHE = new ConcurrentHashMap<>();

    /**
     * key -> class, value -> getter方法
     */
    private static final Map<Field, Method> CLASS_READ_METHOD_CACHE = new ConcurrentHashMap<>();

    /**
     * key -> class, value -> setter方法
     */
    private static final Map<Field, Method> CLASS_WRITE_METHOD_CACHE = new ConcurrentHashMap<>();

    private final Class<?> objectClass;

    public static BeanClass forClass(Class<?> objectClass) {
        if (objectClass == null) {
            throw new IllegalStateException("service class can not be null");
        }
        return BEAN_CLASS_CACHE.computeIfAbsent(objectClass, key -> new BeanClass(objectClass));
    }

    private BeanClass(Class<?> objectClass) {
        try {
            VISITED.get().put(objectClass, this);
            this.objectClass = objectClass;
            initFields();
        } catch (Exception e) {
            throw new IllegalStateException(e.getMessage());
        } finally {
            VISITED.get().remove(objectClass);
        }
    }

    public Map<String, BeanField> getAllFields() {
        return fields;
    }

    public Map<String, BeanField> getMapFields() {
        return mapFields;
    }

    public Map<String, BeanField> getObjectFields() {
        return objectFields;
    }

    private void initFields() {
        ReflectionUtils.doWithFields(objectClass, field -> {
            if (TypeUtils.isJavaBeanClass(field.getType())) {
                BeanField beanField = BeanFields.create(field, this, true);
                fields.put(field.getName(), beanField);
                beanFields.put(field.getName(), beanField);
                // 递归遍历
                if (!VISITED.get().containsKey(field.getType())) {
                    BeanClass.forClass(field.getType());
                }
            } else if (TypeUtils.isMapClass(field.getType())) {
                BeanField beanField = BeanFields.create(field, this, false);
                fields.put(field.getName(), beanField);
                mapFields.put(field.getName(), beanField);
            } else if (field.getType() == Object.class) {
                BeanField beanField = BeanFields.create(field, this, false);
                fields.put(field.getName(), beanField);
                objectFields.put(field.getName(), beanField);
            } else {
                BeanField beanField = BeanFields.create(field, this, false);
                fields.put(field.getName(), beanField);
            }
        });
    }

    public BeanFieldNode doSearchFieldNodeByFieldName(String fieldName, ResolveConfig config) {
        return doSearchFieldNodeByFieldName(fieldName, new HashMap<>(), Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig()));
    }

    private BeanFieldNode doSearchFieldNodeByFieldName(String fieldName, Map<Class<?>, Class<?>> circularDetectClassMap, ResolveConfig config) {
        if (Strings.isNullOrEmpty(fieldName)) {
            return new BeanFieldNode();
        }
        BeanField beanField = fields.get(fieldName);
        if (beanField != null) {
            BeanFieldNode beanFieldNode = new BeanFieldNode();
            beanFieldNode.setCurrent(beanField);
            return beanFieldNode;
        }
        if (config instanceof AutoBindFieldResolveConfig &&  !((AutoBindFieldResolveConfig) config).deepSeek()) {
            return new BeanFieldNode();
        }
        BeanFieldNode beanFieldNode = new BeanFieldNode();
        if (beanFieldMap.isEmpty()) {
            return beanFieldNode;
        } else {
            Set<Map.Entry<String, BeanClass>> entries = beanFieldMap.entrySet();
            for (Map.Entry<String, BeanClass> entry : entries) {
                if (entry.getValue() == null || entry.getKey() == null) {
                    continue;
                }
                if (circularDetectClassMap.get(entry.getValue().getActualClass()) == null) {
                    circularDetectClassMap.put(entry.getValue().getActualClass(), getActualClass());
                    BeanFieldNode next = entry.getValue().doSearchFieldNodeByFieldName(fieldName, circularDetectClassMap, config);
                    BeanField current = fields.get(entry.getKey());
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

    public static Method findReadMethod(Field field) {
        return CLASS_READ_METHOD_CACHE.computeIfAbsent(field, key -> {
            String getterMethodName = "get" + Character.toUpperCase(field.getName().charAt(0)) + field.getName().substring(1);
            return ReflectionUtils.findMethod(field.getDeclaringClass(), getterMethodName);
        });
    }

    public static Method findWriteMethod(Field field) {
        return CLASS_WRITE_METHOD_CACHE.computeIfAbsent(field, key -> {
            String setterMethodName = "set" + Character.toUpperCase(field.getName().charAt(0)) + field.getName().substring(1);
            return ReflectionUtils.findMethod(field.getDeclaringClass(), setterMethodName, field.getType());
        });
    }

    /**
     * 获取beanclass对应的实际类型
     * @return
     */
    public Class<?> getActualClass() {
        return this.objectClass;
    }

}
