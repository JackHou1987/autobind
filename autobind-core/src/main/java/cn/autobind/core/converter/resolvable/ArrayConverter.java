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
import cn.autobind.core.type.Types;
import cn.autobind.core.mapper.generater.Generaters;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;

import java.lang.reflect.Array;
import java.lang.reflect.GenericArrayType;
import java.util.List;

/**
 * @ClassName: ArrayConverter
 * @Description: 数组转换器
 * @author houqq
 * @date: 2025年6月16日
 *
 */
public class ArrayConverter extends AbstractResolvableConverter {

    public static ArrayConverter instance = new ArrayConverter();

    private ArrayConverter() {

    }

    @Override
    protected <T> Result<T> doConvert(Object object, TypeInfo targetType, ResolveConfig config) {
        if (!TypeUtils.isArrayClass(targetType.resolve())) {
            return DefaultResult.errorResult("target type must be array");
        }
        if (config != null && config.fastMode()) {
            ResolvableConverter converter = Generaters.arrayConverterGenerater(targetType).generate(object.getClass());
            if (converter == null) {
                return DefaultResult.errorResult("generate array resolver error");
            } else {
                return converter.convert(object, targetType, config);
            }
        }
        List<Object> source = TypeUtils.arrayOrCollectionToList(object);
        // component type是数组类型
        if (targetType.getComponentType().getType() instanceof GenericArrayType
                || TypeUtils.isArrayClass(targetType.getComponentType().resolve())) {
            TypeInfo componentType = Types.getAndResolveComponentNonArrayType(targetType);
            Class<?> componentClass = TypeUtils.getArrayClass(componentType.resolveOrObject(), TypeUtils.getArrayTypeDimension(targetType.getComponentType().getType()));
            return convertArray(ArrayConverter.instance, targetType.getComponentType(), config, source, componentClass);
        } else { // 子类型非数组类型
            TypeInfo componentType = Types.getAndResolveComponentNonArrayType(targetType);
            ResolvableConverter valueConverter = ResolvableConverters.getConverter(componentType.resolve());
            if (valueConverter != null) {
                return convertArray(valueConverter, targetType.getComponentType(), config, source, componentType.resolveOrObject());
            } else {
                return DefaultResult.errorResult("can not convert source to target, converter not found");
            }
        }
    }

    private <T> Result<T> convertArray(ResolvableConverter converter, TypeInfo componentType, ResolveConfig config, List<Object> source, Class<?> componentNonArrayClass) {
        Object targetArray = Array.newInstance(componentNonArrayClass, source.size());
        for (int i = 0; i < source.size(); i++) {
            Result<Object> value = converter.convert(source.get(i), componentType, config);
            if (!value.success()) {
                return DefaultResult.errorResult(CastUtils.castSafe(Array.newInstance(componentNonArrayClass, source.size())), value.resultMsg());
            } else {
                Array.set(targetArray, i, value.instance());
            }
        }
        return DefaultResult.successResult(CastUtils.castSafe(targetArray));
    }

}
