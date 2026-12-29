package ls.co.elearner.storage;

import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

@Service
public class AwsS3Service {

    private static final Duration URL_TTL = Duration.ofMinutes(15);

    private final S3Presigner s3Presigner;
    private final S3Client s3Client;
    private final String bucket;

    public AwsS3Service(S3Presigner s3Presigner, S3Client s3Client,
                        @Value("${aws.s3.bucket:${AWS_S3_BUCKET:elearner-app}}") String bucket) {
        this.s3Presigner = s3Presigner;
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    /** Reads an object into memory for processing. Nothing is written to disk or to the database. */
    public byte[] readBytes(String key) {
        GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();
        ResponseBytes<?> response = s3Client.getObjectAsBytes(getRequest);
        return response.asByteArray();
    }

    public void deleteObject(String key) {
        DeleteObjectRequest deleteRequest = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();
        s3Client.deleteObject(deleteRequest);
    }

    public String presignedPutUrl(String key, String contentType) {
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .build();
        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(URL_TTL)
                .putObjectRequest(putRequest)
                .build();
        return s3Presigner.presignPutObject(presignRequest).url().toString();
    }

    public String presignedGetUrl(String key) {
        GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(URL_TTL)
                .getObjectRequest(getRequest)
                .build();
        return s3Presigner.presignGetObject(presignRequest).url().toString();
    }

    public static String buildAttachmentKey(String schoolCode, String subjectName,
                                            String gradeName, String groupName, String fileName) {
        return folderPrefix(schoolCode, subjectName, gradeName, groupName)
                + UUID.randomUUID() + "-" + segment(fileName, "file");
    }

    public static String folderPrefix(String schoolCode, String subjectName,
                                      String gradeName, String groupName) {
        return String.join("/",
                segment(schoolCode, "school"),
                segment(subjectName, "subject"),
                segment(gradeName, "grade"),
                segment(groupName, "class"))
                + "/";
    }

    private static String segment(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        String cleaned = value.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9._-]+", "-")
                .replaceAll("^-+|-+$", "");
        return cleaned.isEmpty() ? fallback : cleaned;
    }
}
