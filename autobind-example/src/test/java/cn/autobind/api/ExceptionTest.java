package cn.autobind.api;


import cn.autobind.api.pojo.basic.Source;
import cn.autobind.api.pojo.basic.Target;
import cn.autobind.core.Result;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Optional;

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
