package ui;

import javax.sound.sampled.*;
import java.util.*;

public final class GameAudio implements AutoCloseable {
    private final Map<String,Clip> clips = new HashMap<>();
    private int musicVolume = 50;
    private int effectVolume = 50;

    public GameAudio() {
        try {
            load("music", new int[]{294,440,523,440,330,392,494,392,262,392,523,392,247,370,494,370}, 350, 0.07);
            load("hit",new int[]{165,110},65,0.20);
            load("xp",new int[]{660,880},48,0.10);
            load("level",new int[]{523,659,784,1047},80,0.14);
            load("end",new int[]{392,330,262,196},155,0.13);
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException unavailable) {
            close();
        }
    }
    private void load(String name,int[] notes,int milliseconds,double volume) throws LineUnavailableException {
        int rate = 22050, samples = rate * milliseconds / 1000;
        byte[] data = new byte[notes.length * samples * 2];
        for (int n=0; n<notes.length; n++) {
            for (int i=0; i<samples; i++) {
                double phase = 2*Math.PI*notes[n]*i/rate;
                double envelope = Math.min(1,i/160.0) * Math.pow(1.0-i/(double)samples,2);
                short v = (short)(volume * 26000 * envelope * (Math.sin(phase)+0.22*Math.sin(2*phase)));
                int offset=(n*samples+i)*2;
                data[offset]=(byte)v;
                data[offset+1]=(byte)(v>>8);
            }
        }
        Clip clip = AudioSystem.getClip();
        clips.put(name,clip);
        clip.open(new AudioFormat(rate,16,1,true,false),data,0,data.length);
    }
    public void play(String name) {
        Clip clip = clips.get(name);
        if (effectVolume == 0 || clip == null) return;
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }
    public void volume(int music, int effects) {
        musicVolume = music;
        effectVolume = effects;
        for (Map.Entry<String,Clip> entry : clips.entrySet()) {
            int value = entry.getKey().equals("music") ? music : effects;
            Clip clip = entry.getValue();
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);
                float db = value == 0 ? gain.getMinimum() : (float)(20*Math.log10(value/100.0));
                gain.setValue(Math.max(gain.getMinimum(),Math.min(gain.getMaximum(),db)));
            }
        }
    }
    public void pauseMusic() {
        Clip clip = clips.get("music");
        if (clip != null) clip.stop();
    }
    public void music() {
        Clip clip = clips.get("music");
        if (musicVolume > 0 && clip != null) clip.loop(Clip.LOOP_CONTINUOUSLY);
    }
    public void close() {
        for (Clip clip : clips.values()) clip.close();
        clips.clear();
    }
}
