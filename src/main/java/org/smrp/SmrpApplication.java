package org.smrp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmrpApplication {

	public static void main(String[] args) {
		SpringApplication.run(SmrpApplication.class, args);
	}

}
