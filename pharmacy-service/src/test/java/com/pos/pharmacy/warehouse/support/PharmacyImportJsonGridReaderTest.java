package com.pos.pharmacy.warehouse.support;

import com.pos.pharmacy.didox.support.DidoxJsonImportRows;
import com.pos.pharmacy.importing.spreadsheet.parser.UzInvoiceJsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PharmacyImportJsonGridReaderTest {

    @Test
    void readsDidoxShapedJsonIntoHeaderPlusRows() {
        UzInvoiceJsonParser parser = new UzInvoiceJsonParser(new ObjectMapper());
        PharmacyImportJsonGridReader reader = new PharmacyImportJsonGridReader(new DidoxJsonImportRows(parser));
        String json = """
            {"items":[{"name":"Aspirin","barcode":"460","quantity":"2","price":"1000","vat":"12"}]}
            """;
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        assertTrue(reader.supports(bytes, "didox.json"));
        List<List<String>> grid = reader.readGrid(bytes);
        assertEquals(2, grid.size());
        assertEquals("Наименование", grid.get(0).get(0));
        assertEquals("Aspirin", grid.get(1).get(0));
        assertEquals("460", grid.get(1).get(1));
        assertEquals("2", grid.get(1).get(3));
    }
}
