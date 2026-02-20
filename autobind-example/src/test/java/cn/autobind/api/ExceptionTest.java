package cn.autobind.api;


import cn.autobind.api.pojo.basic.Source;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;


/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/18
 */
@RunWith(MockitoJUnitRunner.class)
public class ExceptionTest {

    @Test
    public void testConvertWithInvalidTarget() {
        Source source = new Source();
        AutoBind.convert(source, java.sql.Connection.class);
    }
}
