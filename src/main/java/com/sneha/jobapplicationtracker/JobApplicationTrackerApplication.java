package com.sneha.jobapplicationtracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.time.ZoneId;
import java.util.TimeZone;

@SpringBootApplication
public class JobApplicationTrackerApplication {

	// "Today" (applied dates, follow-ups, weekly charts) and interview times
	// follow this one time zone. A hosted server usually runs in UTC, which
	// would reject today's date for a few hours every night in India, so the
	// zone is set here instead of trusting the server. Override it with the
	// APP_TIMEZONE environment variable.
	private static final String DEFAULT_TIMEZONE = "Asia/Kolkata";

	public static void main(String[] args) {
		String zone = System.getenv("APP_TIMEZONE");

		TimeZone.setDefault(TimeZone.getTimeZone(
				ZoneId.of(zone == null || zone.isBlank() ? DEFAULT_TIMEZONE : zone.trim())
		));

		SpringApplication.run(JobApplicationTrackerApplication.class, args);
	}

}
