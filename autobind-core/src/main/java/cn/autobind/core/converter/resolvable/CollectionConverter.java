/**
 *
 */
package cn.autobind.core.converter.resolvable;

import cn.autobind.core.*;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.result.Result;
import cn.autobind.core.type.Types;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;

import java.util.Collection;
import java.util.List;


/**
 * @ClassName: CollectionConverter
 * @Description: TODO
 * @author houqq
 * @date: 2025年6月16日
 */
public class CollectionConverter extends AbstractResolvableConverter {

    public static CollectionConverter instance = new CollectionConverter();

    private CollectionConverter() {

    }

    @Override
    protected <T> Result<T> doConvert(Object object, TypeInfo targetType, ResolveConfig config) {
        if (!TypeUtils.isCollectionClass(targetType.resolve())) {
            return DefaultResult.errorResult("object can not be null");
        }
//        if (config instanceof AutoBindResolveConfig && ((AutoBindResolveConfig) config).lazyMode()) {
//            return ResolvableConverters.getLazyLoadConverter().convert(object, targetType, config);
//        }
        List<Object> source = TypeUtils.arrayOrCollectionToList(object);
        TypeInfo genericType = Types.getAndResolveGenericType(targetType, 0);
        ResolvableConverter valueConverter = ResolvableConverters.getConverter(genericType.resolve());
        if (valueConverter != null) {
            Collection<Object> resultCollection = TypeUtils.createCollection(targetType.resolve());
            for (Object element : source) {
                if (element == null) {
                    continue;
                }
                Result<Object> childResult = valueConverter.convert(element, genericType, config);
                if (!childResult.success()) {
                    return DefaultResult.errorResult(CastUtils.castSafe(TypeUtils.createCollection(targetType.resolve())), childResult.resultMsg());
                } else {
                    resultCollection.add(childResult.instance());
                }
            }
            return DefaultResult.successResult(CastUtils.castSafe(resultCollection));
        } else {
            Collection<Object> resultCollection = TypeUtils.createCollection(targetType.resolve());
            Class<?> genericClass = genericType.resolveOrObject();
            if (genericClass == Object.class) {
                source.forEach(element -> {
                    if (element != null) {
                        resultCollection.add(element);
                    }
                });
                return DefaultResult.successResult(CastUtils.castSafe(resultCollection));
            } else {
                return DefaultResult.errorResult(CastUtils.castSafe(resultCollection), "can not convert source to target, can not find converter");
            }
        }
    }
}
