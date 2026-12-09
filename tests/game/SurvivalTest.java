package game;

import core.*;
import entities.*;
import data.MonsterType;
import systems.Combat;
import ui.GameView;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.*;

public final class SurvivalTest {
    private static final double DT = 1.0/60;
    private static final Set<Integer> IDLE = Set.of();
    private static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }
    private static boolean close(double a,double b) { return Math.abs(a-b)<1e-7; }
    private static void step(RunContext run,int frames) {
        for (int i=0;i<frames;i++) run.tick(DT,IDLE);
    }

    public static void main(String[] args) {
        RunContext run = new RunContext(new Random(71));
        GameView view = new GameView();
        Graphics2D g = new BufferedImage(960,600,BufferedImage.TYPE_INT_RGB).createGraphics();
        try {
            view.draw(g,run,false);
            for (int i=0;i<3;i++) {
                run.character=i;
                run.resetRun();
                double x=run.player.x, y=run.player.y;
                run.tick(DT,Set.of(KeyEvent.VK_D,KeyEvent.VK_S));
                check(close(Math.hypot(run.player.x-x,run.player.y-y),run.player.speed*DT),"diagonal speed");
                check(close(run.player.hp,run.characterData().number("max_hp")),"character HP");
                check(run.projectiles.isEmpty() && !run.enemies.isEmpty(),"spawn without automatic fire");
                check(run.combat.weaponId().equals(List.of("snow_bolt","frost_orb","ice_shard").get(i))
                        && run.combat.meleeId().equals(List.of("snow_sword","frost_mace","ice_dagger").get(i)),
                        "character loadout");
            }
            run.character=0;
            run.resetRun();
            run.waves.setContinuousSpawningEnabled(false);
            run.player.x=500;
            run.player.y=300;
            Monster target=run.waves.create(MonsterType.CHASER,570,300);
            run.enemies.add(target);
            for (int shot=0;shot<3;shot++) {
                check(run.fireAtNearest(),"ranged shot");
                check(!run.fireAtNearest(),"ranged cooldown");
                step(run,36);
            }
            check(run.kills==1 && run.player.exp==3,"ranged shots kill and drop XP");
            for (int i=0;i<4;i++) {
                Monster enemy=run.waves.create(MonsterType.CHASER,run.player.x,run.player.y);
                enemy.takeDamage(100,run);
            }
            step(run,1);
            check(run.phase==GamePhase.LEVEL_UP && run.player.level==2 && run.player.exp==0,"five crystals");
            check(run.combat.choices.size()==3 && new HashSet<>(run.combat.choices).size()==3,"unique choices");
            double time=run.elapsedTime;
            step(run,60);
            check(close(time,run.elapsedTime),"pause at level-up");
            view.draw(g,run,false);
            run.choose(0);
            check(run.phase==GamePhase.PLAYING,"resume after choosing");
            double initialDamage=run.player.damageMult;
            select(run,"sharper_attacks");
            select(run,"sharper_attacks");
            check(close(run.player.damageMult,initialDamage+0.24),"stack two upgrades");
            check(run.combat.choices.isEmpty(),"choices consumed");
            verifyWeaponChoices(run);
            int targets=run.combat.rangedTargets();
            select(run,"GUN_PIERCE");
            check(run.combat.weaponId().equals("snow_bolt") && run.combat.meleeId().equals("snow_sword")
                    && run.combat.rangedTargets()==targets+1,"upgrade keeps both weapons");
            double damage=run.player.damageMult;
            select(run,"sharper_attacks");
            check(close(run.player.damageMult,damage+0.12),"additive upgrade");
            run.player.hp=run.player.maxHp;
            run.dealMeleeDamage(10);
            run.dealMeleeDamage(10);
            check(close(run.player.hp,run.player.maxHp-10),"invulnerability");
            run.spawnProjectile(run.player.x,run.player.y,0,0,10,4);
            run.player.invulnTimer=0;
            step(run,1);
            check(close(run.player.hp,run.player.maxHp-20),"enemy projectile");
            view.draw(g,run,true);
            run.player.invulnTimer=0;
            run.dealMeleeDamage(9999);
            step(run,1);
            check(run.phase==GamePhase.GAME_OVER,"game over");
            view.draw(g,run,false);
            run.resetRun();
            check(run.phase==GamePhase.PLAYING && run.kills==0 && run.elapsedTime==0 && run.enemies.isEmpty()
                    && run.pickups.isEmpty() && run.projectiles.isEmpty() && run.player.level==1
                    && run.player.damageMult==1 && run.combat.weaponId().equals("snow_bolt"),"clean restart");

            run.waves.setContinuousSpawningEnabled(true);
            for (int t=1;t<=260;t++) {
                run.waves.updateAndAppend(1,run.enemies,run);
                int wave=t<45?1:t<100?2:t<175?3:t<260?4:5;
                check(run.waves.getCurrentWave()==wave,"wave at "+t);
                check(run.enemies.size()<=run.waves.getCurrentWaveConfig().getMaxAlive(),"population cap");
            }
            Monster boss=run.enemies.stream().filter(m->m instanceof WinterLord).findFirst().orElseThrow();
            check(close(boss.getMaxHp(),480),"boss HP");
            boss.takeDamage(200,run);
            check(((WinterLord)boss).getCurrentPhase()==2,"boss phase 2");
            boss.takeDamage(140,run);
            check(((WinterLord)boss).getCurrentPhase()==3,"boss phase 3");
            run.enemies.clear();
            run.enemies.add(boss);
            boss.update(7.1,run);
            step(run,1);
            check(run.enemies.stream().filter(m->m.getType()==MonsterType.RUNNER).count()>=3,"phase 3 summons");
            boss.takeDamage(9999,run);
            run.waves.updateAndAppend(600,run.enemies,run);
            check(run.waves.getCurrentWave()==5 && run.enemies.stream()
                    .noneMatch(m->m instanceof WinterLord && m.isAlive()),"survival continues after boss");
            run.resetRun();
            check(run.waves.getCurrentWave()==1 && !run.waves.isBossSpawnedForCurrentWave(),"boss reset");
            verifyPiercingAndHealing(run);
            verifyHeldRanged();
            verifyMelee();
            verifyCharacterSkills();
            verifyExpandedMap();
        } finally { g.dispose(); }
        System.out.println("PASS: characters, held fire, dual weapons, pickups, upgrades, skills, waves and expanded map");
    }

    private static void verifyPiercingAndHealing(RunContext run) {
        run.waves.setContinuousSpawningEnabled(false);
        select(run,"GUN_PIERCE");
        Monster first=run.waves.create(MonsterType.TANK,run.player.x+45,run.player.y);
        Monster second=run.waves.create(MonsterType.TANK,run.player.x+80,run.player.y);
        run.enemies.add(first);
        run.enemies.add(second);
        check(run.fireAtNearest(),"fire piercing shot");
        for (int i=0;i<18;i++) run.combat.tick(run,DT);
        check(close(first.getHp(),60) && close(second.getHp(),60),"one piercing hit per target");
        run.player.hp=run.player.maxHp-4;
        for (int i=0;i<200 && run.pickups.stream().noneMatch(d->d.sprite.equals("health_kit"));i++) {
            Monster chaser=run.waves.create(MonsterType.CHASER,run.player.x,run.player.y);
            run.combat.drop(run,chaser,3);
        }
        run.combat.tick(run,DT);
        check(close(run.player.hp,run.player.maxHp),"health kit caps healing");
    }

    private static void verifyWeaponChoices(RunContext run) {
        for (int i=0;i<100;i++) {
            run.combat.rollChoices(run.player);
            check(run.combat.choices.stream().filter(id -> id.startsWith("GUN_")).count()==1,"gun choice");
            check(run.combat.choices.stream().filter(id -> id.startsWith("MELEE_")).count()==1,"melee choice");
            check(run.combat.choices.stream().filter(id -> Combat.weaponUpgrade(id)==null).count()==1,"character choice");
        }
    }

    private static void verifyHeldRanged() {
        RunContext run=isolated(0);
        run.player.x=107;
        run.player.y=164;
        check(!run.fireAtNearest(),"empty field does not consume cooldown");
        Monster behindTree=stationaryTank(run,177,164);
        Monster nearestVisible=stationaryTank(run,107,82);
        Monster fartherVisible=stationaryTank(run,107,259);
        run.tick(DT,IDLE,true);
        check(run.projectiles.size()==1 && run.projectiles.get(0).vy<0,
                "first shot skips the occluded enemy and aims at the closest visible one");
        for (int i=0;i<54;i++) run.tick(DT,IDLE,true);
        check(close(nearestVisible.getHp(),50),"held input fires again after cooldown");
        step(run,60);
        check(close(nearestVisible.getHp(),50),"released input stops firing");
        check(close(behindTree.getHp(),70) && close(fartherVisible.getHp(),70),"other targets unhurt");
    }

    private static Monster stationaryTank(RunContext run,double x,double y) {
        Monster enemy=run.waves.create(MonsterType.TANK,x,y);
        enemy.setMovementStrategy(null);
        enemy.setAttackStrategy(null);
        run.enemies.add(enemy);
        return enemy;
    }

    private static RunContext isolated(int character) {
        RunContext run = new RunContext(new Random(71));
        run.character = character;
        run.resetRun();
        run.waves.setContinuousSpawningEnabled(false);
        return run;
    }

    private static void verifyMelee() {
        RunContext run = isolated(0);
        double x=run.player.x, y=run.player.y;
        Monster front=run.waves.create(MonsterType.TANK,x+50,y);
        Monster rear=run.waves.create(MonsterType.TANK,x-50,y);
        run.enemies.add(front);
        run.enemies.add(rear);
        run.spawnProjectile(x+50,y,0,0,10,3);
        run.spawnProjectile(x-50,y,0,0,10,3);
        run.spawnProjectile(x+100,y,0,0,10,3);
        run.projectiles.add(new Combat.Shot(x+20,y,0,0,3,1,2,1,"snow_bolt",false));
        select(run,"MELEE_DAMAGE");
        check(run.useMelee(0) && !run.useMelee(0),"melee cooldown");
        check(run.combat.rangedCooldown()==0,"melee has a separate cooldown");
        check(close(front.getHp(),47) && close(rear.getHp(),70),"sword hits enemies only in front");
        check(run.projectiles.size()==3 && run.projectiles.stream().noneMatch(p->p.x==x+50),
                "only hostile bullets in radius and arc removed");
        run.spawnProjectile(x+73,y,-360,0,10,3);
        step(run,1);
        check(run.projectiles.stream().noneMatch(p->p.vx==-360),"active slash intercepts incoming bullets");
        run.resetRun();
        check(run.useMelee(0) && close(run.combat.meleeCooldown(),1.2),"melee reset");
    }

    private static void verifyCharacterSkills() {
        RunContext student=isolated(0);
        double x=student.player.x, y=student.player.y;
        check(!student.useSkill() && student.skill.remaining()==0,"no book cooldown without a target");
        for (int i=1;i<=4;i++) student.enemies.add(student.waves.create(MonsterType.TANK,x+i*67,y));
        Monster nearby=student.waves.create(MonsterType.TANK,x+201,y+35);
        student.enemies.add(nearby);
        check(student.useSkill() && !student.useSkill(),"book cooldown");
        check(student.skill.points().size()==4,"book chain");
        check(close(student.enemies.get(0).getHp(),40) && close(student.enemies.get(1).getHp(),47)
                && close(student.enemies.get(2).getHp(),54) && close(student.enemies.get(3).getHp(),70),"book damage and max targets");
        check(!student.skill.bookBlastVisible() && close(nearby.getHp(),70),"blast follows the bounce");
        student.skill.tick(student,0.2);
        check(student.skill.bookBlastVisible() && close(student.enemies.get(2).getHp(),40)
                && close(nearby.getHp(),56) && close(student.enemies.get(3).getHp(),70),"final blast radius");
        student.skill.tick(student,0.1);
        check(close(nearby.getHp(),56),"blast only hits once");
        RunContext knight=isolated(1);
        Monster guardTarget=knight.waves.create(MonsterType.TANK,x+52,y);
        knight.enemies.add(guardTarget);
        check(knight.useSkill() && guardTarget.getX()>x+52 && close(guardTarget.getHp(),52),"shield and knockback");
        RunContext villager=isolated(2);
        Monster iceTarget=villager.waves.create(MonsterType.TANK,x+45,y+18);
        villager.enemies.add(iceTarget);
        check(villager.useSkill() && villager.player.x>x+105,"dash moves player");
        step(villager,2);
        check(iceTarget.hasEffect(SlowEffect.class),"trail slows enemies");
        check(!villager.useSkill(),"skill reactivation blocked");
        villager.resetRun();
        check(villager.skill.points().isEmpty() && villager.skill.remaining()==0,"skill reset");
    }

    private static void verifyExpandedMap() {
        RunContext run = isolated(0);
        List<String> original=propCoords(run);
        run.player.x=945;
        run.player.y=22;
        for (int i=0;i<75;i++) run.tick(DT,Set.of(KeyEvent.VK_D));
        check(run.player.x>1100,"movement beyond previous map border");
        run.map.follow(-8000,-8000);
        check(run.map.props().stream().anyMatch(p->p.getX()<0 && p.getY()<0),"negative world chunks");
        run.map.follow(480,300);
        check(propCoords(run).equals(original),"obstacles repeat when revisiting");
        run.player.x=-1200;
        run.player.y=-1200;
        run.map.follow(run.player.x,run.player.y);
        run.spawnProjectile(-1230,-1200,120,0,10,3);
        step(run,1);
        check(run.projectiles.size()==1,"projectiles survive outside old bounds");
    }

    private static List<String> propCoords(RunContext run) {
        List<String> coordinates = new ArrayList<>();
        for (data.SnowMap.Prop prop : run.map.props())
            coordinates.add(prop.getX()+","+prop.getY()+","+prop.sprite);
        return coordinates;
    }

    private static void select(RunContext run,String id) {
        for (int i=0;i<100;i++) {
            run.combat.rollChoices(run.player);
            int index=run.combat.choices.indexOf(id);
            if (index>=0) {
                run.combat.apply(index,run.player);
                return;
            }
        }
        throw new AssertionError("missing choice "+id);
    }
}
