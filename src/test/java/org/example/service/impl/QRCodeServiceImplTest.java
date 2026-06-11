package org.example.service.impl;

import org.example.entity.VehicleRecord;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QRCodeServiceImplTest {

    @Test
    void qrCodeContentIsWechatFriendlyRecordUrl() throws Exception {
        QRCodeServiceImpl service = new QRCodeServiceImpl();
        ReflectionTestUtils.setField(service, "publicBaseUrl", "http://192.168.1.10:8081");

        VehicleRecord record = new VehicleRecord();
        record.setId("record-123");

        Method method = QRCodeServiceImpl.class.getDeclaredMethod("buildQRCodeContent", VehicleRecord.class);
        method.setAccessible(true);

        String content = (String) method.invoke(service, record);

        assertEquals("http://192.168.1.10:8081/api/vehicle/public-detail/record-123", content);
    }
}
