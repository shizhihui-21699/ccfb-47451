package org.ahsi.qcert.rule;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** CheckReport 与数据库 JSON 字符串互转。 */
@Converter
public class CheckReportConverter implements AttributeConverter<CheckReport, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    @Override
    public String convertToDatabaseColumn(CheckReport attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(attribute);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("CheckReport 序列化失败", e);
        }
    }

    @Override
    public CheckReport convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readValue(dbData, CheckReport.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("CheckReport 反序列化失败: " + dbData, e);
        }
    }
}
