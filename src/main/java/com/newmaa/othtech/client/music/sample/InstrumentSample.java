package com.newmaa.othtech.client.music.sample;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import com.jcraft.jogg.Packet;
import com.jcraft.jogg.Page;
import com.jcraft.jogg.StreamState;
import com.jcraft.jogg.SyncState;
import com.jcraft.jorbis.Block;
import com.jcraft.jorbis.Comment;
import com.jcraft.jorbis.DspState;
import com.jcraft.jorbis.Info;

/** Mono source at its native rate. Never open URLs or install global JavaSound providers. */
public final class InstrumentSample {

    public final float[] data;
    public final int rate, id;
    public final String source;

    public InstrumentSample(float[] data, int rate, int id, String source) {
        this.data = data;
        this.rate = rate;
        this.id = id;
        this.source = source;
    }

    public static InstrumentSample decode(byte[] bytes, int id, String source) throws IOException {
        if (bytes.length < 44 || bytes.length > 4194304) throw new IOException("Invalid sample size");
        if (bytes[0] == 'O' && bytes[1] == 'g' && bytes[2] == 'g' && bytes[3] == 'S') return vorbis(bytes, id, source);
        if (bytes[0] != 'R' || bytes[1] != 'I' || bytes[2] != 'F' || bytes[3] != 'F')
            throw new IOException("Expected PCM WAV or OGG");
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(new ByteArrayInputStream(bytes))) {
            AudioFormat f = stream.getFormat();
            int rate = (int) f.getSampleRate(), channels = f.getChannels(), bits = f.getSampleSizeInBits();
            check(rate, channels);
            if (bits != 8 && bits != 16 && bits != 24 && bits != 32 || f.isBigEndian()
                || f.getFrameSize() != channels * bits / 8
                || !(bits == 8 ? AudioFormat.Encoding.PCM_UNSIGNED : AudioFormat.Encoding.PCM_SIGNED)
                    .equals(f.getEncoding()))
                throw new IOException("Expected integer PCM");
            int frames = (int) stream.getFrameLength();
            if (frames <= 0 || frames > rate * 10 || frames > bytes.length / f.getFrameSize())
                throw new IOException("Invalid WAV duration");
            float[] out = new float[frames];
            byte[] buf = new byte[frames * f.getFrameSize()];
            for (int i = 0; i < buf.length;) {
                int n = stream.read(buf, i, buf.length - i);
                if (n <= 0) throw new IOException("Short WAV");
                i += n;
            }
            int p = 0;
            for (int i = 0; i < frames; i++) for (int c = 0; c < channels; c++) {
                int value = 0;
                for (int j = 0; j < bits; j += 8) value |= (buf[p++] & 255) << j;
                if (bits == 8) value -= 128;
                out[i] += (value << (32 - bits)) / (2147483648f * channels);
            }
            return new InstrumentSample(out, rate, id, source);
        } catch (UnsupportedAudioFileException e) {
            throw new IOException(e);
        }
    }

    private static void check(int rate, int channels) throws IOException {
        if (rate < 8000 || rate > 96000 || channels < 1 || channels > 2)
            throw new IOException("Unsupported rate/channels");
    }

    private static InstrumentSample vorbis(byte[] raw, int id, String source) throws IOException {
        SyncState sync = new SyncState();
        sync.init();
        int start = sync.buffer(raw.length);
        System.arraycopy(raw, 0, sync.data, start, raw.length);
        sync.wrote(raw.length);
        Page page = new Page();
        Packet packet = new Packet();
        StreamState stream = new StreamState();
        Info info = new Info();
        info.init();
        Comment comments = new Comment();
        comments.init();
        DspState dsp = new DspState();
        Block block = new Block(dsp);
        float[][][] pcm = new float[1][][];
        int[] index = new int[2];
        int count = 0, headers = 0;
        float[] out = new float[8192];
        boolean first = true;
        while (sync.pageout(page) == 1) {
            if (first) {
                stream.init(page.serialno());
                first = false;
            }
            if (stream.pagein(page) != 0) throw new IOException("Invalid Ogg page");
            for (int status; (status = stream.packetout(packet)) != 0;) {
                if (status < 0) throw new IOException("Broken Vorbis packet");
                if (headers < 3) {
                    if (info.synthesis_headerin(comments, packet) < 0) throw new IOException("Not Vorbis");
                    check(info.rate, info.channels);
                    if (++headers == 3) {
                        dsp.synthesis_init(info);
                        block.init(dsp);
                    }
                    continue;
                }
                if (block.synthesis(packet) != 0) throw new IOException("Invalid Vorbis audio");
                dsp.synthesis_blockin(block);
                int n = dsp.synthesis_pcmout(pcm, index);
                if (count + n > info.rate * 10) throw new IOException("Sample exceeds 10 seconds");
                if (count + n > out.length) out = Arrays.copyOf(out, Math.max(count + n, out.length * 2));
                for (int c = 0; c < info.channels; c++)
                    for (int j = 0; j < n; j++) out[count + j] += pcm[0][c][index[c] + j] / info.channels;
                count += n;
                dsp.synthesis_read(n);
            }
            if (page.eos() != 0 && count > 0) {
                if (page.granulepos() > 0) count = (int) Math.min(count, page.granulepos());
                return new InstrumentSample(Arrays.copyOf(out, count), info.rate, id, source);
            }
        }
        throw new IOException("Incomplete Vorbis stream");
    }
}
