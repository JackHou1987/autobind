package cn.autobind.core.validator;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.mapper.BeanMapper;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.result.Result;
import cn.autobind.core.utils.StringUtils;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/04/03
 */
public class BeanValidator<T> {

    private final List<Validator> internalValidators = new ArrayList<>();

    private final BeanMapper<T> beanMapper;

    private final T target;

    /**
     * SpEL 求值上下文：懒构造（见 context()），首次加入校验器时创建
     */
    private EvaluationContext evaluationContext;

    /**
     * 每次转换调用创建一个校验器实例：mapper 会被缓存复用，
     * 校验器列表与校验上下文必须按调用隔离，
     * 否则校验器随调用累积、并发调用相互污染
     */
    public BeanValidator(BeanMapper<T> beanMapper, T target) {
        if (beanMapper == null || target == null) {
            throw new IllegalArgumentException("beanMapper and target must not be null");
        }
        this.beanMapper = beanMapper;
        this.target = target;
        // SpEL 上下文懒构造（见 context()）：无校验场景零构造开销
    }

    /**
     * SpEL 求值上下文懒构造：仅首个校验器加入时创建。
     * 无校验场景（validationEnable=false 且无全局校验器/字段转换失败）占转换调用的绝大多数，
     * 每次转换构造 StandardEvaluationContext（SpEL 内部多重集合）是纯浪费
     */
    private EvaluationContext context() {
        if (evaluationContext == null) {
            evaluationContext = new StandardEvaluationContext(target);
        }
        return evaluationContext;
    }

    public void addConditionValidator(BeanField beanField) {
        if (beanField == null
                || beanField.getCondition() == null
                || beanField.getCondition().isEmpty()
                || beanMapper.getConfig() == null
                || !beanMapper.getConfig().validationEnable()) {
            return;
        }
        addValidator(new FieldConditionValidator(context(), beanField));
    }

    public void addGlobalValidator(Validator validator) {
        if (validator != null) {
            addValidator(validator);
        }
    }

    private void addValidator(Validator validator) {
        if (validator != null) {
            internalValidators.add(validator);
        }
    }

    private List<String> doValidate() {
        if ((internalValidators == null || internalValidators.isEmpty())) {
            return Collections.emptyList();
        }
        List<String> errorMsg = new ArrayList<>();
        final Validator.ValidationErrors validationErrors = (fieldName, msg) -> errorMsg.add(msg);
        for (Validator validator : internalValidators) {
            if (validator != null) {
                validator.validate(target, validationErrors);
            }
        }
        return errorMsg;
    }

    /**
     * @Title: validate
     * @Description: 执行实际的字段校验，该逻辑会将每个字段的condition校验器和global校验器一一做校验处理
     */
    public Result<T> validate() {
        List<String> errorMsgs = doValidate();
        T instance = target;
        if ((errorMsgs == null || errorMsgs.isEmpty())) {
            return DefaultResult.successResult(instance);
        } else {
            String errorMsg = errorMsgs.get(0);
            if (StringUtils.isNullOrEmpty(errorMsg)) {
                return DefaultResult.successResult(instance);
            } else {
                return DefaultResult.errorResult(instance, errorMsg);
            }
        }
    }


}
