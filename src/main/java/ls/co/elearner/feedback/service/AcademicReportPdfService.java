package ls.co.elearner.feedback.service;

import ls.co.elearner.feedback.entity.AcademicReport;
import ls.co.elearner.exception.ApiException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Renders a saved {@link AcademicReport} as a simple, paginated PDF document. */
@Service
public class AcademicReportPdfService {

    private static final float MARGIN = 50f;
    private static final float FONT_SIZE = 11f;
    private static final float TITLE_FONT_SIZE = 16f;
    private static final float LEADING = 16f;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm");

    private static final java.util.Map<FeedbackReportType, String> TITLES = java.util.Map.of(
            FeedbackReportType.TERM, "Term Report",
            FeedbackReportType.WEEKLY, "Weekly Report",
            FeedbackReportType.ATTENDANCE_AND_BEHAVIOUR, "Attendance Report");

    public byte[] render(AcademicReport report, String learnerName) {
        PDFont titleFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDFont bodyFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDFont metaFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);

        try (PDDocument document = new PDDocument()) {
            PDRectangle pageSize = PDRectangle.A4;
            float width = pageSize.getWidth() - 2 * MARGIN;

            List<String> lines = new ArrayList<>();
            lines.add(TITLES.getOrDefault(report.getReportType(), "Report"));
            lines.add("__META__" + learnerName + " \u2014 " + report.getSubject().getName());
            lines.add("__META__Generated " + DATE_FORMAT.format(report.getCreatedAt().atZone(ZoneId.systemDefault())));
            lines.add("");
            for (String paragraph : report.getContent().split("\n")) {
                lines.addAll(wrap(paragraph, bodyFont, FONT_SIZE, width));
            }

            PDPage page = newPage(document, pageSize);
            PDPageContentStream stream = new PDPageContentStream(document, page);
            float y = pageSize.getHeight() - MARGIN;
            boolean first = true;
            for (String line : lines) {
                if (y < MARGIN) {
                    stream.close();
                    page = newPage(document, pageSize);
                    stream = new PDPageContentStream(document, page);
                    y = pageSize.getHeight() - MARGIN;
                }
                if (first) {
                    y = writeLine(stream, titleFont, TITLE_FONT_SIZE, line, y);
                    first = false;
                } else if (line.startsWith("__META__")) {
                    y = writeLine(stream, metaFont, FONT_SIZE, line.substring("__META__".length()), y);
                } else {
                    y = writeLine(stream, bodyFont, FONT_SIZE, line, y);
                }
            }
            stream.close();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new ApiException("The report PDF could not be generated", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private PDPage newPage(PDDocument document, PDRectangle size) {
        PDPage page = new PDPage(size);
        document.addPage(page);
        return page;
    }

    private float writeLine(PDPageContentStream stream, PDFont font, float size, String text, float y) throws IOException {
        stream.beginText();
        stream.setFont(font, size);
        stream.newLineAtOffset(MARGIN, y);
        stream.showText(text.isBlank() ? " " : text);
        stream.endText();
        return y - LEADING;
    }

    /** Word-wraps one paragraph to fit the page width; an empty paragraph becomes a single blank line. */
    private List<String> wrap(String paragraph, PDFont font, float size, float width) throws IOException {
        List<String> result = new ArrayList<>();
        if (paragraph.isBlank()) {
            result.add("");
            return result;
        }
        StringBuilder current = new StringBuilder();
        for (String word : paragraph.split(" ")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (font.getStringWidth(candidate) / 1000 * size > width && !current.isEmpty()) {
                result.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (!current.isEmpty()) {
            result.add(current.toString());
        }
        return result;
    }
}
