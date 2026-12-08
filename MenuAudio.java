package game.ui;
import javax.sound.sampled.*;
import java.io.*;
/** Optional preview audio; no dependency on gameplay audio. */
final class MenuAudio implements AutoCloseable {
    private Clip music,click; private boolean initialized;
    private int musicVolume=50,soundVolume=50;private boolean playing=true;
    private Clip load(String name){try(InputStream raw=getClass().getResourceAsStream("/audio/"+name+".wav");AudioInputStream in=AudioSystem.getAudioInputStream(new BufferedInputStream(raw))){Clip c=AudioSystem.getClip();try{c.open(in);return c;}catch(Exception e){c.close();return null;}}catch(Exception e){return null;}}
    void start(){if(initialized)return;initialized=true;music=load("music");click=load("click");apply(music,musicVolume);apply(click,soundVolume);setPlaying(playing);}
    void volume(int m,int s){musicVolume=m;soundVolume=s;apply(music,m);apply(click,s);}
    private void apply(Clip c,int value){if(c==null)return;try{if(c.isControlSupported(FloatControl.Type.MASTER_GAIN)){FloatControl f=(FloatControl)c.getControl(FloatControl.Type.MASTER_GAIN);float db=value==0?f.getMinimum():(float)(20*Math.log10(value/100.0));f.setValue(Math.max(f.getMinimum(),Math.min(f.getMaximum(),db)));}if(c.isControlSupported(BooleanControl.Type.MUTE))((BooleanControl)c.getControl(BooleanControl.Type.MUTE)).setValue(value==0);}catch(Exception ignored){}}
    void setPlaying(boolean value){playing=value;if(music!=null){if(value&&!music.isRunning())music.loop(Clip.LOOP_CONTINUOUSLY);else if(!value)music.stop();}}
    void click(){if(click!=null&&soundVolume>0){click.stop();click.setFramePosition(0);click.start();}}
    public void close(){if(music!=null)music.close();if(click!=null)click.close();music=null;click=null;initialized=false;}
}
