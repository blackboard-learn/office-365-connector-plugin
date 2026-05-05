/**
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package jenkins.plugins.office365connector;

import java.util.Collections;
import java.util.List;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.Util;
import hudson.model.AbstractDescribableImpl;
import hudson.model.Descriptor;
import hudson.util.FormValidation;
import hudson.util.ListBoxModel;
import jenkins.model.Jenkins;
import jenkins.plugins.office365connector.model.FactDefinition;
import jenkins.plugins.office365connector.model.Macro;
import jenkins.plugins.office365connector.transport.AwsClientFactory;
import jenkins.plugins.office365connector.utils.FormUtils;
import net.sf.json.JSONObject;
import org.apache.commons.lang3.StringUtils;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.DataBoundSetter;
import org.kohsuke.stapler.QueryParameter;
import org.kohsuke.stapler.StaplerRequest2;
import org.kohsuke.stapler.interceptor.RequirePOST;

public class Webhook extends AbstractDescribableImpl<Webhook> {

    public static final Integer DEFAULT_TIMEOUT = 30000;

    private String name;
    private String url;

    private boolean startNotification;
    private boolean notifySuccess;
    private boolean notifyAborted;
    private boolean notifyNotBuilt;
    private boolean notifyUnstable;
    private boolean notifyFailure;
    private boolean notifyBackToNormal;
    private boolean notifyRepeatedFailure;

    private int timeout;

    private boolean adaptiveCards = true;

    private List<Macro> macros = Collections.emptyList();

    private List<FactDefinition> factDefinitions = Collections.emptyList();

    @Override
    public DescriptorImpl getDescriptor() {
        return (DescriptorImpl) super.getDescriptor();
    }

    @DataBoundConstructor
    public Webhook(String url) {
        this.url = StringUtils.isEmpty(url) ? getDescriptor().getGlobalUrl() : url;
    }

    public String getUrl() {
        return url;
    }

    public String getName() {
        return Util.fixEmptyAndTrim(StringUtils.isEmpty(name) ? getDescriptor().getGlobalName() : name);
    }

    @DataBoundSetter
    public void setName(String name) {
        this.name = Util.fixEmptyAndTrim(name);
    }

    public boolean isNotifySuccess() {
        return notifySuccess;
    }

    @DataBoundSetter
    public void setNotifySuccess(boolean notifySuccess) {
        this.notifySuccess = notifySuccess;
    }

    public boolean isStartNotification() {
        return startNotification;
    }

    @DataBoundSetter
    public void setStartNotification(boolean startNotification) {
        this.startNotification = startNotification;
    }

    public boolean isNotifyAborted() {
        return notifyAborted;
    }

    @DataBoundSetter
    public void setNotifyAborted(boolean notifyAborted) {
        this.notifyAborted = notifyAborted;
    }

    public boolean isNotifyNotBuilt() {
        return notifyNotBuilt;
    }

    @DataBoundSetter
    public void setNotifyNotBuilt(boolean notifyNotBuilt) {
        this.notifyNotBuilt = notifyNotBuilt;
    }

    public boolean isNotifyUnstable() {
        return notifyUnstable;
    }

    @DataBoundSetter
    public void setNotifyUnstable(boolean notifyUnstable) {
        this.notifyUnstable = notifyUnstable;
    }

    public boolean isNotifyFailure() {
        return notifyFailure;
    }

    @DataBoundSetter
    public void setNotifyFailure(boolean notifyFailure) {
        this.notifyFailure = notifyFailure;
    }

    public boolean isNotifyBackToNormal() {
        return notifyBackToNormal;
    }

    @DataBoundSetter
    public void setNotifyBackToNormal(boolean notifyBackToNormal) {
        this.notifyBackToNormal = notifyBackToNormal;
    }

    public boolean isNotifyRepeatedFailure() {
        return notifyRepeatedFailure;
    }

    @DataBoundSetter
    public void setNotifyRepeatedFailure(boolean notifyRepeatedFailure) {
        this.notifyRepeatedFailure = notifyRepeatedFailure;
    }

    public int getTimeout() {
        return timeout == 0 ? DEFAULT_TIMEOUT : timeout;
    }

    @DataBoundSetter
    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }

    public List<Macro> getMacros() {
        return Util.fixNull(macros);
    }

    @DataBoundSetter
    public void setAdaptiveCards(final boolean adaptiveCards) {
        this.adaptiveCards = adaptiveCards;
    }

    public boolean isAdaptiveCards() {
        return adaptiveCards;
    }

    @DataBoundSetter
    public void setMacros(List<Macro> macros) {
        this.macros = Util.fixNull(macros);
    }

    public List<FactDefinition> getFactDefinitions() {
        return Util.fixNull(factDefinitions);
    }

    @DataBoundSetter
    public void setFactDefinitions(List<FactDefinition> factDefinitions) {
        this.factDefinitions = Util.fixNull(factDefinitions);
    }

    @Extension
    public static class DescriptorImpl extends Descriptor<Webhook> {
        private static final String TRANSPORT_WEBHOOK = "WEBHOOK";
        private static final String TRANSPORT_SNS = "SNS";

        private String url;
        private String name;
        private String globalUrl;
        private String globalName;
        private String transportType;
        private String snsRegion;
        private String snsTopicArn;
        private String awsRoleArn;
        private String awsProfile;

        public DescriptorImpl() {
            load();
        }

        @NonNull
        @Override
        public String getDisplayName() {
            return "Webhook";
        }

        public int getDefaultTimeout() {
            return Webhook.DEFAULT_TIMEOUT;
        }

        public FormValidation doCheckUrl(@QueryParameter String value) {
            return FormUtils.formValidateUrl(value);
        }

        public FormValidation doCheckGlobalUrl(@QueryParameter String value) {
            if (StringUtils.isNotBlank(value)) {
                return FormUtils.formValidateUrl(value);
            } else {
                return FormValidation.ok();
            }
        }

        public ListBoxModel doFillTransportTypeItems() {
            ListBoxModel items = new ListBoxModel();
            items.add("Legacy Webhook (HTTP)", TRANSPORT_WEBHOOK);
            items.add("Postal Carrier (AWS SNS)", TRANSPORT_SNS);
            return items;
        }

        public FormValidation doCheckSnsRegion(@QueryParameter String value) {
            String trimmed = StringUtils.trimToEmpty(value);
            if (StringUtils.isBlank(trimmed)) {
                return FormValidation.ok();
            }
            if (trimmed.matches("^[a-z]{2}(-gov)?-[a-z]+-\\d$")) {
                return FormValidation.ok();
            }
            return FormValidation.error("AWS region format is invalid (for example: us-east-1)");
        }

        public FormValidation doCheckSnsTopicArn(@QueryParameter String value) {
            String trimmed = StringUtils.trimToEmpty(value);
            if (StringUtils.isBlank(trimmed)) {
                return FormValidation.ok();
            }
            if (trimmed.matches("^arn:aws(-[a-z]+)?:sns:[a-z0-9-]+:\\d{12}:.+$")) {
                return FormValidation.ok();
            }
            return FormValidation.error("SNS topic ARN format is invalid");
        }

        @RequirePOST
        public FormValidation doTestAwsConnection(
                @QueryParameter String transportType,
                @QueryParameter String snsRegion,
                @QueryParameter String awsRoleArn,
                @QueryParameter String awsProfile) {
            Jenkins.get().checkPermission(Jenkins.ADMINISTER);
            if (!isSnsTransport(transportType)) {
                return FormValidation.warning("Switch transport to Postal Carrier (AWS SNS) before testing.");
            }

            String trimmedRegion = StringUtils.trimToNull(snsRegion);
            if (trimmedRegion == null) {
                return FormValidation.error("AWS region is required to test the connection.");
            }

            try {
                String arn = AwsClientFactory.getCallerIdentity(
                        trimmedRegion,
                        StringUtils.trimToNull(awsRoleArn),
                        StringUtils.trimToNull(awsProfile));
                return FormValidation.ok("AWS authentication succeeded. Caller identity: " + arn);
            } catch (RuntimeException e) {
                return FormValidation.error(e, "Failed to authenticate with AWS STS.");
            }
        }

        public String getUrl() {
            return url;
        }

        @DataBoundSetter
        public void setUrl(String url) {
            this.url = url;
        }

        public String getName() {
            return name;
        }

        @DataBoundSetter
        public void setName(String name) {
            this.name = name;
        }

        public String getGlobalUrl() {
            return globalUrl;
        }

        @DataBoundSetter
        public void setGlobalUrl(String url) {
            this.globalUrl = url;
        }

        public String getGlobalName() {
            return globalName;
        }

        @DataBoundSetter
        public void setGlobalName(String name) {
            this.globalName = name;
        }

        public String getTransportType() {
            return StringUtils.defaultIfBlank(transportType, TRANSPORT_WEBHOOK);
        }

        @DataBoundSetter
        public void setTransportType(String transportType) {
            this.transportType = Util.fixEmptyAndTrim(transportType);
        }

        public boolean isSnsTransport() {
            return isSnsTransport(getTransportType());
        }

        private boolean isSnsTransport(String transportType) {
            return StringUtils.equalsIgnoreCase(TRANSPORT_SNS, StringUtils.defaultIfBlank(transportType, TRANSPORT_WEBHOOK));
        }

        public String getSnsRegion() {
            return snsRegion;
        }

        @DataBoundSetter
        public void setSnsRegion(String snsRegion) {
            this.snsRegion = Util.fixEmptyAndTrim(snsRegion);
        }

        public String getSnsTopicArn() {
            return snsTopicArn;
        }

        @DataBoundSetter
        public void setSnsTopicArn(String snsTopicArn) {
            this.snsTopicArn = Util.fixEmptyAndTrim(snsTopicArn);
        }

        public String getAwsRoleArn() {
            return awsRoleArn;
        }

        @DataBoundSetter
        public void setAwsRoleArn(String awsRoleArn) {
            this.awsRoleArn = Util.fixEmptyAndTrim(awsRoleArn);
        }

        public String getAwsProfile() {
            return awsProfile;
        }

        @DataBoundSetter
        public void setAwsProfile(String awsProfile) {
            this.awsProfile = Util.fixEmptyAndTrim(awsProfile);
        }

        @Override
        public boolean configure(StaplerRequest2 req, JSONObject formData) {
            req.bindJSON(this, formData);
            save();
            return true;
        }
    }
}
