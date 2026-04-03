package cn.autobind.core.bean;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.BeanField;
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

    public static BeanField create(Field field) {
        if (field == null) {
            throw new IllegalArgumentException("field cannot be null");
        }
        Annotation[] fieldAnnotations = field.getAnnotations();
        if (fieldAnnotations.length == 0) {
            return create(AutoBindField.class, field);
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
            return create(annotationClass, field);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static BeanField create(Class<? extends Annotation> annotationClass, Field field) {
        Class<?> annotationType = annotationClass;
        if (annotationType == null) {
            annotationType = AutoBindField.class;
        }
        Map<Class<?>, BeanField> beanFieldMap = fieldMap.computeIfAbsent(field, k -> new ConcurrentHashMap<>());
        return beanFieldMap.computeIfAbsent(annotationType, key -> doCreate(key, field));
    }

    private static BeanField doCreate(Class<?> annotationType, Field field) {
        String classSimpleName = annotationType.getSimpleName();
        String packageName = TypeUtils.getClassPackageName(annotationType);
        try {
            Class<?> fieldWrapper = Class.forName(packageName + ".bean." + classSimpleName + "Impl");
            return CastUtils.castSafe(fieldWrapper.getDeclaredConstructor(Field.class).newInstance(field));
        } catch (Exception e) {
            return null;
        }
    }

}
