package com.example.jdbitest.controller;

final class Strings {

    private Strings() {
    }

    static String strip(String value) {
        return value == null ? null : value.strip();
    }
}
