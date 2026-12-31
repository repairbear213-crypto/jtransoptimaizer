package com.repair.jtransoptimizer.core;

import java.util.regex.Pattern;

/**
 * 正規表現が全体一致するために必ず必要な固定文字列を取り出す。
 * 少しでも判断に迷う形は「なし」とし、その場合は正規表現をそのまま実行する。
 */
record RequiredLiteral(String prefix, String part) {
    private static final RequiredLiteral NONE = new RequiredLiteral("", "");
    private static final Pattern UNSAFE_FLAGS = Pattern.compile("\\(\\?[a-zA-Z-]*[ix]");

    static RequiredLiteral of(Pattern pattern) {
        String regex = pattern.pattern();
        int unsafe = Pattern.CASE_INSENSITIVE | Pattern.COMMENTS | Pattern.LITERAL;
        if ((pattern.flags() & unsafe) != 0 || regex.indexOf('|') >= 0 || regex.contains("\\Q")
                || UNSAFE_FLAGS.matcher(regex).find()) {
            return NONE;
        }
        int i = regex.startsWith("(?s)") ? 4 : 0;
        if (regex.startsWith("^", i)) i++;
        StringBuilder run = new StringBuilder();
        String prefix = null;
        String longest = "";
        int depth = 0;
        boolean inClass = false;
        for (; i < regex.length(); i++) {
            char c = regex.charAt(i);
            if (inClass) {
                if (c == '\\') i++;
                else if (c == ']') inClass = false;
                continue;
            }
            char literal = 0;
            boolean isLiteral = false;
            if (c == '\\') {
                if (++i >= regex.length()) return NONE;
                char next = regex.charAt(i);
                // \d や \x41 などの英数字の指定は固定文字として扱わない
                if (next < 128 && Character.isLetterOrDigit(next)) {
                    if ("dDsSwWbBntr".indexOf(next) < 0) return NONE;
                } else {
                    literal = next;
                    isLiteral = true;
                }
            } else if ("()[].^$?*+{}".indexOf(c) < 0) {
                literal = c;
                isLiteral = true;
            }
            if (isLiteral && depth == 0) {
                run.append(literal);
                continue;
            }
            // ここで固定文字の並びが途切れる。直前の文字が省略可能なら除く
            if (depth == 0 && (c == '?' || c == '*' || c == '{') && run.length() > 0) {
                run.setLength(run.length() - 1);
            }
            if (prefix == null) prefix = run.toString();
            if (run.length() > longest.length()) longest = run.toString();
            run.setLength(0);
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == '[') inClass = true;
            else if (c == '{') {
                int end = regex.indexOf('}', i);
                if (end < 0) return NONE;
                i = end;
            }
        }
        if (prefix == null) prefix = run.toString();
        if (run.length() > longest.length()) longest = run.toString();
        return new RequiredLiteral(prefix, longest);
    }
}
