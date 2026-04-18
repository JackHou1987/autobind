package cn.autobind.core.validator;

import cn.autobind.core.bean.BeanField;
import com.google.common.base.Strings;
import org.springframework.expression.*;
import org.springframework.expression.spel.standard.SpelExpressionParser;

/**
 * validator
 *
 * @author jackhou1987
 * @version 1.0
 * @date 11/1/2026 下午2:44
 */
public class FieldConditionValidator implements Validator {

    private final ExpressionParser parser;

    private final EvaluationContext context;

    private final BeanField beanField;

    public FieldConditionValidator(EvaluationContext context, BeanField beanField) {
        if (context == null || beanField == null) {
            throw new IllegalArgumentException("context or parser or beanField is null");
        }
        this.context = context;
        this.parser = new SpelExpressionParser();
        this.beanField = beanField;
    }

    @Override
    public void validate(Object object, ValidationErrors errors) {
        if (beanField.getCondition() == null || beanField.getCondition().isEmpty()) {
            return;
        }
        Condition condition = beanField.getCondition();
        Expression exps = parser.parseExpression(condition.getCondition());
        try {
            if (Boolean.FALSE.equals(exps.getValue(context, Boolean.class))) {
                if (!Strings.isNullOrEmpty(condition.getErrorMsg())) {
                    errors.collectError(beanField.getFieldName(), beanField.getFieldName() + "." + condition.getErrorMsg());
                } else {
                    errors.collectError(beanField.getFieldName(), beanField.getFieldName() + ".bind error");
                }
            }
        } catch (Exception e) {
            errors.collectError(beanField.getFieldName(), beanField.getFieldName() + "." + e.getMessage());
        }
    }
}
