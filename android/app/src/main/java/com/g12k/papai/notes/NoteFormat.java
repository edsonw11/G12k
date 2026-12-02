package com.g12k.papai.notes;

/**
 * The text file of a note: one "key=value" per line, the free text escaped (backslash and line breaks) so it stays on one
 * line. serialize and parse are exact opposites. No Android classes.
 */
public final class NoteFormat {
    private NoteFormat() {
    }

    public static String serialize(NoteEntry e) {
        return "type=" + e.type.name() + "\n"
                + "screen=" + escape(e.screen) + "\n"
                + "subject=" + escape(e.subject) + "\n"
                + "language=" + escape(e.language) + "\n"
                + "version=" + escape(e.version) + "\n"
                + "timestamp=" + escape(e.timestamp) + "\n"
                + "text=" + escape(e.text) + "\n";
    }

    /** The note of a file text (the id comes from the file name); null when the text has no type line. */
    public static NoteEntry parse(String id, String content) {
        if (content == null) return null;
        String type = null, screen = "", subject = "", language = "", version = "", timestamp = "", text = "";
        for (String raw : content.split("\n", -1)) {
            int eq = raw.indexOf('=');
            if (eq <= 0) continue;
            String key = raw.substring(0, eq), value = unescape(raw.endsWith("\r") ? raw.substring(eq + 1, raw.length() - 1) : raw.substring(eq + 1));
            switch (key) {
                case "type": type = value; break;
                case "screen": screen = value; break;
                case "subject": subject = value; break;
                case "language": language = value; break;
                case "version": version = value; break;
                case "timestamp": timestamp = value; break;
                case "text": text = value; break;
                default: break;
            }
        }
        if (type == null) return null;
        return new NoteEntry(id, NoteType.parse(type), text, screen, subject, language, version, timestamp);
    }

    static String escape(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '\\') b.append("\\\\");
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else b.append(c);
        }
        return b.toString();
    }

    static String unescape(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                b.append(n == 'n' ? '\n' : n == 'r' ? '\r' : n);
            } else {
                b.append(c);
            }
        }
        return b.toString();
    }
}
