/**
 *
 */
package cn.autobind.core.converter;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.ResolveConfig;
import cn.autobind.core.converter.spi.ConverterProvider;

/**
 *   自定义转换器，通过AutoBindField注解或者SPI加载，转换有如下优先级,从高到低
 * <ol>
 * <li>通过{@link ResolveConfig#customConverter()}配置的converter
 * <li>通过{@link AutoBindField#customConverter}指定了单字段局部customer
 * <li>通过spi配置config converter，参考{@link ConverterProvider#getSPIConverter}
 * <li>内部converter，参考 {@link ResolvableConverter}
 * </ol>
 * @author houqq
 * @date: 2025年10月21日
 * @see AutoBindField#customConverter
 * @see ConverterProvider#getSPIConverter
 */
@FunctionalInterface
public interface Converter<S, T> {

    T convert(S source);
}
