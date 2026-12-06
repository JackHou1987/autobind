package cn.autobind.core.validator;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.mapper.BeanMapper;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.result.Result;
import com.google.common.base.Strings;
import org.apache.commons.collections4.CollectionUtils;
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

    private final EvaluationContext context;

    public BeanValidator(BeanMapper<T> beanMapper) {
        if (beanMapper == null) {
            throw new IllegalArgumentException("beanMapper must not be null");
        }
        this.beanMapper = beanMapper;
        context = new StandardEvaluationContext(beanMapper.getTarget());
    }

    public void addConditionValidator(BeanField beanField) {
        if (beanField == null
                || beanField.getCondition() == null
                || beanField.getCondition().isEmpty()
                || beanMapper.getConfig() == null
                || !beanMapper.getConfig().validationEnable()) {
            return;
        }
        addValidator(new FieldConditionValidator(context, beanField));
    }

    public void addGlobalValidator(Validator validator) {
        if (validator != null) {
            addValidator(validator);
        }
    }

    /**
     * 重置本转换周期的校验器列表。
     * mapper 实例会被缓存复用，校验器列表必须按周期清空，
     * 否则随调用次数不断累积，导致校验开销无限增长并重复上报历史错误
     */
    public void reset() {
        internalValidators.clear();
    }

    private void addValidator(Validator validator) {
        if (validator != null) {
            internalValidators.add(validator);
        }
    }

    private List<String> doValidate() {
        if (CollectionUtils.isEmpty(internalValidators)) {
            return Collections.emptyList();
        }
        List<String> errorMsg = new ArrayList<>();
        final Validator.ValidationErrors validationErrors = (fieldName, msg) -> errorMsg.add(msg);
        for (Validator validator : internalValidators) {
            if (validator != null) {
                validator.validate(beanMapper.getTarget(), validationErrors);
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
        T instance = beanMapper.getTarget();
        if (CollectionUtils.isEmpty(errorMsgs)) {
            return DefaultResult.successResult(instance);
        } else {
            String errorMsg = errorMsgs.get(0);
            if (Strings.isNullOrEmpty(errorMsg)) {
                return DefaultResult.successResult(instance);
            } else {
                return DefaultResult.errorResult(instance, errorMsg);
            }
        }
    }


}
