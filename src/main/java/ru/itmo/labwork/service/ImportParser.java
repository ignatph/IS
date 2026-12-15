package ru.itmo.labwork.service;

import ru.itmo.labwork.model.*;
import javax.json.*;
import javax.json.stream.JsonParser;
import java.io.InputStream;
import java.util.Arrays;

final class ImportParser {
    private ImportParser() {}

    static JsonArray read(InputStream input) {
        try (JsonParser parser = Json.createParser(input)) {
            if (!parser.hasNext() || parser.next() != JsonParser.Event.START_ARRAY)
                throw new IllegalArgumentException("Ожидается массив JSON.");
            JsonArray rows = parser.getArray();
            if (parser.hasNext() || rows.isEmpty())
                throw new IllegalArgumentException("Нужен один непустой массив JSON.");
            return rows;
        } catch (JsonException ex) {
            throw new IllegalArgumentException("Некорректный JSON. Проверьте синтаксис файла.", ex);
        }
    }

    static LabWork map(JsonValue row) {
        JsonObject obj = object(row, "LabWork", "name", "description", "difficulty", "minimalPoint",
                "personalQualitiesMinimum", "personalQualitiesMaximum", "coordinates", "discipline", "author");
        LabWork work = new LabWork();
        work.setName(string(obj, "name"));
        work.setDescription(string(obj, "description"));
        work.setDifficulty(choice(obj, "difficulty", Difficulty.class));
        work.setMinimalPoint(number(obj, "minimalPoint").doubleValue());
        work.setPersonalQualitiesMaximum(number(obj, "personalQualitiesMaximum").doubleValue());
        if (present(obj, "personalQualitiesMinimum"))
            work.setPersonalQualitiesMinimum((float) number(obj, "personalQualitiesMinimum").doubleValue());

        work.setCoordinates(coordinates(obj.get("coordinates")));
        work.setDiscipline(discipline(obj.get("discipline")));
        work.setAuthor(author(obj.get("author")));
        return work;
    }

    private static Coordinates coordinates(JsonValue value) {
        JsonObject coords = object(value, "coordinates", "x", "y");
        Coordinates c = new Coordinates();
        c.setX(integer(coords, "x"));
        c.setY((float) number(coords, "y").doubleValue());
        return c;
    }

    private static Discipline discipline(JsonValue value) {
        JsonObject disc = object(value, "discipline", "name", "selfStudyHours");
        Discipline d = new Discipline();
        d.setName(string(disc, "name"));
        if (present(disc, "selfStudyHours")) d.setSelfStudyHours(integer(disc, "selfStudyHours"));
        return d;
    }

    private static Person author(JsonValue value) {
        JsonObject author = object(value, "author", "name", "height", "eyeColor",
                "hairColor", "nationality", "location");
        Person p = new Person();
        p.setName(string(author, "name"));
        p.setHeight(number(author, "height").doubleValue());
        p.setEyeColor(choice(author, "eyeColor", Color.class));
        p.setHairColor(choice(author, "hairColor", Color.class));
        p.setNationality(choice(author, "nationality", Country.class));
        if (present(author, "location")) p.setLocation(location(author.get("location")));
        return p;
    }

    private static Location location(JsonValue value) {
        JsonObject loc = object(value, "location", "x", "y", "z", "name");
        Location location = new Location();
        location.setX((float) number(loc, "x").doubleValue());
        location.setY(number(loc, "y").doubleValue());
        location.setZ(number(loc, "z").doubleValue());
        location.setName(string(loc, "name"));
        return location;
    }

    private static JsonObject object(JsonValue value, String name, String... allowed) {
        if (!(value instanceof JsonObject)) throw new IllegalArgumentException("Нужен объект " + name);
        JsonObject obj = (JsonObject) value;
        for (String key : obj.keySet()) {
            if (!Arrays.asList(allowed).contains(key))
                throw new IllegalArgumentException("Неизвестное поле " + name + "." + key);
        }
        return obj;
    }

    private static boolean present(JsonObject obj, String key) {
        return obj.containsKey(key) && !obj.isNull(key);
    }

    private static String string(JsonObject obj, String key) {
        if (!present(obj, key)) return null;
        if (!(obj.get(key) instanceof JsonString)) throw new IllegalArgumentException("Нужна строка " + key);
        return obj.getString(key);
    }

    private static JsonNumber number(JsonObject obj, String key) {
        if (!(obj.get(key) instanceof JsonNumber)) throw new IllegalArgumentException("Нужно число " + key);
        return obj.getJsonNumber(key);
    }

    private static int integer(JsonObject obj, String key) {
        try {
            return number(obj, key).intValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Ожидается целое число в диапазоне int для " + key);
        }
    }

    private static <T extends Enum<T>> T choice(JsonObject obj, String key, Class<T> type) {
        String value = string(obj, key);
        if (value == null) return null;
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Недопустимое значение " + key);
        }
    }
}
