package com.example.vendingmm.config;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import com.example.vendingmm.service.LogService;
import jakarta.annotation.PostConstruct;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LoggingConfig {

     @Autowired
     private LogService logService;

     @PostConstruct
     public void configureLogback() {
          LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();

          // Create custom appender
          AppenderBase<ILoggingEvent> appender = new AppenderBase<>() {
               @Override
               protected void append(ILoggingEvent event) {
                    // Filter out some noise if needed
                    String msg = event.getFormattedMessage();
                    // Avoid infinite loop if anything in LogService logs
                    if (!event.getLoggerName().contains("LogService")) {
                         logService.addLog(msg);
                    }
               }
          };
          appender.setContext(context);
          appender.setName("WEB_CONSOLE");
          appender.start();

          // Attach to root logger
          Logger rootLogger = context.getLogger(Logger.ROOT_LOGGER_NAME);
          rootLogger.addAppender(appender);

          System.out.println("✅ Web Console Log Appender Registered");
     }
}
