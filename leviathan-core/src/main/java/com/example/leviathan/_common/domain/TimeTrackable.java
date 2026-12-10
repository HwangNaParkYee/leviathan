package com.example.leviathan._common.domain;

import java.time.Instant;

public interface TimeTrackable {
	Instant getCreatedAt();

	Instant getUpdatedAt();
}
