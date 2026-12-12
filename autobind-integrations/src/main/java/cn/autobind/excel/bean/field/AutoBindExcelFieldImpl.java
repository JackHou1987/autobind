package cn.autobind.excel.bean.field;

import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.AbstractBeanField;
import cn.autobind.core.validator.Condition;
import cn.autobind.core.validator.Conditions;
import cn.autobind.excel.AutoBindExcelField;
import cn.autobind.core.utils.StringUtils;

import java.lang.reflect.Field;
import java.math.RoundingMode;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/03/27
 */
public class AutoBindExcelFieldImpl extends AbstractBeanField {

    private final AutoBindExcelField autoBindExcelField;

    private final String displayName;

    public AutoBindExcelFieldImpl(Field field, BeanClass beanClass, boolean beanType) {
        super(field, beanClass, beanType);
        this.autoBindExcelField = field.getAnnotation(AutoBindExcelField.class);
        if (this.autoBindExcelField == null || this.autoBindExcelField.ignore()) {
            throw new IllegalStateException("AutoBindExcelField is required");
        }
        if (!StringUtils.isNullOrEmpty(autoBindExcelField.excelName())) {
            displayName = autoBindExcelField.excelName();
        } else {
            displayName = field.getName();
        }
    }

    @Override
    public AutoBindExcelField getFieldAnnotation() {
        return autoBindExcelField;
    }

    @Override
    public Class<?> getFieldAnnotationType() {
        return AutoBindExcelField.class;
    }

    @Override
    public String getDefaultValue() {
        if (autoBindExcelField == null) {
            return null;
        } else {
            return autoBindExcelField.defaultValue();
        }
    }

    @Override
    public String getFieldName() {
        return displayName;
    }

    @Override
    public Condition getCondition() {
        if (autoBindExcelField == null) {
            return Conditions.emptyCondition();
        } else {
            return Conditions.newCondition(autoBindExcelField.condition(), autoBindExcelField.errorMsg());
        }
    }

    @Override
    public int scale() {
        if (autoBindExcelField == null) {
            return 0;
        } else {
            return autoBindExcelField.scale();
        }
    }

    @Override
    public RoundingMode getRoundingMode() {
        if (autoBindExcelField == null) {
            return RoundingMode.HALF_UP;
        } else {
            return autoBindExcelField.roundingMode();
        }
    }

    @Override
    public String getDateFormate() {
        if (autoBindExcelField == null) {
            return "";
        } else {
            return autoBindExcelField.dateFormat();
        }
    }

}
