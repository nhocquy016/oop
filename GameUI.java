package game.ui;

import javax.swing.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.prefs.Preferences;

/** Standalone menu UI. All public navigation and callbacks run on the Swing EDT. */
public final class GameUI extends JPanel {
    public enum Screen { MENU, CHARACTER, INSTRUCTION, SETTINGS, PLAY, PAUSE, GAMEOVER, VICTORY }
    public interface Listener {
        default void onStart(CharacterData character) {}
        default void onPause() {}
        default void onResume() {}
        default void onQuitGame() {}
        default void onVolumeChanged(int music,int sound) {}
        default void onExit() {}
    }
    /** Visual stat percentages, not combat values. A negative calculus value hides its row. */
    public static final class CharacterData {
        public final String name, role, description; public final int hp,armor,speed,calculus;
        public CharacterData(String name,int hp,int armor,int speed,int calculus){this(name,"","",hp,armor,speed,calculus);}
        public CharacterData(String name,String role,String description,int hp,int armor,int speed,int calculus){this.name=Objects.requireNonNull(name);this.role=Objects.requireNonNull(role);this.description=Objects.requireNonNull(description);this.hp=clamp(hp);this.armor=clamp(armor);this.speed=clamp(speed);this.calculus=calculus<0?-1:clamp(calculus);}
    }
    static final int W=1280,H=720;
    private static final Color NAVY=new Color(13,35,65), DARK=new Color(20,53,86), BLUE=new Color(15,80,162), LIGHT=new Color(224,228,231), WHITE=new Color(247,251,255), ICE=new Color(174,212,250), MUTED=new Color(77,101,126), EDGE=new Color(122,166,214);
    private final GifBackground background=new GifBackground();
    private final MenuAudio audio=new MenuAudio();
    private final BufferedImage[] portraits={load("svbk"),load("knight"),load("villager")};
    private final CharacterData[] characters={new CharacterData("SVBK","STUDENT","A student who never leaves home without a textbook.",50,100,50,100),new CharacterData("Knight","GUARDIAN","An armored adventurer with a sword and shield.",50,100,100,-1),new CharacterData("Villager","WANDERER","A resourceful traveler dressed for the cold.",50,100,100,-1)};
    private final List<Control> controls=new ArrayList<>();
    private final javax.swing.Timer timer=new javax.swing.Timer(25,e->repaint());
    private Listener listener=new Listener(){};
    private Screen screen=Screen.MENU, settingsFrom=Screen.MENU, instructionsFrom=Screen.MENU;
    private String modal=null; private Runnable confirmAction;
    private int selected=0,music=50,sound=50,focus=-1,guidePage=0;
    private boolean animated=true, keyboard=false, preview=true, audioEnabled=true;
    private long score=0,best=0; private int wave=-1,kills=-1;
    private Control hovered,pressed,dragging;
    private Preferences prefs;
    private String[][] guide={ {"Move","W A S D / Arrow keys","Aim","Mouse","Fire","Hold left mouse button","Dash","Space","Pause","Esc"}, {"Auto aim & fire","Hold F","Toggle auto fire","Q","Choose upgrade","1 / 2 / 3","Objective","Survive each wave","Note","Controls from prototype; confirm with your team."} };
    private static int clamp(int n){return Math.max(0,Math.min(100,n));}
    private static BufferedImage load(String n){try(InputStream in=GameUI.class.getResourceAsStream("/ui/"+n+".png")){if(in==null)throw new IOException(n);return ImageIO.read(in);}catch(IOException ex){throw new IllegalStateException(ex);}}
    private enum ControlType { BUTTON, SLIDER, EXIT_ICON }
    private static final class Control {
        final Rectangle r;final String label;final Runnable action;final int slider;final boolean primary;final ControlType type;
        Control(Rectangle r,String label,Runnable action,int slider,boolean primary,ControlType type){
            this.r=r;this.label=label;this.action=action;this.slider=slider;this.primary=primary;this.type=type;
        }
        boolean isSlider(){return type==ControlType.SLIDER;}
        boolean isExitIcon(){return type==ControlType.EXIT_ICON;}
    }
    public GameUI(){this(true);}
    /** Set persistence false for an isolated preview or automated test. */
    public GameUI(boolean persistence){
        if(persistence)try{prefs=Preferences.userNodeForPackage(GameUI.class).node("ui-polish-v1");music=clamp(prefs.getInt("music",50));sound=clamp(prefs.getInt("sound",50));animated=prefs.getBoolean("animated",true);best=Math.max(0,prefs.getLong("best",0));}catch(Exception ignored){}
        setPreferredSize(new Dimension(W,H));setBackground(NAVY);setFocusable(true);setFocusTraversalKeysEnabled(false);getAccessibleContext().setAccessibleName("Winter Survivors menu");
        MouseAdapter mouse=new MouseAdapter(){
            public void mouseMoved(MouseEvent e){keyboard=false;hover(logical(e));}
            public void mouseExited(MouseEvent e){hovered=null;setCursor(Cursor.getDefaultCursor());repaint();}
            public void mousePressed(MouseEvent e){if(!SwingUtilities.isLeftMouseButton(e))return;requestFocusInWindow();keyboard=false;Point p=logical(e);pressed=hit(p);if(pressed!=null){focus=controls.indexOf(pressed);if(pressed.slider!=0){dragging=pressed;changeVolume(dragging,p.x);}}repaint();}
            public void mouseDragged(MouseEvent e){Point p=logical(e);if(dragging!=null)changeVolume(dragging,p.x);else hover(p);}
            public void mouseReleased(MouseEvent e){if(!SwingUtilities.isLeftMouseButton(e))return;Control c=pressed;pressed=null;if(dragging!=null){changeVolume(dragging,logical(e).x);dragging=null;save();}else if(c!=null&&c==hit(logical(e)))activate(c);hover(logical(e));}
        };addMouseListener(mouse);addMouseMotionListener(mouse);
        bind("pressed TAB",()->moveFocus(1));bind("shift pressed TAB",()->moveFocus(-1));bind("released ENTER",this::enter);bind("released SPACE",this::enter);bind("released ESCAPE",this::escape);
        bind("pressed UP",()->moveFocus(-1));bind("pressed DOWN",()->moveFocus(1));bind("pressed LEFT",()->horizontal(-1));bind("pressed RIGHT",()->horizontal(1));
        rebuild();audio.volume(music,sound);timer.start();
    }
    private void bind(String k,Runnable r){getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(k),k);getActionMap().put(k,new AbstractAction(){public void actionPerformed(ActionEvent e){r.run();}});}
    public void setListener(Listener l){listener=Objects.requireNonNull(l);}
    public void setPreviewMode(boolean value){preview=value;rebuild();}
    /** Disable built-in menu audio if the host game manages music itself. */
    public void setMenuAudioEnabled(boolean value){audioEnabled=value;if(!value)audio.close();else startAudio();}
    public void startAudio(){if(audioEnabled){audio.volume(music,sound);audio.start();audio.setPlaying(screen!=Screen.PLAY);}}
    public void shutdown(){timer.stop();audio.close();}
    public Screen getScreen(){return screen;}
    public CharacterData getSelectedCharacter(){return characters[selected];}
    public int getMusic(){return music;}public int getSound(){return sound;}public boolean isAnimated(){return animated;}
    public void setCharacterData(int index,CharacterData data){characters[index]=Objects.requireNonNull(data);repaint();}
    /** Each page is alternating label/value pairs, at most five pairs. */
    public void setInstructionPages(String[][] pages){if(pages==null||pages.length==0)throw new IllegalArgumentException("At least one page");String[][] copy=new String[pages.length][];for(int i=0;i<pages.length;i++){if(pages[i]==null||pages[i].length%2!=0||pages[i].length>10)throw new IllegalArgumentException("Use up to five label/value pairs");copy[i]=pages[i].clone();for(String s:copy[i])Objects.requireNonNull(s);}guide=copy;guidePage=0;if(screen==Screen.INSTRUCTION)rebuild();repaint();}
    public void showScreen(Screen next){screen=Objects.requireNonNull(next);modal=null;confirmAction=null;keyboard=false;audio.setPlaying(audioEnabled&&next!=Screen.PLAY);rebuild();requestFocusInWindow();repaint();}
    public void showPause(){showScreen(Screen.PAUSE);}
    public void showGameOver(long result){showGameOver(result,-1,-1);}
    public void showGameOver(long result,int wave,int kills){finish(result,wave,kills,Screen.GAMEOVER);}
    public void showVictory(long result,int wave,int kills){finish(result,wave,kills,Screen.VICTORY);}
    private void finish(long result,int wave,int kills,Screen end){score=Math.max(0,result);this.wave=wave;this.kills=kills;best=Math.max(score,best);save();showScreen(end);}
    private void save(){if(prefs!=null)try{prefs.putInt("music",music);prefs.putInt("sound",sound);prefs.putBoolean("animated",animated);prefs.putLong("best",best);}catch(Exception ignored){}}
    private void updateVolume(){audio.volume(music,sound);listener.onVolumeChanged(music,sound);repaint();}
    private void changeVolume(Control c,int x){int v=clamp(Math.round((x-c.r.x-8)*100f/(c.r.width-16)));if(c.slider==1)music=v;else sound=v;updateVolume();}
    private void activate(Control c){if(c==null||c.action==null)return;audio.click();c.action.run();repaint();}
    private void moveFocus(int delta){if(controls.isEmpty())return;keyboard=true;focus=focus<0?(delta>0?0:controls.size()-1):Math.floorMod(focus+delta,controls.size());hovered=null;repaint();}
    private void horizontal(int d){if(modal==null&&screen==Screen.CHARACTER){cycle(d);return;}if(modal==null&&screen==Screen.INSTRUCTION){page(d);return;}if(focus>=0&&focus<controls.size()&&controls.get(focus).slider!=0){Control c=controls.get(focus);keyboard=true;if(c.slider==1)music=clamp(music+d*5);else sound=clamp(sound+d*5);updateVolume();save();}else moveFocus(d);}
    private void enter(){if(keyboard&&focus>=0&&focus<controls.size()&&controls.get(focus).slider==0){activate(controls.get(focus));return;}if(keyboard&&focus>=0)return;if(modal!=null)return;switch(screen){case MENU:showScreen(Screen.CHARACTER);break;case CHARACTER:start();break;case PAUSE:resume();break;default:break;}}
    private void escape(){if(modal!=null){dismiss();return;}switch(screen){case MENU:askExit();break;case SETTINGS:showScreen(settingsFrom);break;case INSTRUCTION:showScreen(instructionsFrom);break;case PLAY:pause();break;case PAUSE:resume();break;default:showScreen(Screen.MENU);}}
    private void cycle(int d){selected=Math.floorMod(selected+d,characters.length);repaint();}
    private void page(int d){guidePage=Math.floorMod(guidePage+d,guide.length);repaint();}
    private void start(){showScreen(Screen.PLAY);listener.onStart(getSelectedCharacter());}
    private void pause(){showScreen(Screen.PAUSE);listener.onPause();}
    private void resume(){showScreen(Screen.PLAY);listener.onResume();}
    private void askExit(){confirm("EXIT GAME?",()->{listener.onExit();Window w=SwingUtilities.getWindowAncestor(this);if(preview&&w!=null){shutdown();w.dispose();}});}
    private void askQuit(){confirm("RETURN TO MENU?",()->{showScreen(Screen.MENU);listener.onQuitGame();});}
    private void settings(){settingsFrom=screen;showScreen(Screen.SETTINGS);}
    private void instruction(){instructionsFrom=screen;guidePage=0;showScreen(Screen.INSTRUCTION);}
    private void confirm(String question,Runnable r){modal=question;confirmAction=r;rebuild();repaint();}
    private void dismiss(){modal=null;confirmAction=null;rebuild();repaint();}
    private void accept(){Runnable r=confirmAction;dismiss();if(r!=null)r.run();}
    private void resetSettings(){music=50;sound=50;animated=true;updateVolume();save();}
    private void button(int x,int y,int w,int h,String text,boolean primary,Runnable r){controls.add(new Control(new Rectangle(x,y,w,h),text,r,0,primary,ControlType.BUTTON));}
    private void iconButton(int x,int y,int size,Runnable r){controls.add(new Control(new Rectangle(x,y,size,size),"",r,0,false,ControlType.EXIT_ICON));}
    private void slider(int x,int y,int w,int id){controls.add(new Control(new Rectangle(x,y,w,38),"",null,id,false,ControlType.SLIDER));}
    private void back(Runnable r){button(38,34,138,44,"< BACK",false,r);}
    private void rebuild(){controls.clear();hovered=pressed=dragging=null;focus=-1;keyboard=false;setCursor(Cursor.getDefaultCursor());
        if(modal!=null){button(365,411,258,58,"CANCEL",false,this::dismiss);button(657,411,258,58,"CONFIRM",true,this::accept);return;}
        switch(screen){
        case MENU:button(450,320,380,64,"NEW GAME",true,()->showScreen(Screen.CHARACTER));button(450,400,380,60,"INSTRUCTION",false,this::instruction);button(450,476,380,60,"SETTINGS",false,this::settings);iconButton(1192,28,54,this::askExit);break;
        case CHARACTER:back(()->showScreen(Screen.MENU));button(185,300,50,62,"<",false,()->cycle(-1));button(505,300,50,62,">",false,()->cycle(1));button(826,547,220,62,"START",true,this::start);break;
        case INSTRUCTION:back(()->showScreen(instructionsFrom));button(256,558,140,50,"< PREV",false,()->page(-1));button(884,558,140,50,"NEXT >",false,()->page(1));break;
        case SETTINGS:back(()->showScreen(settingsFrom));slider(566,240,382,1);slider(566,330,382,2);button(566,420,186,48,"",false,()->{animated=!animated;save();repaint();});button(262,551,235,54,"RESET",false,()->confirm("RESET SETTINGS?",this::resetSettings));button(833,551,185,54,"DONE",true,()->showScreen(settingsFrom));break;
        case PLAY:if(preview){button(400,370,480,58,"PREVIEW PAUSE",true,this::pause);button(400,445,480,58,"PREVIEW GAME OVER",false,()->showGameOver(67676767,5,42));button(400,520,480,58,"PREVIEW VICTORY",false,()->showVictory(128400,10,100));back(this::askQuit);}break;
        case PAUSE:button(435,278,410,62,"CONTINUE",true,this::resume);button(435,357,410,58,"SETTINGS",false,this::settings);button(435,434,410,58,"MAIN MENU",false,this::askQuit);break;
        case GAMEOVER:case VICTORY:button(370,526,260,58,"NEW GAME",true,()->showScreen(Screen.CHARACTER));button(650,526,260,58,"MAIN MENU",false,()->showScreen(Screen.MENU));break;
        }getAccessibleContext().setAccessibleDescription(screen.toString());
    }
    private double scale(){return Math.min(getWidth()/(double)W,getHeight()/(double)H);}
    private Point logical(MouseEvent e){double s=scale();if(s<=0)return new Point(-1,-1);return new Point((int)Math.floor((e.getX()-(getWidth()-W*s)/2)/s),(int)Math.floor((e.getY()-(getHeight()-H*s)/2)/s));}
    private Control hit(Point p){for(Control c:controls)if(c.r.contains(p))return c;return null;}
    private void hover(Point p){hovered=hit(p);setCursor(hovered==null?Cursor.getDefaultCursor():Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));repaint();}
    private static Polygon chamfer(int x,int y,int w,int h,int k){return new Polygon(new int[]{x+k,x+w-k,x+w,x+w,x+w-k,x+k,x,x},new int[]{y,y,y+k,y+h-k,y+h,y+h,y+h-k,y+k},8);}
    private static void shape(Graphics2D g,int x,int y,int w,int h,int k,Color c){g.setColor(c);g.fill(chamfer(x,y,w,h,k));}
    private void panel(Graphics2D g,int x,int y,int w,int h){shape(g,x+8,y+11,w,h,18,new Color(10,28,52,115));shape(g,x,y,w,h,18,BLUE);shape(g,x+7,y+7,w-14,h-14,14,new Color(120,168,239));shape(g,x+14,y+14,w-28,h-28,12,new Color(192,218,249));shape(g,x+21,y+21,w-42,h-42,9,LIGHT);}
    private void darkPanel(Graphics2D g,int x,int y,int w,int h){shape(g,x+6,y+8,w,h,18,new Color(4,16,30,130));shape(g,x,y,w,h,18,new Color(110,165,221));shape(g,x+4,y+4,w-8,h-8,14,new Color(14,37,66,238));}
    private void body(Graphics2D g,String s,int x,int y,int size,Color color,boolean bold){g.setFont(new Font(Font.SANS_SERIF,bold?Font.BOLD:Font.PLAIN,size));g.setColor(color);g.drawString(s,x,y);}
    private void centered(Graphics2D g,String s,int x,int y,int size,Color c,boolean bold){g.setFont(new Font(Font.SANS_SERIF,bold?Font.BOLD:Font.PLAIN,size));body(g,s,x-g.getFontMetrics().stringWidth(s)/2,y,size,c,bold);}
    private void fit(Graphics2D g,String s,int x,int y,int max,int size,Color c){g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,size));while(g.getFontMetrics().stringWidth(s)>max&&size>13){size--;g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,size));}if(g.getFontMetrics().stringWidth(s)>max){while(s.length()>1&&g.getFontMetrics().stringWidth(s+"...")>max)s=s.substring(0,s.length()-1);s+="...";}body(g,s,x,y,size,c,false);}
    private void heading(Graphics2D g,String s,int y){Pixel.center(g,s,640,y,5,BLUE);}
    private void rule(Graphics2D g,int x,int y,int w){g.setColor(new Color(163,186,207));g.fillRect(x,y,w,2);}
    private void backdrop(Graphics2D g,boolean dim){g.drawImage(animated?background.current():background.first(),0,0,W,H,null);g.setPaint(new GradientPaint(0,0,new Color(9,28,52,dim?105:50),0,H,new Color(6,24,45,dim?152:100)));g.fillRect(0,0,W,H);}
    private void footer(Graphics2D g){
        g.setColor(new Color(10,28,51,215));
        g.fillRect(0,675,W,45);
        body(g,"GROUP 5",38,703,15,ICE,true);
    }
    private void menu(Graphics2D g){darkPanel(g,350,78,580,534);Pixel.center(g,"WINTER",640,120,10,ICE);Pixel.center(g,"SURVIVORS",640,211,7,WHITE);centered(g,"A PIXEL WINTER ADVENTURE",640,285,17,ICE,true);g.setColor(new Color(107,156,205,115));g.fillRect(430,305,420,2);centered(g,"BEST SCORE  /  "+best,640,580,20,WHITE,true);footer(g);}
    private void character(Graphics2D g){panel(g,120,92,1040,555);heading(g,"CHARACTER",125);rule(g,165,178,950);CharacterData c=characters[selected];
        shape(g,245,207,250,297,13,new Color(199,215,230));shape(g,251,213,238,285,10,new Color(213,226,236));
        g.setColor(new Color(112,142,169,80));g.fillOval(291,460,158,21);BufferedImage p=portraits[selected];double ratio=Math.min(194.0/p.getWidth(),240.0/p.getHeight());int w=(int)(p.getWidth()*ratio),h=(int)(p.getHeight()*ratio);g.drawImage(p,370-w/2,465-h,w,h,null);
        for(int i=0;i<3;i++){g.setColor(i==selected?BLUE:EDGE);g.fillRect(338+i*27,521,13,13);}centered(g,String.format("%02d / %02d",selected+1,characters.length),370,566,19,MUTED,true);
        Pixel.draw(g,c.name,605,210,5,BLUE);body(g,c.role,606,272,18,MUTED,true);fit(g,c.description,606,300,485,19,DARK);
        stat(g,"HP",c.hp,605,331,new Color(226,78,94));stat(g,"ARMOR",c.armor,605,380,new Color(91,157,52));stat(g,"SPEED",c.speed,605,429,new Color(229,153,34));if(c.calculus>=0)stat(g,"CALCULUS",c.calculus,605,478,new Color(61,131,204));
        footer(g);}
    private void stat(Graphics2D g,String name,int v,int x,int y,Color c){Pixel.draw(g,name,x,y+8,2,BLUE);meter(g,x+150,y,235,26,v,c,false);body(g,v+"%",x+397,y+20,18,DARK,true);}
    private void instructionScreen(Graphics2D g){panel(g,203,95,874,552);heading(g,"INSTRUCTION",127);rule(g,245,180,790);String[] rows=guide[guidePage];for(int i=0;i<rows.length;i+=2){int y=208+(i/2)*64;shape(g,256,y,768,53,6,i%4==0?new Color(207,221,232):new Color(232,239,244));body(g,rows[i],276,y+34,20,BLUE,true);fit(g,rows[i+1],548,y+34,452,19,DARK);}centered(g,"PAGE "+(guidePage+1)+" / "+guide.length,640,590,20,MUTED,true);footer(g);}
    private void settingsScreen(Graphics2D g){panel(g,203,95,874,552);heading(g,"SETTINGS",127);rule(g,245,180,790);body(g,"AUDIO",260,219,17,MUTED,true);Pixel.draw(g,"MUSIC",260,249,3,BLUE);Pixel.draw(g,"SOUND",260,339,3,BLUE);body(g,"Background music",260,285,17,MUTED,false);body(g,"Menu sound effects",260,375,17,MUTED,false);rule(g,260,401,758);Pixel.draw(g,"ANIMATION",260,433,3,BLUE);body(g,"Snowfall on menu screens",260,476,17,MUTED,false);body(g,"Saved automatically",260,529,17,MUTED,false);footer(g);}
    private void playPreview(Graphics2D g){if(!preview)return;darkPanel(g,305,115,670,508);Pixel.center(g,"UI PREVIEW",640,162,5,ICE);centered(g,"No gameplay is included in this project.",640,246,23,WHITE,true);centered(g,"Selected character: "+getSelectedCharacter().name,640,290,20,ICE,false);centered(g,"Use these controls to test the remaining screens.",640,327,18,WHITE,false);footer(g);}
    private void pauseScreen(Graphics2D g){darkPanel(g,350,126,580,460);Pixel.center(g,"PAUSE",640,167,8,ICE);centered(g,"Take your time. Your run is on hold.",640,246,21,WHITE,false);footer(g);}
    private void result(Graphics2D g){panel(g,252,94,776,547);heading(g,screen==Screen.VICTORY?"VICTORY":"GAME OVER",136);centered(g,screen==Screen.VICTORY?"RUN COMPLETE":"YOUR RUN HAS ENDED",640,204,18,MUTED,true);Pixel.center(g,"SCORE",640,249,3,BLUE);String n=Long.toString(score);Pixel.center(g,n,640,286,Math.min(9,610/Math.max(1,n.length()*6)),BLUE);rule(g,304,378,672);String[] labels={"BEST SCORE","WAVE","KILLS"};String[] values={Long.toString(best),wave<0?"-":Integer.toString(wave),kills<0?"-":Integer.toString(kills)};for(int i=0;i<3;i++){int x=318+i*220;shape(g,x,398,204,95,8,new Color(207,221,232));centered(g,labels[i],x+102,425,15,MUTED,true);Pixel.center(g,values[i],x+102,443,Math.min(4,180/Math.max(1,values[i].length()*6)),BLUE);}footer(g);}
    private void meter(Graphics2D g,int x,int y,int w,int h,int v,Color color,boolean knob){shape(g,x,y,w,h,7,NAVY);shape(g,x+4,y+4,w-8,h-8,4,WHITE);int fill=(w-10)*v/100;if(fill>0){Shape old=g.getClip();g.clip(chamfer(x+5,y+5,w-10,h-10,4));g.setColor(color);g.fillRect(x+5,y+5,fill,h-10);g.setColor(new Color(255,255,255,125));g.fillRect(x+5,y+7,fill,4);g.setClip(old);}if(knob){int k=x+8+(w-16)*v/100;shape(g,k-7,y-3,14,h+6,3,BLUE);g.setColor(ICE);g.fillRect(k-3,y+2,6,h-4);}}
    private void drawControl(Graphics2D g,Control c,int index){
        Rectangle r=c.r;boolean active=c==hovered||(keyboard&&focus==index),down=c==pressed;int x=r.x,y=r.y+(down?2:0),w=r.width,h=r.height;
        if(c.isSlider()){
            int v=c.slider==1?music:sound;meter(g,x,y,w,h,v,new Color(49,146,222),true);body(g,v+"%",x+w+18,y+26,19,BLUE,true);
        }else if(c.isExitIcon()){
            shape(g,x,y+3,w,h,10,new Color(10,33,59,135));
            shape(g,x,y,w,h,10,NAVY);
            Color fill=active?new Color(106,161,224):new Color(50,103,165);
            shape(g,x+4,y+4,w-8,h-8,7,down?fill.darker():fill);
            g.setColor(new Color(192,226,255,150));g.fillRect(x+10,y+7,w-20,2);
            g.setColor(WHITE);g.setStroke(new BasicStroke(4f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            int left=x+17,right=x+w-17,top=y+15,bottom=y+h-15,mid=y+h/2;
            g.drawRect(left,top,right-left-11,bottom-top);
            g.drawLine(right-9,mid,right,mid);
            g.drawLine(right-8,mid,right-16,mid-8);
            g.drawLine(right-8,mid,right-16,mid+8);
            g.setStroke(new BasicStroke(1));
        }else{
            shape(g,x,y+4,w,h,10,new Color(10,33,59,150));shape(g,x,y,w,h,10,NAVY);Color fill=c.primary?(active?new Color(42,120,210):BLUE):(active?new Color(106,161,224):new Color(50,103,165));shape(g,x+4,y+4,w-8,h-8,7,down?fill.darker():fill);g.setColor(new Color(192,226,255,150));g.fillRect(x+12,y+7,w-24,2);String label=c.label.isEmpty()?(animated?"ON":"OFF"):c.label;int p=Math.min(h>=58?4:3,Math.max(1,(w-20)/Math.max(1,label.length()*6)));Pixel.center(g,label,x+w/2,y+(h-7*p)/2,p,WHITE);
        }
        if(active){g.setColor(new Color(255,235,157));g.setStroke(new BasicStroke(2));g.draw(chamfer(x-3,y-3,w+6,h+6,11));g.setStroke(new BasicStroke(1));}
    }
    private void dialog(Graphics2D g){g.setColor(new Color(6,18,36,180));g.fillRect(0,0,W,H);panel(g,310,240,660,270);Pixel.center(g,modal,640,283,4,BLUE);centered(g,"Are you sure you want to continue?",640,359,21,DARK,false);}
    @Override protected void paintComponent(Graphics original){super.paintComponent(original);Graphics2D g=(Graphics2D)original.create();double s=scale();if(s<=0){g.dispose();return;}g.translate((getWidth()-W*s)/2,(getHeight()-H*s)/2);g.scale(s,s);g.clipRect(0,0,W,H);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);backdrop(g,screen!=Screen.MENU);switch(screen){case MENU:menu(g);break;case CHARACTER:character(g);break;case INSTRUCTION:instructionScreen(g);break;case SETTINGS:settingsScreen(g);break;case PLAY:playPreview(g);break;case PAUSE:pauseScreen(g);break;case GAMEOVER:case VICTORY:result(g);break;}if(modal!=null)dialog(g);for(int i=0;i<controls.size();i++)drawControl(g,controls.get(i),i);g.dispose();}
}
