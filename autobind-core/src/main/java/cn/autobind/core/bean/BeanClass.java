/**
 *
 */
package cn.autobind.core.bean;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.bean.field.BeanFields;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.utils.ReflectionTools;
import cn.autobind.core.utils.TypeUtils;

import cn.autobind.core.utils.StringUtils;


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
        BeanClass beanClass = BEAN_CLASS_CACHE.get(objectClass);
        if (beanClass != null) {
            return beanClass;
        }
        // BeanClass 构造过程会递归调用 forClass（扫描嵌套 bean 字段），
        // 而 CHM 的 computeIfAbsent 不允许映射函数对同一 map 递归计算（JDK 抛 Recursive update），
        // 故将构造移出原子 map 操作；循环引用由 VISITED 线程局部变量防护
        beanClass = new BeanClass(objectClass);
        BeanClass existing = BEAN_CLASS_CACHE.putIfAbsent(objectClass, beanClass);
        return existing != null ? existing : beanClass;
    }

    private BeanClass(Class<?> objectClass) {
        try {
            VISITED.get().put(objectClass, this);
            this.objectClass = objectClass;
            initFields();
        } catch (Exception e) {
            throw new IllegalStateException(e.getMessage(), e);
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
        ReflectionTools.doWithFields(objectClass, field -> {
            // 健壮性守卫：静态字段与非 bean 属性（缺 getter/setter）跳过——
            // 此类字段无法参与映射，此前 AbstractBeanField 构造直接抛异常导致整个 BeanClass 构造失败
            if (Modifier.isStatic(field.getModifiers())) {
                return;
            }
            // ignore 字段跳过：注解无关检测（AutoBind 系注解的 ignore() 属性），
            // 修复 @AutoBindField(ignore=true) 构造抛异常崩溃、@AutoBindExcelField(ignore=true) 未被排除
            if (isIgnoredField(field)) {
                return;
            }
            if (findReadMethod(field) == null || findWriteMethod(field) == null) {
                return;
            }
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

    public static Method findReadMethod(Field field) {
        return CLASS_READ_METHOD_CACHE.computeIfAbsent(field, key -> {
            String capitalized = Character.toUpperCase(field.getName().charAt(0)) + field.getName().substring(1);
            // get 前缀优先
            Method readMethod = ReflectionTools.findMethod(field.getDeclaringClass(), "get" + capitalized);
            if (readMethod != null) {
                return readMethod;
            }
            // is 前缀回退（JavaBeans 规范：boolean 属性惯例 getter 为 isXxx）
            return ReflectionTools.findMethod(field.getDeclaringClass(), "is" + capitalized);
        });
    }

    public static Method findWriteMethod(Field field) {
        return CLASS_WRITE_METHOD_CACHE.computeIfAbsent(field, key -> {
            String setterMethodName = "set" + Character.toUpperCase(field.getName().charAt(0)) + field.getName().substring(1);
            return ReflectionTools.findMethod(field.getDeclaringClass(), setterMethodName, field.getType());
        });
    }

    /**
     * 字段是否被 ignore 排除：注解无关检测 AutoBind 系注解（simple name 以 "AutoBind" 开头）
     * 的 ignore() 布尔属性——core 不依赖 integrations 即可识别 @AutoBindExcelField(ignore=true)。
     * 检测风格与 BeanFields.create/ResolveConfigs.create 的 "AutoBind" 前缀识别一致。
     *
     * @param field 目标字段
     * @return 任一 AutoBind 系注解 ignore()=true 时返回 true
     */
    private static boolean isIgnoredField(Field field) {
        for (Annotation annotation : field.getAnnotations()) {
            Class<? extends Annotation> annotationType = annotation.annotationType();
            String simpleName = annotationType.getSimpleName();
            if (simpleName == null || !simpleName.startsWith("AutoBind")) {
                continue;
            }
            try {
                Method ignoreMethod = annotationType.getMethod("ignore");
                if (ignoreMethod.getParameterCount() == 0
                        && ignoreMethod.getReturnType() == boolean.class
                        && Boolean.TRUE.equals(ignoreMethod.invoke(annotation))) {
                    return true;
                }
            } catch (Exception ignored) {
                // 无 ignore() 方法或调用失败：不视为忽略，交回默认路径
            }
        }
        return false;
    }

    /**
     * 获取beanclass对应的实际类型
     * @return
     */
    public Class<?> getActualClass() {
        return this.objectClass;
    }

}
