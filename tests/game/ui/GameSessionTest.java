package game.ui;

import java.awt.Graphics2D;
import core.GamePanel;
import core.GamePhase;
import core.RunContext;
import data.MonsterType;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import javax.swing.*;

public final class GameSessionTest {
    private final RunContext run = new RunContext(new Random(8));
    private final GameUI menu = new GameUI(false);
    private final GameSession host = new GameSession(menu,run,() -> {});
    private final GamePanel field = (GamePanel)host.getComponent(1);

    private void action(String key) {
        menu.getActionMap().get(key).actionPerformed(new ActionEvent(menu,0,key));
    }

    private void pressInGame(int key) {
        for (KeyListener listener : field.getKeyListeners()) {
            listener.keyPressed(new KeyEvent(field,KeyEvent.KEY_PRESSED,0,0,key,KeyEvent.CHAR_UNDEFINED));
            listener.keyReleased(new KeyEvent(field,KeyEvent.KEY_RELEASED,0,0,key,KeyEvent.CHAR_UNDEFINED));
        }
    }

    private static void check(boolean value,String label) {
        if (!value) throw new AssertionError(label);
    }

    public static void main(String[] args) throws Exception {
        GameSessionTest[] test = new GameSessionTest[1];
        SwingUtilities.invokeAndWait(() -> test[0] = new GameSessionTest());
        GameSessionTest t = test[0];
        try {
            SwingUtilities.invokeAndWait(() -> {
                check(t.menu.getScreen()==GameUI.Screen.MENU && t.menu.isVisible(),"original Menu");
                t.action("released ENTER");
                check(t.menu.getScreen()==GameUI.Screen.CHARACTER,"character picker");
                t.action("pressed RIGHT");
                t.action("released ENTER");
                check(t.field.isVisible() && t.run.characterData().get("id").equals("knight"),"Knight starts");
                t.field.setSize(1400,600);
                t.run.enemies.add(t.run.waves.create(MonsterType.TANK,t.run.player.x+55,t.run.player.y));
                t.field.dispatchEvent(new MouseEvent(t.field,MouseEvent.MOUSE_PRESSED,0,0,700,100,1,false,MouseEvent.BUTTON1));
                check(t.run.projectiles.size()==1 && t.run.projectiles.get(0).vx>0
                        && Math.abs(t.run.projectiles.get(0).vy)<0.00001,"left click aims at the enemy instead of the cursor");
                t.field.dispatchEvent(new MouseEvent(t.field,MouseEvent.MOUSE_RELEASED,0,0,700,100,1,false,MouseEvent.BUTTON1));
                t.pressInGame(KeyEvent.VK_J);
                check(t.run.combat.slashTime()>0,"J uses melee independently of ranged cooldown");
                BufferedImage image=new BufferedImage(1400,600,BufferedImage.TYPE_INT_RGB);
                Graphics2D graphics=image.createGraphics();
                try { t.field.paint(graphics); } finally { graphics.dispose(); }
                check(image.getRGB(0,300)!=t.field.getBackground().getRGB()
                        && image.getRGB(1399,300)!=t.field.getBackground().getRGB(),"snow fills wide window edges");
                t.pressInGame(KeyEvent.VK_SPACE);
                check(t.run.skill.remaining()>0,"Space activates Knight skill");
                t.pressInGame(KeyEvent.VK_ESCAPE);
                check(t.menu.getScreen()==GameUI.Screen.PAUSE && t.menu.isVisible(),"Esc opens original Pause");
            });
            Thread.sleep(120);
            SwingUtilities.invokeAndWait(() -> {
                check(t.run.elapsedTime==0,"clock frozen");
                t.action("released ENTER");
                check(t.field.isVisible(),"continue");
                t.run.player.takeDamage(10000);
            });
            long deadline=System.nanoTime()+3_000_000_000L;
            boolean[] finished={false};
            do {
                Thread.sleep(20);
                SwingUtilities.invokeAndWait(() -> finished[0] = t.menu.getScreen()==GameUI.Screen.GAMEOVER);
            } while (!finished[0] && System.nanoTime()<deadline);
            SwingUtilities.invokeAndWait(() -> {
                check(finished[0] && t.menu.isVisible(),"death opens original result screen");
                t.action("pressed TAB");
                t.action("released ENTER");
                check(t.menu.getScreen()==GameUI.Screen.CHARACTER,"New Game");
                t.action("released ENTER");
                check(t.field.isVisible() && t.run.phase==GamePhase.PLAYING && t.run.elapsedTime==0
                        && t.run.player.hp==t.run.player.maxHp,"fresh replay");
            });
        } finally { SwingUtilities.invokeAndWait(t.host::close); }
        System.out.println("PASS: original menu, selection, pause, resume, game over and replay");
    }
}
