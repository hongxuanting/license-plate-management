package org.example.service.impl;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlateRecognitionServiceImplTest {

    @Test
    void parsePlateResultSupportsBaiduObjectWordsResult() throws Exception {
        PlateRecognitionServiceImpl service = new PlateRecognitionServiceImpl();
        Method method = PlateRecognitionServiceImpl.class.getDeclaredMethod("parsePlateResult", String.class);
        method.setAccessible(true);

        String response = "{"
                + "\"log_id\":123,"
                + "\"words_result\":{\"number\":\"苏D66666\",\"color\":\"blue\"}"
                + "}";

        String plateNumber = (String) method.invoke(service, response);

        assertEquals("苏D66666", plateNumber);
    }
}
