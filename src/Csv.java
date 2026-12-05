package es.biobuddi.fillet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** RFC 4180 records keyed by header, as Google Sheets exports them. */
final class Csv {

    static List<Map<String, String>> parse(String text) {
        var records = new ArrayList<List<String>>();
        var record = new ArrayList<String>();
        var field = new StringBuilder();
        var quoted = false;
        for (var index = 0; index < text.length(); index++) {
            var character = text.charAt(index);
            if (quoted) {
                if (character != '"') {
                    field.append(character);
                } else if (index + 1 < text.length() && text.charAt(index + 1) == '"') {
                    field.append(character);
                    index++;
                } else {
                    quoted = false;
                }
            } else if (character == '"') {
                quoted = true;
            } else if (character == ',' || character == '\n') {
                record.add(field.toString());
                field.setLength(0);
                if (character == '\n') {
                    records.add(record);
                    record = new ArrayList<>();
                }
            } else if (character != '\r' && character != '﻿') {
                field.append(character);
            }
        }
        if (field.length() > 0 || !record.isEmpty()) {
            record.add(field.toString());
            records.add(record);
        }
        if (records.isEmpty()) {
            return List.of();
        }
        var header = records.get(0).stream().map(String::trim).collect(Collectors.toList());
        return records
            .stream()
            .skip(1)
            .filter(values -> values.stream().anyMatch(value -> !value.trim().isEmpty()))
            .map(values -> {
                var row = new LinkedHashMap<String, String>();
                IntStream.range(0, Math.min(header.size(), values.size())).forEach(column ->
                    row.put(header.get(column), values.get(column).trim())
                );
                return (Map<String, String>) row;
            })
            .collect(Collectors.toList());
    }
}
