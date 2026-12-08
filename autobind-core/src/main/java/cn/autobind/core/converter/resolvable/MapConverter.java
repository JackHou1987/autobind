/**
 *
 */
package cn.autobind.core.converter.resolvable;

import cn.autobind.core.*;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.mapper.AbstractBeanMapper;
import cn.autobind.core.mapper.BeanMappers;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.result.Result;
import cn.autobind.core.type.Types;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;

import java.util.Map;



/**
 * map对象转换器
 * @author houqq
 * @date: 2025年6月16日
 */
public class MapConverter extends AbstractResolvableConverter {

    public static MapConverter instance = new MapConverter();

    private MapConverter() {
    }

    @Override
    protected <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config) {
        if (!TypeUtils.isMapClass(targetType.resolve())) {
            return DefaultResult.errorResult("source or target type can not be null");
        }
        if (source == null) {
            return DefaultResult.successResult(CastUtils.castSafe(TypeUtils.createMap(targetType.resolve())));
        }
        if (!(source instanceof Map) && !TypeUtils.isJavaBeanClass(source.getClass())) {
            return DefaultResult.errorResult("source type must be java bean or map");
        }
        ResolvableConverter keyConverter = this.getConverter(targetType, 0);
        ResolvableConverter valueConverter = this.getConverter(targetType, 1);
        if (keyConverter == null || valueConverter == null) {
            return DefaultResult.errorResult("can not convert source to target, converter not found");
        }
        Map<Object, Object> resultMap = TypeUtils.createMap(targetType.resolve());
        Map<?, Object> mapSource = getAndConvertSource(source, targetType, config);
        TypeInfo keyType = Types.getAndResolveGenericType(targetType, 0);
        TypeInfo valueType = Types.getAndResolveGenericType(targetType, 1);
        for (Map.Entry<?, Object> entry : mapSource.entrySet()) {
            Result<Object> keyResult = keyConverter.convert(entry.getKey(), keyType, config);
            Result<Object> valueResult = valueConverter.convert(entry.getValue(), valueType, config);
            if (!keyResult.success()) {
                return DefaultResult.errorResult(CastUtils.castSafe(TypeUtils.createMap(targetType.resolve())), keyResult.resultMsg());
            }
            if (!valueResult.success()) {
                return DefaultResult.errorResult(CastUtils.castSafe(TypeUtils.createMap(targetType.resolve())), valueResult.resultMsg());
            }
            resultMap.put(keyResult.instance(), valueResult.instance());
        }
        return DefaultResult.successResult(CastUtils.castSafe(resultMap));
    }

    private Map<?, Object> getAndConvertSource(Object source, TypeInfo targetType, ResolveConfig config) {
        if (source instanceof Map) {
            return CastUtils.castSafe(source);
        } else {
            Map<String, Object> beanMap = BeanMappers.getMapper(source.getClass(), targetType, config).beanToMap(source);
            // source 侧格式化属性渲染到 map（合并语义：注解值 + 无注解字段的全局值）；
            // bean→map 输出无目标侧转换，渲染是全局格式生效的唯一位置
            AbstractBeanMapper.renderSourceFieldAnnotations(source, beanMap, config);
            return beanMap;
        }
    }

    private ResolvableConverter getConverter(TypeInfo targetType, int genericIndex) {
        TypeInfo genericType = Types.getAndResolveGenericType(targetType, genericIndex);
        return ResolvableConverters.getConverter(genericType.resolveOrObject());
    }

}
