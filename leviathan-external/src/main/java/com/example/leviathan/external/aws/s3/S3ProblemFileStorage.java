package com.example.leviathan.external.aws.s3;

import com.example.leviathan._common.service.ProblemFileStorage;
import com.example.leviathan.external.aws.s3.config.AwsS3Properties;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CommonPrefix;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;

import java.util.List;

@Component
@RequiredArgsConstructor
public class S3ProblemFileStorage implements ProblemFileStorage {

    private static final String CONTENT_TYPE = "text/plain; charset=utf-8";
    private static final String DELIMITER = "/";

    private final S3Client s3Client;
    private final AwsS3Properties properties;

    @Override
    public void save(final String directory, final String fileName, final String content) {
        try {
            s3Client.putObject(
                    request -> request
                            .bucket(properties.bucket())
                            .key(directory + fileName)
                            .contentType(CONTENT_TYPE)
                            .serverSideEncryption(ServerSideEncryption.AES256),
                    RequestBody.fromString(content)
            );
        } catch (SdkException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED, e);
        }
    }

    @Override
    public String read(final String directory, final String fileName) {
        try {
            return s3Client.getObjectAsBytes(request -> request
                            .bucket(properties.bucket())
                            .key(directory + fileName))
                    .asUtf8String();
        } catch (SdkException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED, e);
        }
    }

    @Override
    public void deleteDirectory(final String directory) {
        try {
            ListObjectsV2Request listRequest = ListObjectsV2Request.builder()
                    .bucket(properties.bucket())
                    .prefix(directory)
                    .build();

            s3Client.listObjectsV2Paginator(listRequest).forEach(page -> {
                List<ObjectIdentifier> keys = page.contents().stream()
                        .map(object -> ObjectIdentifier.builder().key(object.key()).build())
                        .toList();
                if (keys.isEmpty()) {
                    return;
                }
                s3Client.deleteObjects(request -> request
                        .bucket(properties.bucket())
                        .delete(Delete.builder().objects(keys).build()));
            });
        } catch (SdkException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED, e);
        }
    }

    @Override
    public List<String> listDirectories(final String directory) {
        try {
            ListObjectsV2Request listRequest = ListObjectsV2Request.builder()
                    .bucket(properties.bucket())
                    .prefix(directory)
                    .delimiter(DELIMITER)
                    .build();

            return s3Client.listObjectsV2Paginator(listRequest).commonPrefixes().stream()
                    .map(CommonPrefix::prefix)
                    .map(prefix -> prefix.substring(directory.length(), prefix.length() - DELIMITER.length()))
                    .toList();
        } catch (SdkException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED, e);
        }
    }
}
