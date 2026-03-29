package com.direkt_company.app;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.github.cdimascio.dotenv.Dotenv;

public class Util {
    static Dotenv dotenv = Dotenv.configure().directory(Paths.get("..", ".env").toString()).load();
    private static final Pattern P_PARA = Pattern.compile("(?is)<p>(.*?)</p>");
    private static final Pattern P_BR = Pattern.compile("(?i)<br\\s*/?>");
    // Accept common bullet markers; also tolerate '?' as a fallback if console replaced '•'
    private static final Pattern P_BULLET = Pattern.compile("^([\\-–—•·▪◦\\*\\?]|&bull;|&#8226;|&#x2022;)\\s+(.*)$");

    public Util(){
        
    }

    public static String sha256(String input)
    {
        try{
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            final byte[] hash = digest.digest(input.getBytes("UTF-8"));
            final StringBuilder hexString = new StringBuilder();
            for (int i = 0; i < hash.length; i++) {
                final String hex = Integer.toHexString(0xff & hash[i]);
                if(hex.length() == 1) 
                hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch(Exception ex){
        throw new RuntimeException(ex);
        }
    }
  public static String convertDashesToLists(String html) {
    if (html == null || html.isEmpty()) return html;

    Matcher m = P_PARA.matcher(html);
    StringBuffer out = new StringBuffer();

    while (m.find()) {
      String inner = m.group(1);
      // normalize: <br> -> newline, non-breaking space -> space
      inner = P_BR.matcher(inner).replaceAll("\n")
                   .replace('\u00A0', ' ')
                   .trim();

      String[] lines = inner.split("\\r?\\n");
      List<String> chunks = new ArrayList<>();

      List<String> currentList = new ArrayList<>();
      StringBuilder currentPara = new StringBuilder();

      Runnable flushPara = () -> {
        if (currentPara.length() > 0) {
          chunks.add("<p>" + currentPara.toString().trim() + "</p>");
          currentPara.setLength(0);
        }
      };
      Runnable flushList = () -> {
        if (!currentList.isEmpty()) {
          chunks.add("<ul><li>" + String.join("</li><li>", currentList) + "</li></ul>");
          currentList.clear();
        }
      };

      for (String raw : lines) {
        String line = raw.trim();
        if (line.isEmpty()) continue;

        Matcher bm = P_BULLET.matcher(line);
        if (bm.matches()) {
          // bullet line
          flushPara.run();
          currentList.add(bm.group(2).trim());
        } else {
          // prose line
          flushList.run();
          if (currentPara.length() > 0) currentPara.append(' ');
          currentPara.append(line);
        }
      }
      flushList.run();
      flushPara.run();

      String replacement = String.join("", chunks);
      m.appendReplacement(out, Matcher.quoteReplacement(replacement));
    }
    m.appendTail(out);
    return out.toString();
  }

  public static Integer getAgeBucket(Integer birthYear) {
    if (birthYear == null) return null;
    int age = java.time.Year.now().getValue() - birthYear;
    if (age < 18) return 0;
    if (age < 25) return 1;
    if (age < 35) return 2;
    if (age < 50) return 3;
    if (age < 65) return 4;
    return 5;
  }

  public static Integer getAgeBucketByAge(Integer age) {
    if (age == null) return null;
    if (age < 18) return 0;
    if (age < 25) return 1;
    if (age < 35) return 2;
    if (age < 50) return 3;
    if (age < 65) return 4;
    return 5;
  }

  private static final Pattern P_INTEREST_SCORE = Pattern.compile("<interest-score>\\s*(\\d+)\\s*</interest-score>");

  public static String extractInterestScore(String summary) {
    if (summary == null || summary.isEmpty()) return null;
    Matcher m = P_INTEREST_SCORE.matcher(summary);
    if (m.find()) {
      try {
        int score = Integer.parseInt(m.group(1));
        if (score >= 1 && score <= 10) {
          return String.valueOf(score);
        }
      } catch (NumberFormatException e) {
        return null;
      }
    }
    return null;
  }

  public static String removeInterestScoreTag(String summary) {
    if (summary == null || summary.isEmpty()) return summary;
    return P_INTEREST_SCORE.matcher(summary).replaceAll("").trim();
  }

}
