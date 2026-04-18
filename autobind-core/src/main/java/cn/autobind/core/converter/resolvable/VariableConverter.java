/**
 *
 */
package cn.autobind.core.converter.resolvable;


import cn.autobind.core.ResolveConfig;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.result.Result;
import cn.autobind.core.result.DefaultResult;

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
    protected <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config) {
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
