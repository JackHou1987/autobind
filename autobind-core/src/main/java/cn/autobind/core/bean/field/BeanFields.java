package cn.autobind.core.bean.field;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.exception.AutoBindException;
import cn.autobind.core.utils.StringUtils;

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

    private static final Map<Field, BeanField> fieldMap = new ConcurrentHashMap<>();

    private static final Map<Field, Annotation[]> fieldAnnotationMap = new ConcurrentHashMap<>();

    public static BeanField create(Field field, BeanClass beanClass, boolean beanType) {
        if (field == null || beanClass == null) {
            throw new IllegalArgumentException("field or beanClass cannot be null");
        }
        Annotation[] fieldAnnotations = fieldAnnotationMap.computeIfAbsent(field, k -> field.getAnnotations());
        if (fieldAnnotations.length == 0) {
            return create(AutoBindField.class, field, beanClass, beanType);
        } else {
            try {
                Class<? extends Annotation> annotationClass = AutoBindField.class;
                for (Annotation annotation : fieldAnnotations) {
                    String annotationSimpleName = annotation.annotationType().getSimpleName();
                    if (!StringUtils.isNullOrEmpty(annotationSimpleName) && annotationSimpleName.startsWith("AutoBind")) {
                        annotationClass = annotation.annotationType();
                        break;
                    }
                }
                return create(annotationClass, field, beanClass, beanType);
            } catch (Exception e) {
                throw new AutoBindException("create field error", e);
            }
        }
    }

    private static BeanField create(Class<? extends Annotation> annotationClass, Field field, BeanClass beanClass, boolean beanType) {
        return fieldMap.computeIfAbsent(field, k -> doCreate(field, beanClass, beanType));
    }

    private static BeanField doCreate(Field field, BeanClass beanClass, boolean beanType) {
        // 扩展点分派：外部模块（如 integrations 的 @AutoBindExcelField）经 BeanFieldFactory
        // 注册注解专属字段实现；无命中回退默认 AutoBindFieldImpl（@AutoBindField / 无注解）
        return BeanFieldFactoryRegistry.create(field, beanClass, beanType);
    }

}
