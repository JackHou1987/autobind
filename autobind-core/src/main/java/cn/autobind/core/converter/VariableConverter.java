/**
 *
 */
package cn.autobind.core.converter;


import cn.autobind.core.ResolvableConverter;
import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.Result;
import cn.autobind.core.TypeWrapper;
import cn.autobind.core.mapper.DefaultResult;

/**
 *    泛型解析器
 * @author houqq
 * @date: 2025年6月16日
 *
 */
public class VariableConverter extends AbstractResolvableConverter {

    public static VariableConverter instance = new VariableConverter();

    private VariableConverter() {

    }

    @Override
    protected <T> Result<T> doConvert(Object source, TypeWrapper targetType, ResolveConfig config) {
        if (source == null) {
            return DefaultResult.successResult();
        }
        ResolvableConverter converter = ResolvableConverters.getConverter(targetType.resolve());
        if (converter != null) {
            Result<T> result = converter.convert(source, targetType, config);
            if (!result.success()) {
                return DefaultResult.errorResult(result.resultMsg());
            } else {
                return DefaultResult.successResult(result.instance());
            }
        } else {
            return DefaultResult.errorResult("can not convert source to target, can not find converter");
        }
    }

}
