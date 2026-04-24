package jenkins.plugins.office365connector;

import hudson.util.FormValidation;
import jenkins.model.Jenkins;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kohsuke.stapler.StaplerRequest2;
import org.mockito.MockedStatic;

import java.io.File;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * @author Damian Szczepanik (damianszczepanik@github)
 */
class WebhookDescriptorImplTest {

    private final WebhookStub.DescriptorImplStub descriptor = new WebhookStub.DescriptorImplStub();

    private MockedStatic<Jenkins> staticJenkins;

    @BeforeEach
    void setUp() {
        staticJenkins = mockStatic(Jenkins.class);
        Jenkins jenkins = mock(Jenkins.class);
        File rootDir = new File(".");
        when(jenkins.getRootDir()).thenReturn(rootDir);
        staticJenkins.when(Jenkins::get).thenReturn(jenkins);
    }

    @AfterEach
    void tearDown() {
        staticJenkins.close();
    }

    @Test
    void getDisplayName_ReturnsName() {

        // given & when
        String displayName = descriptor.getDisplayName();

        // then
        assertThat(displayName, equalTo("Webhook"));
    }

    @Test
    void getDefaultTimeout_ReturnsDefaultTimeout() {

        // given & when
        int timeout = descriptor.getDefaultTimeout();

        // then
        assertThat(timeout, equalTo(Webhook.DEFAULT_TIMEOUT));
    }

    @Test
    void doCheckUrl_ValidatesUrl() {

        // given
        String validUrl = "http://myJenkins.abc";

        // when
        FormValidation result = descriptor.doCheckUrl(validUrl);

        // then
        assertThat(result, equalTo(FormValidation.ok()));
    }

    @Test
    void getName_ReturnsName() {

        // given
        String name = "test";

        // when
        descriptor.setName(name);

        // then
        assertThat(descriptor.getName(), equalTo(name));
    }

    @Test
    void getUrl_ReturnsUrl() {

        // given
        String url = "test.com";

        // when
        descriptor.setUrl(url);

        // then
        assertThat(descriptor.getUrl(), equalTo(url));
    }

    @Test
    void configure_ReturnsTrue() {

        // given
        StaplerRequest2 staplerRequest = mock(StaplerRequest2.class);
        when(staplerRequest.bindJSON(any(), any())).thenReturn("");

        // when
        boolean isConfigured = descriptor.configure(staplerRequest, null);

        // then
        assertThat(isConfigured, is(true));
    }

    @Test
    void doCheckGlobalUrl_ValidatesUrl() {

        // given
        String validUrl = "http://myJenkins.abc";

        // when
        FormValidation result = descriptor.doCheckGlobalUrl(validUrl);

        // then
        assertThat(result, equalTo(FormValidation.ok()));
    }

    @Test
    void doCheckGlobalUrl_ValidatesUrl_WhenBlank() {

        // given
        String validUrl = "";

        // when
        FormValidation result = descriptor.doCheckGlobalUrl(validUrl);

        // then
        assertThat(result, equalTo(FormValidation.ok()));
    }

    @Test
    void getTransportType_DefaultsToWebhook() {
        assertThat(descriptor.getTransportType(), equalTo("WEBHOOK"));
    }

    @Test
    void transportSettings_RoundTrip() {
        descriptor.setTransportType("SNS");
        descriptor.setSnsRegion("us-east-1");
        descriptor.setSnsTopicArn("arn:aws:sns:us-east-1:123456789012:topic");
        descriptor.setAwsRoleArn("arn:aws:iam::123456789012:role/test-role");
        descriptor.setAwsProfile("my-profile");

        assertThat(descriptor.getTransportType(), equalTo("SNS"));
        assertThat(descriptor.getSnsRegion(), equalTo("us-east-1"));
        assertThat(descriptor.getSnsTopicArn(), equalTo("arn:aws:sns:us-east-1:123456789012:topic"));
        assertThat(descriptor.getAwsRoleArn(), equalTo("arn:aws:iam::123456789012:role/test-role"));
        assertThat(descriptor.getAwsProfile(), equalTo("my-profile"));
    }

    @Test
    void doCheckSnsRegion_ValidatesFormat() {
        assertThat(descriptor.doCheckSnsRegion("us-east-1"), equalTo(FormValidation.ok()));
        assertThat(descriptor.doCheckSnsRegion("not-a-region").kind, equalTo(FormValidation.Kind.ERROR));
    }

    @Test
    void doCheckSnsTopicArn_ValidatesFormat() {
        assertThat(descriptor.doCheckSnsTopicArn("arn:aws:sns:us-east-1:123456789012:topic"), equalTo(FormValidation.ok()));
        assertThat(descriptor.doCheckSnsTopicArn("arn:aws:iam::123456789012:role/abc").kind, equalTo(FormValidation.Kind.ERROR));
    }

    @Test
    void doTestAwsConnection_OnNonSnsTransport_ReturnsWarning() {
        FormValidation result = descriptor.doTestAwsConnection("WEBHOOK", "us-east-1", "", "");
        assertThat(result.kind, equalTo(FormValidation.Kind.WARNING));
        assertThat(result.getMessage(), containsString("Switch transport"));
    }

    @Test
    void doTestAwsConnection_OnMissingRegion_ReturnsError() {
        FormValidation result = descriptor.doTestAwsConnection("SNS", "", "", "");
        assertThat(result.kind, equalTo(FormValidation.Kind.ERROR));
        assertThat(result.getMessage(), containsString("region is required"));
    }
}
