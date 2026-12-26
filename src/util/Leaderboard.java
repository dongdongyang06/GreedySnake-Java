package util;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * 排行榜工具类：把游戏成绩持久化保存到本地文件 rankings.txt，
 * 只保留得分最高的前 10 名（按得分从高到低排序）。
 * 每行格式：玩家名|得分|难度|用时秒数|日期
 */
public class Leaderboard {
    private static final String FILE_NAME = "rankings.txt";
    private static final int MAX_ENTRIES = 10;

    /** 排行榜条目：一条游戏成绩记录 */
    public static class Entry {
        public final String name;       // 玩家名
        public final int score;         // 最终得分
        public final String difficulty; // 难度名称
        public final int seconds;       // 用时（秒）
        public final String date;       // 游戏日期

        public Entry(String name, int score, String difficulty, int seconds, String date) {
            this.name = name;
            this.score = score;
            this.difficulty = difficulty;
            this.seconds = seconds;
            this.date = date;
        }
    }

    /** 添加一条成绩：进入前 10 名返回名次（1~10），没进榜返回 0 */
    public static int add(String name, int score, String difficulty, int seconds) {
        List<Entry> entries = load();
        Entry entry = new Entry(name, score, difficulty, seconds,
                new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        entries.add(entry);
        // 按得分从高到低排序
        Collections.sort(entries, new Comparator<Entry>() {
            @Override
            public int compare(Entry a, Entry b) {
                return b.score - a.score;
            }
        });
        if (entries.size() > MAX_ENTRIES) {
            entries = new ArrayList<>(entries.subList(0, MAX_ENTRIES));
        }
        save(entries);
        int index = entries.indexOf(entry); // 同一对象引用，indexOf 必能定位
        return index >= 0 ? index + 1 : 0;
    }

    /** 读取排行榜（已按得分降序），文件不存在时返回空列表 */
    public static List<Entry> load() {
        List<Entry> entries = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(FILE_NAME), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|");
                if (parts.length == 5) {
                    try {
                        entries.add(new Entry(parts[0], Integer.parseInt(parts[1].trim()),
                                parts[2], Integer.parseInt(parts[3].trim()), parts[4]));
                    } catch (NumberFormatException ignored) {
                        // 跳过损坏的行
                    }
                }
            }
        } catch (IOException e) {
            // 首次运行文件不存在属于正常情况，返回空列表即可
        }
        return entries;
    }

    /** 覆盖保存排行榜 */
    private static void save(List<Entry> entries) {
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(FILE_NAME), StandardCharsets.UTF_8)) {
            for (Entry e : entries) {
                writer.write(e.name + "|" + e.score + "|" + e.difficulty + "|" + e.seconds + "|" + e.date + "\n");
            }
        } catch (IOException e) {
            System.err.println("保存排行榜失败：" + e.getMessage());
        }
    }

    /** 把排行榜格式化成多行文本（弹窗展示用） */
    public static String format() {
        List<Entry> entries = load();
        if (entries.isEmpty()) {
            return "排行榜还没有记录，快来创造第一个！";
        }
        StringBuilder sb = new StringBuilder("        玩家        得分      难度     用时\n");
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            sb.append(String.format("%2d. %-10s %5d 分  %-4s %d分%d秒  (%s)%n",
                    i + 1, e.name, e.score, e.difficulty, e.seconds / 60, e.seconds % 60, e.date));
        }
        return sb.toString();
    }
}
