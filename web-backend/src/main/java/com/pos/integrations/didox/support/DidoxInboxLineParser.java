package com.pos.integrations.didox.support;

import com.pos.exception.PosExceptions;
import com.pos.spreadsheet.parser.UzInvoiceJsonParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class DidoxInboxLineParser {

    private final UzInvoiceJsonParser uzInvoiceJsonParser;

    public List<Map<String, String>> parseRows(String rawJson) {
        if (!StringUtils.hasText(rawJson)) {
            throw PosExceptions.badRequest("Didox document JSON is empty");
        }
        byte[] bytes = rawJson.getBytes(StandardCharsets.UTF_8);
        List<Map<String, String>> rows = uzInvoiceJsonParser.parse(bytes);
        return rows == null ? List.of() : new ArrayList<>(rows);
    }
}
