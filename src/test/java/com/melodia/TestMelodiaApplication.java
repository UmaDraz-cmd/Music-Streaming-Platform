package com.melodia;

import org.springframework.boot.SpringApplication;

public class TestMelodiaApplication {

	public static void main(String[] args) {
		SpringApplication.from(MelodiaApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
