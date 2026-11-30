package com.g12k.papai;

/** Where the text of the lines of one language comes from (the app assets, or a folder in the tests). */
interface LineSource {
    /** The whole lines file of the language (UTF-8 properties text), or null when there is none. Never throws. */
    String load(String lang);
}
