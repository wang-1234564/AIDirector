package com.aidirector.screenplay;

import com.aidirector.screenplay.config.ConversionProperties;
import com.aidirector.screenplay.config.DeepSeekProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({DeepSeekProperties.class, ConversionProperties.class})
public class ScreenplayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScreenplayApplication.class, args);
    }
}
