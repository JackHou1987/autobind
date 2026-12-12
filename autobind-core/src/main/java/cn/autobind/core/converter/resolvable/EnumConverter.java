/**
 *
 */
package cn.autobind.core.converter.resolvable;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.result.Result;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.type.Types;
import cn.autobind.core.utils.CastUtils;

import java.util.Objects;


/**
 * @ClassName: EnumConverter
 * @Description: TODO
 * @author houqq
 * @date: 2025年9月1日
 */
public class EnumConverter extends AbstractResolvableConverter {

    public static EnumConverter instance = new EnumConverter();

    private EnumConverter() {

    }

    @Override
    protected <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config) {
        if (targetType == null || targetType.resolve() == null) {
            return DefaultResult.errorResult("target class can not be null");
        }
        if (source == null) {
            return DefaultResult.successResult();
        }
        Class<?> resolveClass = targetType.resolve();
        if (!resolveClass.isEnum()) {
            return DefaultResult.errorResult("target should be enum");
        }
        try {
            if (source instanceof String) {
                return findMatchedEnum(resolveClass, (String) source);
            } else {
                Result<Object> childResult = convertToString(source, config);
                if (childResult.success()) {
                    return findMatchedEnum(resolveClass, ((String) childResult.instance()));
                } else {
                    throw new IllegalStateException("can not convert source to enum, no matched name");
                }
            }
        } catch (Exception e) {
            return DefaultResult.errorResult(e.getMessage());
        }
    }

    private <T> Result<T> findMatchedEnum(Class<?> enumClass, String name) {
        Enum<?>[] enums = (Enum<?>[]) enumClass.getEnumConstants();
        for (Enum<?> anEnum : enums) {
            String enumName = anEnum.name();
            if (Objects.equals(name, enumName)) {
                return CastUtils.castSafe(DefaultResult.successResult(anEnum));
            }
        }
        throw new IllegalStateException("can not convert source to enum, no matched name");
    }

    private Result<Object> convertToString(Object source, ResolveConfig config) throws Exception {
        Result<Object> result = ResolvableConverters.getConverter(String.class).convert(source, Types.getType(String.class), config);
        if (!result.success()) {
            return DefaultResult.errorResult(result.resultMsg());
        } else {
            return DefaultResult.successResult(result.instance());
        }
    }

}
