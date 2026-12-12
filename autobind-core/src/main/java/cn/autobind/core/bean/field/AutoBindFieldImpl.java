package cn.autobind.core.bean.field;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.bean.AbstractBeanField;
import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.validator.Condition;
import cn.autobind.core.validator.Conditions;
import cn.autobind.core.utils.StringUtils;

import java.lang.reflect.Field;
import java.math.RoundingMode;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/03/27
 */
public class AutoBindFieldImpl extends AbstractBeanField {

    private final AutoBindField autoBindField;

    private final String displayName;

    private final Condition condition;

    public AutoBindFieldImpl(Field field, BeanClass beanClass, boolean beanType) {
        super(field, beanClass, beanType);
        this.autoBindField = field.getAnnotation(AutoBindField.class);
        if (autoBindField != null && autoBindField.ignore()) {
            throw new IllegalStateException("AutoBindField is required");
        }
        if (autoBindField != null) {
            if (!StringUtils.isNullOrEmpty(autoBindField.fieldName())) {
                displayName = autoBindField.fieldName();
            } else {
                displayName = field.getName();
            }
        } else {
            displayName = field.getName();
        }
        // Condition 构造后不可变，缓存避免每次 getCondition 重新创建
        if (autoBindField == null) {
            this.condition = Conditions.emptyCondition();
        } else {
            this.condition = Conditions.newCondition(autoBindField.condition(), autoBindField.errorMsg());
        }
    }

    @Override
    public String getFieldName() {
        return displayName;
    }


    @Override
    public Object getFieldAnnotation() {
        return autoBindField;
    }

    @Override
    public Class<?> getFieldAnnotationType() {
        return AutoBindField.class;
    }

    @Override
    public String getDefaultValue() {
        if (autoBindField == null) {
            return null;
        } else {
            return autoBindField.defaultValue();
        }
    }

    @Override
    public Condition getCondition() {
        return condition;
    }

    @Override
    public int scale() {
        if (autoBindField == null) {
            return 0;
        } else {
            return autoBindField.scale();
        }
    }

    @Override
    public RoundingMode getRoundingMode() {
        if (autoBindField == null) {
            return RoundingMode.HALF_UP;
        } else {
            return autoBindField.roundingMode();
        }
    }

    @Override
    public String getDateFormate() {
        if (autoBindField == null) {
            return "";
        } else {
            return autoBindField.dateFormat();
        }
    }

}
