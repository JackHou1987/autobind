/**
 *
 */
package cn.autobind.core.bean;

import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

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

    /**
     * key->field name value->field wrapper
     */
    private Map<String, BeanField> fields = new LinkedHashMap<>();

    private Map<String, BeanClass> beanFieldMap = new ConcurrentHashMap<>();

    private Queue<Field> beanFields = new ConcurrentLinkedQueue<>();

    private Map<String, BeanField> mapFields = new LinkedHashMap<>();

    private Map<String, BeanField> objectFields = new LinkedHashMap<>();

    private static Map<Class<?>, BeanClass> classCache = new ConcurrentHashMap<>();

    private Class<?> objectClass;

    public static BeanClass forClass(Class<?> objectClass) {
        if (objectClass == null) {
            throw new IllegalStateException("service class can not be null");
        }
        BeanClass beanClass = classCache.computeIfAbsent(objectClass, (key) -> new BeanClass(objectClass));
        beanClass.initFields();
        return beanClass;
    }

    private BeanClass(Class<?> objectClass) {
        try {
            this.objectClass = objectClass;
            initFields();
        } catch (Exception e) {
            throw new IllegalStateException(e.getMessage());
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
            BeanField beanField = BeanFields.create(field, this);
            if (beanField == null) {
                return;
            }
            fields.put(field.getName(), beanField);
            if (TypeUtils.isJavaBeanClass(field.getType())) {
                beanFields.add(field);
            } else if (TypeUtils.isMapClass(field.getType())) {
                mapFields.put(field.getName(), beanField);
            } else if (field.getType() == Object.class) {
                objectFields.put(field.getName(), beanField);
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
        if (beanFieldMap == null || beanFieldMap.isEmpty()) {
            return beanFieldNode;
        } else {
            Set<Map.Entry<String, BeanClass>> entries = beanFieldMap.entrySet();
            for (Map.Entry<String, BeanClass> entry : entries) {
                if (entry.getValue() == null || entry.getKey() == null) {
                    continue;
                }
                if (circularDetectClassMap.get(entry.getValue().getBeanCls()) == null) {
                    circularDetectClassMap.put(entry.getValue().getBeanCls(), getBeanCls());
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

    public BeanField getField(String fieldName) {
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
