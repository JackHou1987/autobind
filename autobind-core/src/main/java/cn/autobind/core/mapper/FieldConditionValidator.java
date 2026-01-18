package cn.autobind.core.mapper;

import cn.autobind.core.ValidationErrors;
import cn.autobind.core.Validator;
import com.google.common.base.Strings;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;

/**
 * validator
 *
 * @author jackhou1987
 * @version 1.0
 * @date 11/1/2026 下午2:44
 */
public class FieldConditionValidator implements Validator {

    private ExpressionParser parser;

    private String condition;

    private String errorMsg;

    private EvaluationContext context;

    private String fieldName;

    public FieldConditionValidator(EvaluationContext context, ExpressionParser parser, String fieldName, String condition, String errorMsg) {
        this.context = context;
        this.parser = parser;
        this.condition = condition;
        this.errorMsg = errorMsg;
        this.fieldName = fieldName;
    }

    @Override
    public void validate(Object object, ValidationErrors errors) {
        Expression exps = parser.parseExpression(condition);
        try {
            if (Boolean.FALSE.equals(exps.getValue(context, Boolean.class))) {
                if (!Strings.isNullOrEmpty(errorMsg)) {
                    errors.collectError(fieldName, fieldName + "." + errorMsg);
                } else {
                    errors.collectError(fieldName, fieldName + ".bind error");
                }
            }
        } catch (Exception e) {
            errors.collectError(fieldName, fieldName + "." + e.getMessage());
        }
    }
}
