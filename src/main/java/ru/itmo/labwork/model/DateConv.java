package ru.itmo.labwork.model;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;
import java.sql.Timestamp;
import java.time.ZoneId;
import java.time.ZonedDateTime;

@Converter(autoApply = true)
public class DateConv implements AttributeConverter<ZonedDateTime, Timestamp> {

    @Override
    public Timestamp convertToDatabaseColumn(ZonedDateTime v) {
        return v == null ? null : Timestamp.from(v.toInstant());
    }

    @Override
    public ZonedDateTime convertToEntityAttribute(Timestamp v) {
        return v == null ? null : ZonedDateTime.ofInstant(v.toInstant(), ZoneId.systemDefault());
    }
}
