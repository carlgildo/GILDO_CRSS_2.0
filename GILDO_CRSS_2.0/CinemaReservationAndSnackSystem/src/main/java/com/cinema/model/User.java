package com.cinema.model;

/** Immutable representation of a system user. */
public record User(int id, String username, String passwordHash, String role, String status) { }
