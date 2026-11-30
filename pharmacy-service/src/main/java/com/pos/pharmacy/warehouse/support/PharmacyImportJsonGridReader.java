package com.pos.pharmacy.warehouse.support;

import com.pos.pharmacy.didox.support.DidoxJsonImportRows;
import com.pos.pharmacy.exception.PharmacyErrors;
import com.pos.pharmacy.exception.errorcode.PharmacyImportErrors;
import com.pos.pharmacy.importing.spreadsheet.parser.UzInvoiceJsonParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Didox / UZ invoice JSON → Excel-like grid for pharmacy import parse. */
@Component
@RequiredArgsConstructor
public class PharmacyImportJsonGridReader {

    private static final List<String> HEADER = List.of(
        "Наименование", "Штрихкод", "ИКПУ", "Кол-во", "Закуп", "НДС %", "Розница"
    );

    private final DidoxJsonImportRows didoxJsonImportRows;

    public boolean supports(byte[] bytes, String filename) {
        String name = filename != null ? filename.toLowerCase(Locale.ROOT) : "";
        return name.endsWith(".json") || UzInvoiceJsonParser.looksLikeJson(bytes);
    }

    public List<List<String>> readGrid(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw PharmacyErrors.of(PharmacyImportErrors.PHARM_IMPORT_FILE_REQUIRED);
        }
        String raw = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        if (!StringUtils.hasText(raw)) {
            throw PharmacyErrors.of(PharmacyImportErrors.PHARM_IMPORT_JSON_NO_ITEMS);
        }
        DidoxJsonImportRows.Grid grid = didoxJsonImportRows.parse(raw);
        if (grid.rows().isEmpty()) {
            throw PharmacyErrors.of(PharmacyImportErrors.PHARM_IMPORT_JSON_NO_ITEMS);
        }
        List<List<String>> out = new ArrayList<>(grid.rows().size() + 1);
        out.add(new ArrayList<>(HEADER));
        for (List<String> row : grid.rows()) {
            out.add(new ArrayList<>(row));
        }
        return out;
    }
}
