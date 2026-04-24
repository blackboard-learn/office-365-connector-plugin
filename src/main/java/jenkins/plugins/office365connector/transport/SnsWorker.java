package jenkins.plugins.office365connector.transport;

import java.io.PrintStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

public class SnsWorker implements Runnable {
    private static final int RETRIES = 3;

    private final ExecutorService executorService = Executors.newCachedThreadPool();
    private final String topicArn;
    private final String region;
    private final String roleArn;
    private final String profile;
    private final String message;
    private final PrintStream logger;

    public SnsWorker(String topicArn, String region, String roleArn, String profile, String message, PrintStream logger) {
        this.topicArn = topicArn;
        this.region = region;
        this.roleArn = roleArn;
        this.profile = profile;
        this.message = message;
        this.logger = logger;
    }

    public void submit() {
        executorService.submit(this);
    }

    @Override
    public void run() {
        int tried = 0;
        boolean success = false;

        do {
            tried++;
            try (SnsClient snsClient = AwsClientFactory.createSnsClient(region, roleArn, profile)) {
                String messageId = snsClient.publish(PublishRequest.builder()
                        .topicArn(topicArn)
                        .message(message)
                        .build()).messageId();
                log("Posted data to SNS topic %s (messageId=%s)", topicArn, messageId);
                success = true;
            } catch (RuntimeException e) {
                log("Failed to publish message to SNS topic %s", topicArn);
                e.printStackTrace(logger);
            }
        } while (tried < RETRIES && !success);
    }

    private void log(String format, Object... args) {
        logger.println("[Office365connector] " + String.format(format, args));
    }
}
