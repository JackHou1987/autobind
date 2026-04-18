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
import java.util.List;
import java.util.Objects;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/04/03
 */
public class BeanValidator<T> {

    private List<Validator> internalValidators = new ArrayList<>();

    private BeanMapper<T> beanMapper;

    private EvaluationContext context;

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

    private void addValidator(Validator validator) {
        if (validator != null) {
            internalValidators.add(validator);
        }
    }

    private List<String> doValidate() {
        List<String> errorMsg = new ArrayList<>();
        if (!CollectionUtils.isEmpty(internalValidators)) {
            final Validator.ValidationErrors validationErrors = (fieldName, msg) -> errorMsg.add(msg);
            if (!CollectionUtils.isEmpty(internalValidators)) {
                internalValidators.stream().filter(Objects::nonNull)
                        .forEach(validator -> validator.validate(beanMapper.getTarget(), validationErrors));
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
