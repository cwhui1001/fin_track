package com.fintrack.auth.dto;

public record CsrfResponse(String headerName, String token) { }
