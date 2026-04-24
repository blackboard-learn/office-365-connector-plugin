package jenkins.plugins.office365connector.transport;

import org.apache.commons.lang3.StringUtils;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.auth.credentials.ProfileProviderCredentialsContext;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.profiles.Profile;
import software.amazon.awssdk.profiles.ProfileFile;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sso.auth.SsoProfileCredentialsProviderFactory;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest;
import software.amazon.awssdk.services.sts.model.Credentials;
import software.amazon.awssdk.services.sts.model.GetCallerIdentityRequest;

public final class AwsClientFactory {

    private static final String SESSION_NAME = "jenkins-office365connector";
    private static final String SSO_ROLE_NAME = "sso_role_name";
    private static final String SSO_ACCOUNT_ID = "sso_account_id";
    private static final String SSO_REGION = "sso_region";
    private static final String SSO_START_URL = "sso_start_url";
    private static final String SSO_SESSION = "sso_session";

    private AwsClientFactory() {
    }

    public static SnsClient createSnsClient(String region, String roleArn, String profile) {
        AwsCredentialsProvider credentialsProvider = createCredentialsProvider(region, roleArn, profile);
        return SnsClient.builder()
                .region(Region.of(region))
                .credentialsProvider(credentialsProvider)
                .build();
    }

    public static String getCallerIdentity(String region, String roleArn, String profile) {
        AwsCredentialsProvider credentialsProvider = createCredentialsProvider(region, roleArn, profile);
        try (StsClient client = StsClient.builder()
                .region(Region.of(region))
                .credentialsProvider(credentialsProvider)
                .build();
        ) {
            return client.getCallerIdentity(GetCallerIdentityRequest.builder().build()).arn();
        }
    }

    private static AwsCredentialsProvider createCredentialsProvider(String region, String roleArn, String profile) {
        AwsCredentialsProvider baseProvider = StringUtils.isBlank(profile)
                ? DefaultCredentialsProvider.create()
                : createProfileCredentialsProvider(profile);

        if (StringUtils.isBlank(roleArn)) {
            return baseProvider;
        }

        try (StsClient stsClient = StsClient.builder()
                .region(Region.of(region))
                .credentialsProvider(baseProvider)
                .build()) {
            Credentials credentials = stsClient.assumeRole(AssumeRoleRequest.builder()
                    .roleArn(roleArn)
                    .roleSessionName(SESSION_NAME)
                    .build()).credentials();
            return StaticCredentialsProvider.create(
                    AwsSessionCredentials.create(
                            credentials.accessKeyId(),
                            credentials.secretAccessKey(),
                            credentials.sessionToken()));
        }
    }

    private static AwsCredentialsProvider createProfileCredentialsProvider(String profileName) {
        ProfileFile profileFile = ProfileFile.defaultProfileFile();
        Profile profile = profileFile.profile(profileName)
                .orElseThrow(() -> new IllegalStateException("AWS profile not found: " + profileName));

        if (isSsoProfile(profile)) {
            ProfileProviderCredentialsContext context = ProfileProviderCredentialsContext.builder()
                    .profile(profile)
                    .profileFile(profileFile)
                    .sourceChain(SESSION_NAME)
                    .build();
            return new SsoProfileCredentialsProviderFactory().create(context);
        }

        return ProfileCredentialsProvider.builder()
                .profileFile(profileFile)
                .profileName(profileName)
                .build();
    }

    private static boolean isSsoProfile(Profile profile) {
        return profile.property(SSO_ROLE_NAME).isPresent()
                || profile.property(SSO_ACCOUNT_ID).isPresent()
                || profile.property(SSO_REGION).isPresent()
                || profile.property(SSO_START_URL).isPresent()
                || profile.property(SSO_SESSION).isPresent();
    }
}
