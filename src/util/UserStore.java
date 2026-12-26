package util;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录工具类：把玩家账号（用户名 + MD5 加密后的密码）持久化保存到本地文件 users.txt。
 * 密码不明文存储，只保存 MD5 摘要；文件不存在或损坏时不影响程序运行。
 */
public class UserStore {
    private static final String FILE_NAME = "users.txt";

    /** 判断用户名是否已注册 */
    public static boolean exists(String name) {
        return load().containsKey(name);
    }

    /** 注册新用户：成功返回 true；用户名已存在返回 false */
    public static boolean register(String name, String password) {
        Map<String, String> users = load();
        if (users.containsKey(name)) {
            return false;
        }
        users.put(name, md5(password));
        save(users);
        return true;
    }

    /** 登录校验：用户名存在且密码摘要一致返回 true */
    public static boolean login(String name, String password) {
        Map<String, String> users = load();
        return users.containsKey(name) && users.get(name).equals(md5(password));
    }

    /** 读取全部账号：每行格式为 用户名=MD5摘要 */
    private static Map<String, String> load() {
        Map<String, String> users = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(FILE_NAME), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                int idx = line.indexOf('=');
                if (idx > 0 && idx < line.length() - 1) {
                    users.put(line.substring(0, idx), line.substring(idx + 1));
                }
            }
        } catch (IOException e) {
            // 首次运行文件不存在属于正常情况，返回空表即可
        }
        return users;
    }

    /** 覆盖保存全部账号 */
    private static void save(Map<String, String> users) {
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(FILE_NAME), StandardCharsets.UTF_8)) {
            for (Map.Entry<String, String> e : users.entrySet()) {
                writer.write(e.getKey() + "=" + e.getValue() + "\n");
            }
        } catch (IOException e) {
            System.err.println("保存账号文件失败：" + e.getMessage());
        }
    }

    /** 计算字符串的 MD5 摘要（十六进制） */
    private static String md5(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("MD5 不可用", e);
        }
    }
}
