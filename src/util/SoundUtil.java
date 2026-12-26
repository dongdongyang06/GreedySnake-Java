package util;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;

/**
 * 音效工具类：不依赖任何音频文件，用正弦波在代码里实时合成音效
 * （吃食物、拾取道具、护盾破碎、过关、通关、失败、试听七种）。
 *
 * 第三版加固（解决"玩游戏时听不到音效"的问题）：
 * 1) 旧版每个音效都新起一个线程、自己 open/close 一条 SourceDataLine，
 *    不同声卡在频繁开关音频设备时会静默失败，而且异常被完全吞掉、无从排查；
 * 2) 现在改为"一个后台播放线程 + 一条常驻 SourceDataLine + 音符队列"：
 *    设备只打开一次，音效按顺序播放，既不抢设备也不会互相截断；
 * 3) 采样率自适应：依次尝试 44100 / 22050 / 11025，哪个被设备支持就用哪个
 *    （旧版写死 11025，个别声卡不支持该采样率时就直接没有声音）；
 * 4) 打开设备失败时在控制台打印一次原因，方便定位是"程序问题"还是"系统音量 / 输出设备问题"；
 * 5) 解决"只有第一下有声"：一是吃食等短音加长、音量提高（70ms→120ms），
 *    二是空闲时持续写入少量静音保持音频流活跃——蓝牙耳机/音箱空闲挂起后重新开播有延迟，
 *    短音会被这段延迟整个吞掉；同时每次写入前检查线路是否停止，单条音效异常时重建线路，
 *    不再让播放线程因为一次异常就退出。
 * 开关状态持久化到 settings.txt；音频设备不可用时静默降级，不影响游戏。
 */
public class SoundUtil {
    private static final String FILE_NAME = "settings.txt";
    /** 候选采样率：从高到低依次尝试，取第一个被音频设备支持的 */
    private static final int[] RATES = {44100, 22050, 11025};

    private static boolean enabled = loadEnabled();

    /** 待播放的音符（由游戏线程投递，由播放线程消费） */
    private static final BlockingQueue<Note> QUEUE = new LinkedBlockingQueue<>(16);

    private static volatile boolean workerStarted = false;
    private static volatile boolean deviceErrorReported = false;
    private static volatile boolean playErrorReported = false;
    private static SourceDataLine line;   // 常驻音频输出线（只在播放线程里使用）
    private static int rate = RATES[0];   // 实际使用的采样率

    /** 音符：一组频率 + 每个音的时长 + 是否滑音（滑音时滑向 slideTo，音阶则各音固定不变） */
    private static final class Note {
        final double[] freqs;
        final int msPerNote;
        final boolean slide;
        final double slideTo;

        Note(double[] freqs, int msPerNote, boolean slide, double slideTo) {
            this.freqs = freqs;
            this.msPerNote = msPerNote;
            this.slide = slide;
            this.slideTo = slideTo;
        }
    }

    /** 音效是否开启 */
    public static boolean isEnabled() {
        return enabled;
    }

    /** 开启 / 关闭音效并持久化 */
    public static void setEnabled(boolean on) {
        enabled = on;
        if (!on) {
            QUEUE.clear(); // 关闭时清空待播放队列，避免点了关闭还在响
        }
        try (Writer writer = new OutputStreamWriter(
                new FileOutputStream(FILE_NAME), StandardCharsets.UTF_8)) {
            writer.write("sound=" + (on ? "on" : "off"));
        } catch (IOException e) {
            System.err.println("保存音效设置失败：" + e.getMessage());
        }
    }

    private static boolean loadEnabled() {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(FILE_NAME), StandardCharsets.UTF_8))) {
            String s = reader.readLine();
            if (s != null && s.trim().equalsIgnoreCase("sound=off")) {
                return false;
            }
        } catch (IOException e) {
            // 文件不存在说明首次运行，默认开启
        }
        return true;
    }

    // ---------- 七种游戏音效 ----------

    /** 吃到食物：明亮短音（加长到 120ms，太短容易被设备吞掉） */
    public static void playEat() {
        play(1046, 120, 1046);
    }

    /** 拾取道具：上行滑音 */
    public static void playProp() {
        play(660, 150, 990);
    }

    /** 护盾破碎：下行低音 */
    public static void playShieldBreak() {
        play(300, 220, 150);
    }

    /** 损失生命：低沉短音 */
    public static void playDeath() {
        play(220, 180, 180);
    }

    /** 过关：三连上行音阶 */
    public static void playLevelClear() {
        play(new double[]{523, 659, 784}, 90);
    }

    /** 三关通关：四连欢快音阶 */
    public static void playWin() {
        play(new double[]{523, 659, 784, 1046}, 120);
    }

    /** 游戏失败：长下行音 */
    public static void playGameOver() {
        play(330, 450, 165);
    }

    /** 试听：开始界面打开音效开关时连播三声，用来确认连续发音是否正常 */
    public static void playTest() {
        play(new double[]{784, 1046, 1318}, 110);
    }

    // ---------- 投递音符 ----------

    /** 投递一段从 freq 滑向 slideTo 的单音（毫秒） */
    private static void play(double freq, int ms, double slideTo) {
        submit(new Note(new double[]{freq}, ms, true, slideTo));
    }

    /**
     * 投递一组音阶（每个音 ms 毫秒，各音不滑动）。
     * 旧版这里用 freqs[0] 当滑音终点，导致"音阶"每个音都往第一个音滑，听感发闷，已修正。
     */
    private static void play(double[] freqs, int ms) {
        submit(new Note(freqs, ms, false, freqs[freqs.length - 1]));
    }

    /** 把音符放进队列（队列满则丢弃这一次音效，绝不阻塞游戏线程） */
    private static void submit(Note note) {
        if (!enabled) {
            return;
        }
        if (!workerStarted) {
            startWorker();
        }
        QUEUE.offer(note);
    }

    private static synchronized void startWorker() {
        if (workerStarted) {
            return;
        }
        workerStarted = true;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                while (true) {
                    try {
                        // 300ms 轮询：队列里有音符就播音效，空闲则补一点静音保持音频流活跃
                        Note note = QUEUE.poll(300, TimeUnit.MILLISECONDS);
                        if (!enabled) {
                            continue;
                        }
                        ensureLine();
                        if (line == null) {
                            continue;
                        }
                        if (note == null) {
                            // 关键修复：蓝牙耳机 / 音箱在空闲后会挂起音频流，重新开播有延迟，
                            // 几十毫秒的短音会被这段延迟整个吞掉（表现为“只有第一下有声”）。
                            // 空闲时持续写入静音，让音频流一直活着，后续音效立即就能听到。
                            writeAll(new byte[rate / 5]); // 100ms 静音 = rate/10 帧 × 2 字节
                        } else {
                            writeAll(synth(note));
                            line.drain();
                        }
                    } catch (InterruptedException e) {
                        return; // 线程被打断则安静退出
                    } catch (Exception e) {
                        // 单条音效出错不再让整个播放线程退出：重建音频线后继续
                        if (!playErrorReported) {
                            playErrorReported = true;
                            System.err.println("[音效] 播放异常：" + e.getClass().getSimpleName()
                                    + "：" + e.getMessage());
                        }
                        closeLine();
                    }
                }
            }
        }, "sound-thread");
        t.setDaemon(true);
        t.start();
    }

    /** 把一整段 PCM 数据写入音频线；线路若已停止（播完自动暂停）先重新 start */
    private static void writeAll(byte[] data) {
        if (!line.isRunning()) {
            line.start();
        }
        int offset = 0;
        while (offset < data.length) {
            int n = line.write(data, offset, data.length - offset);
            if (n <= 0) {
                break;
            }
            offset += n;
        }
    }

    /** 关闭并丢弃当前音频线，下一次播放时会重新打开 */
    private static void closeLine() {
        if (line != null) {
            try {
                line.close();
            } catch (Exception ignore) {
                // 忽略关闭异常
            }
            line = null;
        }
    }

    /** 打开一条常驻音频输出线（只打开一次），失败则尝试下一个采样率 */
    private static void ensureLine() {
        if (line != null || deviceErrorReported) {
            return;
        }
        for (int r : RATES) {
            AudioFormat fmt = new AudioFormat(r, 16, 1, true, false);
            try {
                if (!AudioSystem.isLineSupported(new DataLine.Info(SourceDataLine.class, fmt))) {
                    continue;
                }
                SourceDataLine l = AudioSystem.getSourceDataLine(fmt);
                l.open(fmt, r / 5); // 约 100ms 缓冲：缓冲太大会让后面的音效被静音保活数据推迟
                l.start();
                line = l;
                rate = r;
                return;
            } catch (Exception e) {
                // 换下一个采样率继续尝试
            }
        }
        if (line == null && !deviceErrorReported) {
            deviceErrorReported = true;
            System.err.println("[音效] 无法打开音频输出设备，本局将没有音效。"
                    + "请检查：系统音量、Windows 输出设备是否为正在使用的耳机 / 音箱，"
                    + "以及 Windows 音量合成器里 java 的音量是否被静音。");
        }
    }

    // ---------- 合成 ----------

    /** 按当前采样率把音符合成为 16 位单声道 PCM 数据 */
    private static byte[] synth(Note note) {
        int n = rate * note.msPerNote / 1000;                     // 每个音的采样点数
        int total = n * note.freqs.length;
        byte[] data = new byte[total * 2];
        int idx = 0;
        for (int k = 0; k < note.freqs.length; k++) {
            double f0 = note.freqs[k];
            double f1 = note.slide ? note.slideTo : f0; // 音阶不滑音
            for (int i = 0; i < n; i++) {
                double t = i / (double) rate;
                double f = f0 + (f1 - f0) * (i / (double) n);      // 线性滑音
                double env = 1.0 - (i / (double) n) * 0.35;       // 轻度衰减包络，尾部仍保持 65% 音量
                short v = (short) (Math.sin(2 * Math.PI * f * t) * 18000 * env);
                data[2 * idx] = (byte) v;
                data[2 * idx + 1] = (byte) (v >> 8);
                idx++;
            }
        }
        return data;
    }
}
