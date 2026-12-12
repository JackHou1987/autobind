package cn.autobind.core.validator;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.utils.StringUtils;
import org.springframework.expression.*;
import org.springframework.expression.spel.standard.SpelExpressionParser;

import java.util.concurrent.ConcurrentHashMap;

/**
 * validator
 *
 * @author jackhou1987
 * @version 1.0
 * @date 11/1/2026 下午2:44
 */
public class FieldConditionValidator implements Validator {

    private static final ConcurrentHashMap<String, Expression> EXPRESSION_CACHE = new ConcurrentHashMap<>();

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
        // SpEL 解析开销大，按条件文本缓存已解析表达式复用
        Expression exps = EXPRESSION_CACHE.computeIfAbsent(condition.getCondition(), parser::parseExpression);
        try {
            if (Boolean.FALSE.equals(exps.getValue(context, Boolean.class))) {
                if (!StringUtils.isNullOrEmpty(condition.getErrorMsg())) {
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
