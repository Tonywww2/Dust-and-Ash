package com.tonywww.dustandash.content.illumiarm.part;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Reads an object of a part's file. What is not there has its usual value. What is wrong, or too large or small, is reported by its
 * name and has its usual value, too. Only what a part cannot be without makes the whole file fail.
 */
public final class PartReader {
    private final String where;
    private final JsonObject json;
    private final Consumer<String> problems;

    private PartReader(String where, JsonObject json, Consumer<String> problems) {
        this.where = where;
        this.json = json;
        this.problems = problems;
    }

    /** {@code problems} takes one line for each entry that is wrong. */
    public static PartReader of(JsonElement file, Consumer<String> problems) {
        if (!file.isJsonObject()) {
            throw new IllegalArgumentException("it is not an object");
        }
        return new PartReader("", file.getAsJsonObject(), problems);
    }

    public JsonObject json() {
        return json;
    }

    public boolean has(String name) {
        return json.has(name);
    }

    /** Tells of something else that is wrong. */
    public void report(String problem) {
        problems.accept(where.isEmpty() ? problem : "\"" + where.substring(0, where.length() - 1) + "\": " + problem);
    }

    private String path(String name) {
        return where + name;
    }

    private void wrong(String name, String wants, Object otherwise) {
        problems.accept("\"" + path(name) + "\" has to be " + wants + ", but is " + json.get(name) + "; it counts as " + otherwise);
    }

    public double number(String name, double otherwise, double minimum, double maximum) {
        if (!json.has(name)) {
            return otherwise;
        }
        if (json.get(name) instanceof JsonPrimitive value && value.isNumber() && value.getAsDouble() >= minimum && value.getAsDouble() <= maximum) {
            return value.getAsDouble();
        }
        wrong(name, "a number from " + text(minimum) + " to " + text(maximum), text(otherwise));
        return otherwise;
    }

    public int whole(String name, int otherwise, int minimum, int maximum) {
        if (!json.has(name)) {
            return otherwise;
        }
        if (json.get(name) instanceof JsonPrimitive value && value.isNumber() && value.getAsDouble() == Math.rint(value.getAsDouble())
                && value.getAsDouble() >= minimum && value.getAsDouble() <= maximum) {
            return value.getAsInt();
        }
        wrong(name, "a whole number from " + minimum + " to " + maximum, otherwise);
        return otherwise;
    }

    /** Some numbers; a single one may stand without brackets. */
    public List<Double> numbers(String name, List<Double> otherwise, double minimum, double maximum) {
        if (!json.has(name)) {
            return otherwise;
        }
        List<Double> numbers = new ArrayList<>();
        JsonArray values = new JsonArray();
        if (json.get(name) instanceof JsonArray array) {
            values = array;
        } else {
            values.add(json.get(name));
        }
        for (JsonElement element : values) {
            if (element instanceof JsonPrimitive value && value.isNumber() && value.getAsDouble() >= minimum && value.getAsDouble() <= maximum) {
                numbers.add(value.getAsDouble());
            }
        }
        if (numbers.isEmpty() || numbers.size() < values.size()) {
            wrong(name, "a list of numbers from " + text(minimum) + " to " + text(maximum), otherwise);
            return otherwise;
        }
        return List.copyOf(numbers);
    }

    public boolean flag(String name, boolean otherwise) {
        if (!json.has(name)) {
            return otherwise;
        }
        if (json.get(name) instanceof JsonPrimitive value && value.isBoolean()) {
            return value.getAsBoolean();
        }
        wrong(name, "true or false", otherwise);
        return otherwise;
    }

    public String text(String name, String otherwise) {
        if (!json.has(name)) {
            return otherwise;
        }
        if (json.get(name) instanceof JsonPrimitive value && value.isString()) {
            return value.getAsString();
        }
        wrong(name, "a text", otherwise);
        return otherwise;
    }

    /** A text that the part cannot be without. */
    public String needed(String name) {
        if (json.get(name) instanceof JsonPrimitive value && value.isString() && !value.getAsString().isEmpty()) {
            return value.getAsString();
        }
        throw new IllegalArgumentException("\"" + path(name) + "\" is missing");
    }

    /** A colour as {@code "#RRGGBB"}. */
    public int color(String name, int otherwise) {
        String text = text(name, "");
        if (text.matches("#[0-9a-fA-F]{6}")) {
            return Integer.parseInt(text.substring(1), 16);
        }
        if (!text.isEmpty()) {
            wrong(name, "a colour such as \"#FFD678\"", String.format("#%06X", otherwise));
        }
        return otherwise;
    }

    /** An object within this one; an empty one if there is none. */
    public PartReader in(String name) {
        if (json.has(name) && !json.get(name).isJsonObject()) {
            wrong(name, "an object", "empty");
        }
        JsonObject inner = json.get(name) instanceof JsonObject object ? object : new JsonObject();
        return new PartReader(path(name) + ".", inner, problems);
    }

    /** The objects of a list. */
    public List<PartReader> all(String name) {
        List<PartReader> all = new ArrayList<>();
        if (json.get(name) instanceof JsonArray array) {
            for (int index = 0; index < array.size(); index++) {
                if (!(array.get(index) instanceof JsonObject object)) {
                    throw new IllegalArgumentException("\"" + path(name) + "\" may only have objects in it");
                }
                all.add(new PartReader(path(name) + "[" + index + "].", object, problems));
            }
        } else if (json.has(name)) {
            throw new IllegalArgumentException("\"" + path(name) + "\" has to be a list");
        }
        return all;
    }

    private static String text(double value) {
        return value == Math.rint(value) && Math.abs(value) < 1e15 ? String.valueOf((long) value) : String.valueOf(value);
    }
}
