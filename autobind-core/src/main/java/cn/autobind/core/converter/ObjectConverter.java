/**
 *
 */
package cn.autobind.core.converter;


import cn.autobind.core.ResolveConfig;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.ResolvableConverter;
import cn.autobind.core.Result;
import cn.autobind.core.mapper.DefaultResult;
import cn.autobind.core.utils.CastUtils;

/**
 * @ClassName: ObjectConverter
 * @Description: TODO
 * @author houqq
 * @date: 2025年8月27日
 *
 */
public class ObjectConverter implements ResolvableConverter {

    public static ObjectConverter instance = new ObjectConverter();

    private ObjectConverter() {

    }

    @Override
    public <T> Result<T> convert(Object source, TypeInfo targetType, ResolveConfig config) {
        return DefaultResult.successResult(CastUtils.castSafe(source));
    }

}
