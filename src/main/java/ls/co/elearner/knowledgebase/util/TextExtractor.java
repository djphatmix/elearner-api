package ls.co.elearner.knowledgebase.util;

import ls.co.elearner.exception.IngestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Reads the text out of an uploaded note file. Plain text, PDF and Word documents are supported. */
public final class TextExtractor {

    private TextExtractor() {
    }

    /** The extension (lower case, no dot) of the file's own name, or "" when it has none. */
    public static String extensionOf(MultipartFile file) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int lastDot = name.lastIndexOf('.');
        return lastDot < 0 ? "" : name.substring(lastDot + 1).toLowerCase(Locale.ROOT);
    }

    /** The file's text, or "" when a PDF has none (such as a scanned, image-only page). */
    public static String extract(MultipartFile file, String extension) {
        try {
            byte[] bytes = file.getBytes();
            return switch (extension) {
                case "txt" -> new String(bytes, StandardCharsets.UTF_8);
                case "pdf" -> extractPdf(bytes);
                case "doc" -> extractDoc(bytes);
                case "docx" -> extractDocx(bytes);
                default -> throw new IngestException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only txt, pdf, doc and docx files can be ingested");
            };
        } catch (IOException ioException) {
            throw new IngestException(HttpStatus.INTERNAL_SERVER_ERROR, "The upload could not be read");
        }
    }

    private static String extractPdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            return new PDFTextStripper().getText(document);
        }
    }

    private static String extractDoc(byte[] bytes) throws IOException {
        try (HWPFDocument document = new HWPFDocument(new ByteArrayInputStream(bytes));
             WordExtractor extractor = new WordExtractor(document)) {
            return extractor.getText();
        }
    }

    private static String extractDocx(byte[] bytes) throws IOException {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }
}
