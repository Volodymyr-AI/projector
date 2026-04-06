package com.radicall.radsync.logging;

import static com.radicall.radsync.GlobalVariables.getConfig;
import com.radicall.radsync.apiclient.APIClient;
import com.radicall.radsync.apiclient.APIResponse;
import com.radicall.radsync.util.AppProperty;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.logging.Logger;
import org.apache.logging.log4j.core.Layout;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.plugins.PluginAttribute;
import org.apache.logging.log4j.core.config.plugins.PluginElement;
import org.apache.logging.log4j.core.config.plugins.PluginFactory;
import org.apache.logging.log4j.core.layout.PatternLayout;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.filter.ThresholdFilter;

/**
 *
 * @author Mark
 */
@Plugin(name = "Slack", category = "Core", elementType = "appender", printObject = true)
public class SlackAppender extends AbstractAppender {

    private final String webhookUrl;

    protected SlackAppender(String name, Layout<?> layout, Filter filter, String webhookUrl) {
        super(name, filter, layout);
        this.webhookUrl = webhookUrl;
    }

    @Override
    public void append(LogEvent event) {
        StringBuilder messageBuilder = new StringBuilder();
        messageBuilder.append(event.getLevel().name()).append("\n");
        messageBuilder.append("Version: `").append(AppProperty.version).append("`\n");
        String userId = Integer.toString(getConfig().getInt(ConfigurationProperty.userID));
        messageBuilder.append("User ID: `").append(userId).append("`\n");
        String officeId = Integer.toString(getConfig().getInt(ConfigurationProperty.officeID));
        messageBuilder.append("Office ID: `").append(officeId).append("`\n");
        messageBuilder.append("Stack Trace:").append("\n");
        if (event.getThrown() != null) {
            String stackTrace = getStackTraceAsString(event.getThrown());
            messageBuilder.append("```\n").append(stackTrace).append("\n```");
        } else {
            String logMessage = event.getMessage().getFormattedMessage();
            messageBuilder.append(logMessage);
        }
        String message = messageBuilder.toString();
        try {
            send(message);
        } catch (IOException ex) {
            Logger.getLogger(SlackAppender.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
    }

    private void send(String message) throws IOException {
        HashMap<String, Object> data = new HashMap<>();
        data.put("text", message);
        APIClient api = new APIClient(webhookUrl);
        APIResponse response = api.post(data);
        if (response.getCode() != 200) {
            throw new IOException("Unexpected HTTP response: " + response.getCode());
        }
    }

    @PluginFactory
    public static SlackAppender createAppender(
            @PluginAttribute("name") String name,
            @PluginElement("Layout") Layout<?> layout,
            @PluginAttribute("webhookUrl") String webhookUrl,
            @PluginElement("Filter") Filter filter
    ) {
        if (layout == null) {
            layout = PatternLayout.createDefaultLayout();
        }
        if (filter == null) {
            filter = ThresholdFilter.createFilter(Level.ERROR, Filter.Result.ACCEPT, Filter.Result.DENY);
        }
        return new SlackAppender(name, layout, filter, webhookUrl);
    }

    private String getStackTraceAsString(Throwable throwable) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        return sw.toString(); // stack trace as a string
    }
}
