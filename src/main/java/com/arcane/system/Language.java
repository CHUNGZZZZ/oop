package com.arcane.system;

/** Supported UI and gameplay localization languages. */
public enum Language {
    EN("en", "English", "EN"),
    VI("vi", "Tiếng Việt", "VI");

    private final String code;
    private final String nativeName;
    private final String shortTag;

    Language(String code, String nativeName, String shortTag) {
        this.code = code;
        this.nativeName = nativeName;
        this.shortTag = shortTag;
    }

    public String code() {
        return code;
    }

    public String nativeName() {
        return nativeName;
    }

    public String shortTag() {
        return shortTag;
    }

    public Language next() {
        return this == EN ? VI : EN;
    }
}
