package cn.autobind.core.config;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.ResolveConfig;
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
            ResolveConfig config = new AutoBindFieldResolveConfig(resolveConfig);
            return config.merge(beanField);
        } catch (Exception e) {
            throw new IllegalStateException("Could not create resolve config", e);
        }
    }

}
