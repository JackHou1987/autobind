package cn.autobind.core.bean.field;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;
import com.google.common.base.Strings;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/03/27
 */
public class BeanFields {

    private static final Map<Field, Map<Class<?>, BeanField>> fieldMap = new ConcurrentHashMap<>();

    public static BeanField create(Field field, BeanClass beanClass) {
        if (field == null || beanClass == null) {
            throw new IllegalArgumentException("field or beanClass cannot be null");
        }
        Annotation[] fieldAnnotations = field.getAnnotations();
        if (fieldAnnotations.length == 0) {
            return create(AutoBindField.class, field, beanClass);
        }
        try {
            Class<? extends Annotation> annotationClass = AutoBindField.class;
            for (Annotation annotation : fieldAnnotations) {
                String annotationSimpleName = annotation.annotationType().getSimpleName();
                if (!Strings.isNullOrEmpty(annotationSimpleName) && annotationSimpleName.startsWith("AutoBind")) {
                    annotationClass = annotation.annotationType();
                    break;
                }
            }
            return create(annotationClass, field, beanClass);
        } catch (Exception e) {
            return null;
        }
    }

    private static BeanField create(Class<? extends Annotation> annotationClass, Field field, BeanClass beanClass) {
        Class<?> annotationType = annotationClass;
        if (annotationType == null) {
            annotationType = AutoBindField.class;
        }
        Map<Class<?>, BeanField> beanFieldMap = fieldMap.computeIfAbsent(field, k -> new ConcurrentHashMap<>());
        return beanFieldMap.computeIfAbsent(annotationType, key -> doCreate(key, field, beanClass));
    }

    private static BeanField doCreate(Class<?> annotationType, Field field, BeanClass beanClass) {
        String classSimpleName = annotationType.getSimpleName();
        String packageName = TypeUtils.getClassPackageName(annotationType);
        try {
            Class<?> fieldClass = Class.forName(packageName + ".bean.field." + classSimpleName + "Impl");
            return CastUtils.castSafe(fieldClass.getDeclaredConstructor(Field.class, BeanClass.class).newInstance(field, beanClass));
        } catch (Exception e) {
            return null;
        }
    }

}
