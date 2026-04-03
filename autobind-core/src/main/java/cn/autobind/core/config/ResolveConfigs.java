package cn.autobind.core.config;

import cn.autobind.core.AutoBindResolveConfig;
import cn.autobind.core.BeanField;
import cn.autobind.core.ResolveConfig;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;
import com.google.common.base.Strings;

import java.lang.annotation.Annotation;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/03/30
 */
public class ResolveConfigs {

    public static AutoBindResolveConfig defaultConfig() {
        return new AutoBindFieldResolveConfig();
    }

    public static ResolveConfig create(ResolveConfig resolveConfig, BeanField beanField) {
        if (beanField == null || resolveConfig == null) {
            throw new IllegalArgumentException("beanField and resolveConfig must not be null");
        }
        Object fieldAnnotation = beanField.getFieldAnnotation();
        if (!(fieldAnnotation instanceof Annotation)) {
            return new AutoBindFieldResolveConfig(resolveConfig);
        }
        try {
            Annotation annotation = (Annotation) fieldAnnotation;
            String annotationSimpleName = annotation.annotationType().getSimpleName();
            if (Strings.isNullOrEmpty(annotationSimpleName) || !annotationSimpleName.startsWith("AutoBind")) {
                return new AutoBindFieldResolveConfig(resolveConfig);
            }
            ResolveConfig config = ResolveConfigs.doCreate(annotation.annotationType(), resolveConfig);
            return config.merge(beanField);
        } catch (Exception e) {
            throw new IllegalStateException("Could not create resolve config", e);
        }
    }

    public static ResolveConfig create(BeanField beanField) {
        if (beanField == null) {
            throw new IllegalArgumentException("beanField must not be null");
        }
        Object fieldAnnotation = beanField.getFieldAnnotation();
        if (!(fieldAnnotation instanceof Annotation)) {
            return new AutoBindFieldResolveConfig();
        }
        try {
            Annotation annotation = (Annotation) fieldAnnotation;
            String annotationSimpleName = annotation.annotationType().getSimpleName();
            if (Strings.isNullOrEmpty(annotationSimpleName) || !annotationSimpleName.startsWith("AutoBind")) {
                return new AutoBindFieldResolveConfig();
            }
            ResolveConfig config = ResolveConfigs.doCreate(annotation.annotationType());
            return config.merge(beanField);
        } catch (Exception e) {
            throw new IllegalStateException("Could not create resolve config", e);
        }
    }

    private static ResolveConfig doCreate(Class<?> annotationType) throws Exception {
        String classSimpleName = annotationType.getSimpleName();
        String packageName = TypeUtils.getClassPackageName(annotationType);
        Class<?> configClass = Class.forName(packageName + ".config." + classSimpleName + "ResolveConfig");
        return CastUtils.castSafe(configClass.getDeclaredConstructor().newInstance());
    }

    private static ResolveConfig doCreate(Class<?> annotationType, ResolveConfig config) throws Exception {
        String classSimpleName = annotationType.getSimpleName();
        String packageName = TypeUtils.getClassPackageName(annotationType);
        Class<?> configClass = Class.forName(packageName + ".config." + classSimpleName + "ResolveConfig");
        return CastUtils.castSafe(configClass.getDeclaredConstructor(ResolveConfig.class).newInstance(config));
    }
}
