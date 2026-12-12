package nep.timeline.cirno.utils;

public class StringUtils {
    public static String getSubString(String text, String left, String right) {
        if (text == null)
            return "";
        String result;
        int zLen;
        if (left == null || left.isEmpty()) {
            zLen = 0;
        } else {
            zLen = text.indexOf(left);
            if (zLen > -1)
                zLen += left.length();
            else
                zLen = 0;
        }
        int yLen = text.indexOf(right, zLen);
        if (yLen < 0 || right == null || right.isEmpty())
            yLen = text.length();
        result = text.substring(zLen, yLen);
        return result;
    }

    public static Integer StringToInteger(String str) {
        if (str == null)
            return null;
        String data = str.trim();
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < data.length(); i++) {
            char c = data.charAt(i);
            if (Character.isDigit(c))
                result.append(c);
        }
        if (result.length() == 0)
            return null;
        return Integer.parseInt(result.toString());
    }
}
