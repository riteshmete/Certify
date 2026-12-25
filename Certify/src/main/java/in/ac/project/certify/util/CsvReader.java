package in.ac.project.certify.util;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class CsvReader {

    // Lenient settings, so small mistakes in a CSV do not stop the whole request.
    private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setIgnoreSurroundingSpaces(true)
            .setTrailingData(true)
            .setLenientEof(true)
            .get();

    private CsvReader() {
    }

    /** Returns the names in the first column, without the header row and empty names. */
    public static List<String> readNames(byte[] csv) throws IOException {
        try (CSVParser parser = CSVParser.parse(decode(csv), FORMAT)) {
            return parser.stream()
                    .skip(1)
                    .map(row -> row.get(0).trim())
                    .filter(name -> !name.isEmpty())
                    .toList();
        }
    }

    private static String decode(byte[] csv) {
        String text = new String(csv, StandardCharsets.UTF_8);

        // Java puts \uFFFD where the bytes are not UTF-8. Excel's plain "CSV" format uses Windows-1252.
        if (text.contains("\uFFFD")) {
            text = new String(csv, Charset.forName("windows-1252"));
        }
        // Excel's "CSV UTF-8" format starts with this invisible character.
        return text.replace("\uFEFF", "");
    }
}
