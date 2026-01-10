package cn.autobind.core.exception;

/**
 * 类型转换异常
 *
 * @author houqq
 * @date 2026年01月09日
 */
public class ConversionException extends AutoBindException {

    public ConversionException(){
        super();
    }

    public ConversionException(String message){
        super(message);
    }

    public ConversionException(String message, Throwable cause){
        super(message, cause);
    }
}
