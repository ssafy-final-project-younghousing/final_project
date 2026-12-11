package com.ssafy.youthhousing;

import org.springframework.boot.SpringApplication;

public class TestYouthHousingApplication {

	public static void main(String[] args) {
		SpringApplication.from(YouthHousingApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
