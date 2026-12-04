package com.commerce.backend;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.commerce.backend.payment.config.MtnMomoProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.EnableAsync;
@EnableAsync 
@EnableScheduling
@SpringBootApplication
@EnableMethodSecurity
@EnableConfigurationProperties({
    MtnMomoProperties.class
})
public class BackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(BackendApplication.class, args);
	}

}
