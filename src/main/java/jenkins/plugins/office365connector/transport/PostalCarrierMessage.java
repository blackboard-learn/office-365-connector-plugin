package jenkins.plugins.office365connector.transport;

public class PostalCarrierMessage {
    private final String channel;
    private final Object messageData;

    public PostalCarrierMessage(String channel, Object messageData) {
        this.channel = channel;
        this.messageData = messageData;
    }

    public String getChannel() {
        return channel;
    }

    public Object getMessageData() {
        return messageData;
    }
}
